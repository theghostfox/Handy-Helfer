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
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Hinweis für Angehörige, falls die Anleitungen beim Start nicht normal geladen werden konnten. */
enum class LoadNotice {
    RESTORED_FROM_BACKUP_COPY,
    RESET_TO_STARTERS
}

/** Inhalt einer Backup- oder Teilen-Datei, bereits geprüft, aber noch nicht übernommen. */
class BackupContent(
    val guides: List<Guide>,
    val settings: AppSettings?,
    /** Bildname in der ZIP-Datei -> entpackte temporäre Datei */
    val images: Map<String, File>
)

data class MergeResult(val guides: List<Guide>, val added: Int, val updated: Int)

class AppRepository(private val context: Context) {

    private val guidesFile: File get() = File(context.filesDir, "guides.json")
    private val guidesBackupFile: File get() = File(context.filesDir, "guides.json.bak")
    private val guidesDefectFile: File get() = File(context.filesDir, "guides.defekt.json")
    private val settingsFile: File get() = File(context.filesDir, "settings.json")
    private val importDir: File get() = File(context.cacheDir, "import")
    private val shareDir: File get() = File(context.cacheDir, "share")
    val imagesDir: File
        get() = File(context.filesDir, "images").apply { if (!exists()) mkdirs() }

    var loadNotice: LoadNotice? = null
        private set

    fun loadGuides(): List<Guide> {
        loadNotice = null
        readGuidesOrNull(guidesFile)?.let { return it }

        val mainFileExisted = guidesFile.exists()
        if (mainFileExisted) {
            // Beschädigte Datei aufheben statt überschreiben: Sie verweist noch auf die Screenshots.
            runCatching { guidesFile.copyTo(guidesDefectFile, overwrite = true) }
        }
        readGuidesOrNull(guidesBackupFile)?.let { backup ->
            loadNotice = LoadNotice.RESTORED_FROM_BACKUP_COPY
            writeAtomically(guidesFile, serializeGuidesJson(backup))
            return backup
        }

        if (mainFileExisted) loadNotice = LoadNotice.RESET_TO_STARTERS
        val starters = DefaultGuides.createStarterGuides()
        writeAtomically(guidesFile, serializeGuidesJson(starters))
        return starters
    }

    fun clearLoadNotice() {
        loadNotice = null
    }

    @Throws(IOException::class)
    fun saveGuides(guides: List<Guide>) {
        // Letzten lesbaren Stand als Sicherheitskopie behalten
        if (readGuidesOrNull(guidesFile) != null) {
            writeAtomically(guidesBackupFile, guidesFile.readText())
        }
        writeAtomically(guidesFile, serializeGuidesJson(guides))
        cleanupUnusedImages(guides)
    }

    private fun readGuidesOrNull(file: File): List<Guide>? {
        if (!file.exists()) return null
        return try {
            parseGuidesJson(file.readText())
        } catch (_: Exception) {
            null
        }
    }

