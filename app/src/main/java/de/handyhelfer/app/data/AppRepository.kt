package de.handyhelfer.app.data

import android.content.Context
import android.net.Uri
import de.handyhelfer.app.model.AppSettings
import de.handyhelfer.app.model.Guide
import de.handyhelfer.app.model.GuideStep
import de.handyhelfer.app.model.HighlightMarker
import de.handyhelfer.app.model.MarkerStyle
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class AppRepository(private val context: Context) {

    private val guidesFile: File get() = File(context.filesDir, "guides.json")
    private val settingsFile: File get() = File(context.filesDir, "settings.json")
    val imagesDir: File
        get() = File(context.filesDir, "images").apply { if (!exists()) mkdirs() }

    fun loadGuides(): List<Guide> {
        if (!guidesFile.exists()) {
            val starters = DefaultGuides.createStarterGuides()
            saveGuides(starters)
            return starters
        }
        return try {
            parseGuidesJson(guidesFile.readText())
        } catch (_: Exception) {
            DefaultGuides.createStarterGuides()
        }
    }

    fun saveGuides(guides: List<Guide>) {
        guidesFile.writeText(serializeGuidesJson(guides))
        cleanupUnusedImages(guides)
    }

    fun loadSettings(): AppSettings {
        if (!settingsFile.exists()) return AppSettings()
        return try {
            parseSettingsJson(settingsFile.readText())
        } catch (_: Exception) {
            AppSettings()
        }
    }

    fun saveSettings(settings: AppSettings) {
        settingsFile.writeText(serializeSettingsJson(settings))
    }

    fun getImageFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val file = File(imagesDir, fileName)
        return if (file.exists()) file else null
    }

    private fun cleanupUnusedImages(guides: List<Guide>) {
        val used = guides.flatMap { it.steps }.mapNotNull { it.imageFileName }.toSet()
        imagesDir.listFiles()?.forEach { file ->
            if (file.name !in used) {
                file.delete()
            }
        }
    }

    fun exportBackupZip(uri: Uri, guides: List<Guide>, settings: AppSettings): Result<Unit> {
        return runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: error("Konnte Backup-Datei nicht öffnen")
            ZipOutputStream(out).use { zos ->
                zos.putNextEntry(ZipEntry("guides.json"))
                zos.write(serializeGuidesJson(guides).toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("settings.json"))
                zos.write(serializeSettingsJson(settings).toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                val usedImages = guides.flatMap { it.steps }.mapNotNull { it.imageFileName }.toSet()
                usedImages.forEach { fileName ->
                    val imgFile = File(imagesDir, fileName)
                    if (imgFile.exists()) {
                        zos.putNextEntry(ZipEntry("images/$fileName"))
                        imgFile.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
        }
    }

    fun importBackupZip(uri: Uri): Result<Pair<List<Guide>, AppSettings>> {
        return runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Konnte Backup-Datei nicht lesen")

            var importedGuidesJson: String? = null
            var importedSettingsJson: String? = null
            val tempImages = mutableMapOf<String, ByteArray>()

            ZipInputStream(input).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory && !name.contains("..")) {
                        when {
                            name == "guides.json" -> {
                                importedGuidesJson = zis.readBytes().toString(Charsets.UTF_8)
                            }
                            name == "settings.json" -> {
                                importedSettingsJson = zis.readBytes().toString(Charsets.UTF_8)
                            }
                            name.startsWith("images/") -> {
                                val fileName = name.removePrefix("images/")
                                if (fileName.isNotBlank() && !fileName.contains("/") && !fileName.contains("\\")) {
                                    tempImages[fileName] = zis.readBytes()
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val guidesText = importedGuidesJson ?: error("Ungültiges Backup: guides.json fehlt")
            val parsedGuides = parseGuidesJson(guidesText)
            val parsedSettings = importedSettingsJson?.let { parseSettingsJson(it) } ?: loadSettings()

            tempImages.forEach { (fileName, bytes) ->
                File(imagesDir, fileName).writeBytes(bytes)
            }

            saveGuides(parsedGuides)
            saveSettings(parsedSettings)
            parsedGuides to parsedSettings
        }
    }

    private fun serializeGuidesJson(guides: List<Guide>): String {
        val array = JSONArray()
        guides.forEach { guide ->
            val obj = JSONObject().apply {
                put("id", guide.id)
                put("title", guide.title)
                put("iconKey", guide.iconKey)
                put("colorKey", guide.colorKey)
                val stepsArr = JSONArray()
                guide.steps.forEach { step ->
                    val stepObj = JSONObject().apply {
                        put("id", step.id)
                        put("text", step.text)
                        if (step.imageFileName != null) {
                            put("imageFileName", step.imageFileName)
                        }
                        put("cropTop", step.cropTop.toDouble())
                        put("cropBottom", step.cropBottom.toDouble())
                        step.marker?.let { m ->
                            put("marker", JSONObject().apply {
                                put("x", m.x.toDouble())
                                put("y", m.y.toDouble())
                                put("radius", m.radius.toDouble())
                                put("style", m.style.name)
                                put("endX", m.endX.toDouble())
                                put("endY", m.endY.toDouble())
                            })
                        }
                    }
                    stepsArr.put(stepObj)
                }
                put("steps", stepsArr)
            }
            array.put(obj)
        }
        return array.toString(2)
    }

    private fun parseGuidesJson(text: String): List<Guide> {
        val array = JSONArray(text)
        val result = mutableListOf<Guide>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
            val steps = mutableListOf<GuideStep>()
            for (j in 0 until stepsArr.length()) {
                val s = stepsArr.getJSONObject(j)
                val markerObj = s.optJSONObject("marker")
                val marker = markerObj?.let {
                    val styleName = it.optString("style", MarkerStyle.CIRCLE.name)
                    val style = runCatching { MarkerStyle.valueOf(styleName) }
                        .getOrDefault(MarkerStyle.CIRCLE)
                    val mx = it.optDouble("x", 0.5).toFloat().coerceIn(0.02f, 0.98f)
                    val my = it.optDouble("y", 0.5).toFloat().coerceIn(0.02f, 0.98f)
                    HighlightMarker(
                        x = mx,
                        y = my,
                        radius = it.optDouble("radius", 0.09).toFloat().coerceIn(0.04f, 0.25f),
                        style = style,
                        endX = it.optDouble("endX", mx.toDouble()).toFloat().coerceIn(0.02f, 0.98f),
                        endY = it.optDouble("endY", (my - 0.22f).coerceIn(0.08f, 0.92f).toDouble()).toFloat().coerceIn(0.02f, 0.98f)
                    )
                }
                val imgName = if (s.has("imageFileName") && !s.isNull("imageFileName")) {
                    s.optString("imageFileName").takeIf { it.isNotBlank() }
                } else null
                val cropTop = s.optDouble("cropTop", 0.0).toFloat().coerceIn(0f, 0.70f)
                val cropBottom = s.optDouble("cropBottom", 1.0).toFloat().coerceIn((cropTop + 0.30f).coerceAtMost(1f), 1f)
                steps.add(
                    GuideStep(
                        id = s.optString("id", UUID.randomUUID().toString()),
                        text = s.optString("text", ""),
                        imageFileName = imgName,
                        marker = marker,
                        cropTop = cropTop,
                        cropBottom = cropBottom
                    )
                )
            }
            result.add(
                Guide(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "Anleitung"),
                    iconKey = obj.optString("iconKey", "help"),
                    colorKey = obj.optString("colorKey", "blue"),
                    steps = steps
                )
            )
        }
        return result
    }

    private fun serializeSettingsJson(settings: AppSettings): String {
        return JSONObject().apply {
            put("homeTitle", settings.homeTitle)
            put("helperName", settings.helperName)
            put("helperPhone", settings.helperPhone)
            put("extraLargeText", settings.extraLargeText)
            put("singleColumnHome", settings.singleColumnHome)
            put("keepScreenOn", settings.keepScreenOn)
            put("showReadButton", settings.showReadButton)
            put("autoReadSteps", settings.autoReadSteps)
            put("speechRate", settings.speechRate.toDouble())
            put("doubleTapProtection", settings.doubleTapProtection)
            put("hapticFeedbackEnabled", settings.hapticFeedbackEnabled)
            put("unlockHoldSeconds", settings.unlockHoldSeconds.toDouble())
            put("editPin", settings.editPin)
        }.toString(2)
    }

    private fun parseSettingsJson(text: String): AppSettings {
        val obj = JSONObject(text)
        // Abwärtskompatibel zu v1 (slowSpeech -> speechRate)
        val defaultRate = if (obj.optBoolean("slowSpeech", true)) 0.80 else 0.92
        val speechRate = if (obj.has("speechRate")) {
            obj.optDouble("speechRate", defaultRate).toFloat().coerceIn(0.60f, 1.00f)
        } else {
            defaultRate.toFloat()
        }
        val rawTitle = obj.optString("homeTitle", "Handy-Helfer").ifBlank { "Handy-Helfer" }
        return AppSettings(
            homeTitle = rawTitle,
            helperName = obj.optString("helperName", ""),
            helperPhone = obj.optString("helperPhone", ""),
            extraLargeText = obj.optBoolean("extraLargeText", false),
            singleColumnHome = obj.optBoolean("singleColumnHome", false),
            keepScreenOn = obj.optBoolean("keepScreenOn", true),
            showReadButton = obj.optBoolean("showReadButton", true),
            autoReadSteps = obj.optBoolean("autoReadSteps", false),
            speechRate = speechRate,
            doubleTapProtection = obj.optBoolean("doubleTapProtection", true),
            hapticFeedbackEnabled = obj.optBoolean("hapticFeedbackEnabled", true),
            unlockHoldSeconds = obj.optDouble("unlockHoldSeconds", 1.5).toFloat().coerceIn(1.0f, 4.0f),
            editPin = obj.optString("editPin", "").filter { it.isDigit() }.take(4)
        )
    }
}