    /** Schreibt erst eine temporäre Datei, damit ein Absturz nie eine halbe Datei hinterlässt. */
    private fun writeAtomically(target: File, text: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(tmp).use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.fd.sync()
        }
        if (!tmp.renameTo(target)) {
            tmp.delete()
            throw IOException("${target.name} konnte nicht gespeichert werden")
        }
    }

    fun loadSettings(): AppSettings {
        if (!settingsFile.exists()) return AppSettings()
        return try {
            parseSettingsJson(settingsFile.readText())
        } catch (_: Exception) {
            AppSettings()
        }
    }

    @Throws(IOException::class)
    fun saveSettings(settings: AppSettings) {
        writeAtomically(settingsFile, serializeSettingsJson(settings))
    }

    fun getImageFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val file = File(imagesDir, fileName)
        return if (file.exists()) file else null
    }

    /**
     * Löscht Bilder, die nirgends mehr vorkommen. Geschützt bleiben Bilder aus der Sicherheitskopie und
     * aus einer beschädigten Datei sowie frisch importierte Bilder (evtl. noch in einem offenen Entwurf).
     */
    private fun cleanupUnusedImages(guides: List<Guide>) {
        val used = guides.flatMap { it.steps }.mapNotNull { it.imageFileName }.toMutableSet()
        listOf(guidesBackupFile, guidesDefectFile).filter { it.exists() }.forEach { file ->
            runCatching { IMAGE_NAME.findAll(file.readText()).forEach { used.add(it.value) } }
        }
        val newestDeletable = System.currentTimeMillis() - UNUSED_IMAGE_GRACE_MS
        imagesDir.listFiles()?.forEach { file ->
            if (file.name !in used && file.lastModified() < newestDeletable) {
                file.delete()
            }
        }
    }

    fun exportBackupZip(uri: Uri, guides: List<Guide>, settings: AppSettings): Result<Unit> {
        return runCatching {
            // "wt" kürzt eine bereits vorhandene, größere Datei beim Überschreiben
            val out = context.contentResolver.openOutputStream(uri, "wt")
                ?: error("Konnte Backup-Datei nicht öffnen")
            out.use { writeZip(it, guides, settings) }
        }
    }

    /** Erstellt eine ZIP-Datei mit genau einer Anleitung (ohne Einstellungen, PIN oder Telefonnummer). */
    fun createShareFile(guide: Guide): Result<File> {
        return runCatching {
            shareDir.deleteRecursively()
            shareDir.mkdirs()
            val safeTitle = guide.title
                .replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
                .replace("Ä", "Ae").replace("Ö", "Oe").replace("Ü", "Ue")
                .replace(Regex("[^a-zA-Z0-9]+"), "-").trim('-').take(40)
                .ifBlank { "Anleitung" }
            File(shareDir, "Handy-Helfer_$safeTitle.zip").also { file ->
                file.outputStream().use { writeZip(it, listOf(guide), settings = null) }
            }
        }
    }

    private fun writeZip(out: OutputStream, guides: List<Guide>, settings: AppSettings?) {
        ZipOutputStream(out).use { zos ->
            zos.putNextEntry(ZipEntry("guides.json"))
            zos.write(serializeGuidesJson(guides).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            if (settings != null) {
                zos.putNextEntry(ZipEntry("settings.json"))
                zos.write(serializeSettingsJson(settings).toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            guides.flatMap { it.steps }.mapNotNull { it.imageFileName }.toSet().forEach { fileName ->
                val imgFile = File(imagesDir, fileName)
                if (imgFile.exists()) {
                    zos.putNextEntry(ZipEntry("images/$fileName"))
                    imgFile.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
    }

    /** Liest und prüft eine ZIP-Datei, ohne etwas an den vorhandenen Anleitungen zu ändern. */
    fun readBackupZip(uri: Uri): Result<BackupContent> {
        return runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Konnte Datei nicht lesen")
            importDir.deleteRecursively()
            importDir.mkdirs()

            var guidesText: String? = null
            var settingsText: String? = null
            val images = mutableMapOf<String, File>()
            var remaining = MAX_IMPORT_BYTES

            ZipInputStream(input).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val name = entry.name
                    val target = when {
                        name == "guides.json" || name == "settings.json" -> File(importDir, name)
                        name.startsWith("images/") && images.size < MAX_IMPORT_IMAGES ->
                            File(importDir, "bild_${images.size}")
                        else -> null
                    } ?: continue

                    remaining -= copyLimited(zis, target, remaining)
                    when (name) {
                        "guides.json" -> guidesText = target.readText()
                        "settings.json" -> settingsText = target.readText()
                        else -> images[name.removePrefix("images/")] = target
                    }
                }
            }

            val guides = parseGuidesJson(
                guidesText ?: error("Das ist keine Handy-Helfer-Datei (guides.json fehlt)")
            )
            if (guides.isEmpty()) error("Die Datei enthält keine Anleitungen")
            BackupContent(guides, settingsText?.let { parseSettingsJson(it) }, images)
        }.onFailure { importDir.deleteRecursively() }
    }

    private fun copyLimited(input: InputStream, target: File, limit: Long): Long {
        var total = 0L
        val buffer = ByteArray(16 * 1024)
        target.outputStream().use { out ->
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > limit) error("Die Datei ist zu groß")
                out.write(buffer, 0, count)
            }
        }
        return total
    }

    /** Ersetzt alle Anleitungen und, falls enthalten, auch die Einstellungen. */
    fun replaceAllWith(content: BackupContent): Result<List<Guide>> = runCatching {
        val guides = installImages(content)
        saveGuides(guides)
        content.settings?.let { saveSettings(it) }
        discardImport()
        guides
    }

    /**
     * Fügt Anleitungen hinzu, ohne vorhandene zu löschen. Wurde dieselbe Anleitung (gleiche ID) schon
     * einmal übernommen, wird sie an ihrer Stelle aktualisiert statt doppelt angelegt.
     */
    fun mergeInto(current: List<Guide>, content: BackupContent): Result<MergeResult> = runCatching {
        val incoming = installImages(content).associateBy { it.id }
        val currentIds = current.map { it.id }.toSet()
        val merged = current.map { incoming[it.id] ?: it } + incoming.values.filter { it.id !in currentIds }
        saveGuides(merged)
        discardImport()
        val updated = incoming.keys.count { it in currentIds }
        MergeResult(merged, added = incoming.size - updated, updated = updated)
    }

    fun discardImport() {
        importDir.deleteRecursively()
    }

    /** Kopiert die Bilder unter neuen Namen, damit nie ein vorhandenes Bild überschrieben wird. */
    private fun installImages(content: BackupContent): List<Guide> {
        val renamed = mutableMapOf<String, String>()
        return content.guides.map { guide ->
            guide.copy(
                steps = guide.steps.map { step ->
                    val original = step.imageFileName ?: return@map step
                    val source = content.images[original] ?: return@map step.copy(imageFileName = null, marker = null)
                    val newName = renamed.getOrPut(original) {
                        "step_${UUID.randomUUID()}.jpg".also { source.copyTo(File(imagesDir, it)) }
                    }
                    step.copy(imageFileName = newName)
                }
            )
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
                        if (step.appPackage != null) {
                            put("appPackage", step.appPackage)
                            put("appLabel", step.appLabel ?: step.appPackage)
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
        val seenIds = mutableSetOf<String>()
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
                val appPackage = s.optString("appPackage", "").takeIf { it.isNotBlank() }
                val cropTop = s.optDouble("cropTop", 0.0).toFloat().coerceIn(0f, 0.70f)
                val cropBottom = s.optDouble("cropBottom", 1.0).toFloat().coerceIn((cropTop + 0.30f).coerceAtMost(1f), 1f)
                steps.add(
                    GuideStep(
                        id = s.optString("id", UUID.randomUUID().toString()),
                        text = s.optString("text", ""),
                        imageFileName = imgName,
                        marker = marker,
                        cropTop = cropTop,
                        cropBottom = cropBottom,
                        appPackage = appPackage,
                        appLabel = appPackage?.let { s.optString("appLabel", "").ifBlank { it } }
                    )
                )
            }
            // Leere oder doppelte IDs (z. B. aus einer fremden Datei) würden die Kachel-Liste abstürzen lassen
            val id = obj.optString("id", "").takeIf { it.isNotBlank() && seenIds.add(it) }
                ?: UUID.randomUUID().toString()
            result.add(
                Guide(
                    id = id,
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

    private companion object {
        val IMAGE_NAME = Regex("step_[0-9a-fA-F-]+\\.jpg")
        const val UNUSED_IMAGE_GRACE_MS = 24 * 60 * 60 * 1000L
        const val MAX_IMPORT_BYTES = 200L * 1024 * 1024
        const val MAX_IMPORT_IMAGES = 1000
    }
}
