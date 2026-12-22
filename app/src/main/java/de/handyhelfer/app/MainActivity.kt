package de.handyhelfer.app

import android.content.ClipData
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import de.handyhelfer.app.data.AppRepository
import de.handyhelfer.app.data.BackupContent
import de.handyhelfer.app.data.DefaultGuides
import de.handyhelfer.app.model.Guide
import de.handyhelfer.app.model.GuideStep
import de.handyhelfer.app.ui.screens.EditDashboardScreen
import de.handyhelfer.app.ui.screens.GuideEditorScreen
import de.handyhelfer.app.ui.screens.GuideViewerScreen
import de.handyhelfer.app.ui.screens.HomeScreen
import de.handyhelfer.app.ui.screens.SettingsScreen
import de.handyhelfer.app.ui.screens.StepEditorScreen
import de.handyhelfer.app.ui.theme.AppColors
import de.handyhelfer.app.ui.theme.HandyHelferTheme
import de.handyhelfer.app.util.ImageUtils
import de.handyhelfer.app.util.InstalledApps
import de.handyhelfer.app.util.TtsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface Screen {
    data object Home : Screen
    data class GuideViewer(val guideId: String) : Screen
    data object EditDashboard : Screen

    /** [guide] ist der aktuelle Entwurf, [saved] der zuletzt gespeicherte Stand (für die Rückfrage beim Verlassen). */
    data class GuideEditor(val guide: Guide, val saved: Guide, val isNew: Boolean) : Screen

    /** [stepIndex] == Anzahl der Schritte bedeutet: neuer Schritt, der erst beim Übernehmen angehängt wird. */
    data class StepEditor(val editor: GuideEditor, val stepIndex: Int, val newStep: GuideStep?) : Screen
    data object Settings : Screen
}

private data class PendingImport(val content: BackupContent, val fromSettings: Boolean)

class MainActivity : ComponentActivity() {

    /** Von außen geöffnete Datei (z. B. in WhatsApp angetippt), die noch verarbeitet werden muss. */
    private var incomingFile by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) incomingFile = sharedFileFrom(intent)
        setContent {
            HandyHelferTheme {
                HandyHelferApp(
                    incomingFile = incomingFile,
                    onIncomingFileHandled = { incomingFile = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        sharedFileFrom(intent)?.let { incomingFile = it }
    }

    private fun sharedFileFrom(intent: Intent?): Uri? {
        // Beim erneuten Öffnen über „Letzte Apps“ nicht noch einmal nachfragen
        if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
        val uri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        }
        return uri?.takeIf { it.scheme == ContentResolver.SCHEME_CONTENT }
    }
}

@Composable
private fun HandyHelferApp(incomingFile: Uri?, onIncomingFileHandled: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { AppRepository(context) }

    var guides by remember { mutableStateOf(repository.loadGuides()) }
    var settings by remember { mutableStateOf(repository.loadSettings()) }
    var loadNotice by remember { mutableStateOf(repository.loadNotice) }

    // Eine geöffnete Anleitung überlebt es, wenn Android die App im Hintergrund beendet (z. B. während WhatsApp offen ist)
    var openGuideId by rememberSaveable { mutableStateOf<String?>(null) }
    var screen by remember {
        mutableStateOf(openGuideId?.let { Screen.GuideViewer(it) } ?: Screen.Home)
    }
    SideEffect { openGuideId = (screen as? Screen.GuideViewer)?.guideId }

    var isSpeaking by remember { mutableStateOf(false) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var backupFailed by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<PendingImport?>(null) }

    val ttsHelper = remember {
        TtsHelper(context) { speaking -> isSpeaking = speaking }
    }
    DisposableEffect(Unit) {
        onDispose { ttsHelper.shutdown() }
    }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    fun setStatus(message: String, failed: Boolean = false) {
        backupStatus = message
        backupFailed = failed
    }

    fun updateGuides(newList: List<Guide>) {
        guides = newList
        runCatching { repository.saveGuides(newList) }.onFailure {
            toast("Speichern hat nicht geklappt. Ist noch Speicherplatz frei?")
        }
    }

    fun openApp(packageName: String) {
        if (!InstalledApps.open(context, packageName)) toast("Die App konnte nicht geöffnet werden.")
    }

    fun shareGuide(guide: Guide) {
        scope.launch {
            withContext(Dispatchers.IO) { repository.createShareFile(guide) }
                .mapCatching { file ->
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/zip"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = ClipData.newRawUri(file.name, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(send, "Anleitung teilen").putExtra(
                        // Diese App nimmt selbst ZIP-Dateien an, wäre hier als Ziel aber nur verwirrend
                        Intent.EXTRA_EXCLUDE_COMPONENTS,
                        arrayOf(ComponentName(context, MainActivity::class.java))
                    )
                    context.startActivity(chooser)
                }
                .onFailure { toast("Teilen hat nicht geklappt.") }
        }
    }

    fun readImportFile(uri: Uri, fromSettings: Boolean) {
        scope.launch {
            isBusy = true
            val result = withContext(Dispatchers.IO) { repository.readBackupZip(uri) }
            isBusy = false
            result.fold(
                onSuccess = { pendingImport = PendingImport(it, fromSettings) },
                onFailure = {
                    val message = "Datei konnte nicht gelesen werden: ${it.localizedMessage ?: "Unbekannter Fehler"}"
                    if (fromSettings) setStatus(message, failed = true) else toast(message)
                }
            )
        }
    }

    fun mergeImport(request: PendingImport) {
        pendingImport = null
        scope.launch {
            val current = guides
            val result = withContext(Dispatchers.IO) { repository.mergeInto(current, request.content) }
            result.fold(
                onSuccess = { merged ->
                    guides = merged.guides
                    val message = listOfNotNull(
                        merged.added.takeIf { it > 0 }?.let { "$it hinzugefügt" },
                        merged.updated.takeIf { it > 0 }?.let { "$it aktualisiert" }
                    ).joinToString(", ", prefix = "Anleitungen: ")
                    if (request.fromSettings) setStatus(message) else toast(message)
                },
                onFailure = {
                    val message = "Hinzufügen hat nicht geklappt."
                    if (request.fromSettings) setStatus(message, failed = true) else toast(message)
                }
            )
        }
    }

    fun replaceWithImport(request: PendingImport) {
        pendingImport = null
        scope.launch {
            val result = withContext(Dispatchers.IO) { repository.replaceAllWith(request.content) }
            result.fold(
                onSuccess = { newGuides ->
                    guides = newGuides
                    settings = repository.loadSettings()
                    setStatus("Backup mit ${newGuides.size} Anleitungen wiederhergestellt.")
                },
                onFailure = { setStatus("Wiederherstellen hat nicht geklappt.", failed = true) }
            )
        }
    }

    LaunchedEffect(incomingFile) {
        val uri = incomingFile ?: return@LaunchedEffect
        onIncomingFileHandled()
        readImportFile(uri, fromSettings = false)
    }

    pendingImport?.let { request ->
        ImportDialog(
            request = request,
            currentCount = guides.size,
            onMerge = { mergeImport(request) },
            onReplace = { replaceWithImport(request) },
            onDismiss = {
                pendingImport = null
                repository.discardImport()
            }
        )
    }

    fun dialHelper() {
        val phone = settings.helperPhone.trim()
        if (phone.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
        runCatching { context.startActivity(intent) }.onFailure { toast("Auf diesem Gerät kann man nicht telefonieren.") }
    }

    when (val current = screen) {
        Screen.Home -> {
            HomeScreen(
                guides = guides,
                settings = settings,
                onSelectGuide = { guide -> screen = Screen.GuideViewer(guide.id) },
                onCallHelper = ::dialHelper,
                onEnterEditMode = { screen = Screen.EditDashboard }
            )
        }

        is Screen.GuideViewer -> {
            val guide = guides.firstOrNull { it.id == current.guideId }
            if (guide == null) {
                screen = Screen.Home
            } else {
                GuideViewerScreen(
                    guide = guide,
                    settings = settings,
                    isSpeaking = isSpeaking,
                    resolveImage = { repository.getImageFile(it) },
                    onSpeak = { text, silentErrors ->
                        ttsHelper.speak(text, settings.speechRate, silentErrors = silentErrors)
                    },
                    onStopSpeaking = { ttsHelper.stop() },
                    isAppInstalled = { InstalledApps.isInstalled(context, it) },
                    onOpenApp = ::openApp,
                    onCallHelper = ::dialHelper,
                    onClose = { screen = Screen.Home }
                )
            }
        }

        Screen.EditDashboard -> {
            EditDashboardScreen(
                guides = guides,
                loadNotice = loadNotice,
                templates = remember { DefaultGuides.createAllTemplates() },
                onDismissNotice = {
                    repository.clearLoadNotice()
                    loadNotice = null
                },
                onAddTemplate = { template ->
                    // Eigene IDs vergeben, damit dieselbe Vorlage mehrfach benutzt werden kann
                    val fresh = DefaultGuides.createAllTemplates().first { it.title == template.title }
                    updateGuides(guides + fresh)
                    toast("„${fresh.title}“ hinzugefügt (ganz unten).")
                },
                onShareGuide = ::shareGuide,
                onAddGuide = {
                    val fresh = Guide(title = "", iconKey = "help", colorKey = "blue", steps = emptyList())
                    screen = Screen.GuideEditor(fresh, saved = fresh, isNew = true)
                },
                onEditGuide = { guide ->
                    screen = Screen.GuideEditor(guide, saved = guide, isNew = false)
                },
                onMoveGuide = { from, to ->
                    if (from in guides.indices && to in guides.indices) {
                        val mutable = guides.toMutableList()
                        val moved = mutable.removeAt(from)
                        mutable.add(to, moved)
                        updateGuides(mutable)
                    }
                },
                onDeleteGuide = { target ->
                    updateGuides(guides.filterNot { it.id == target.id })
                },
                onOpenSettings = {
                    backupStatus = null
                    screen = Screen.Settings
                },
                onExitEditMode = { screen = Screen.Home }
            )
        }

        is Screen.GuideEditor -> {
            GuideEditorScreen(
                initialGuide = current.guide,
                savedGuide = current.saved,
                resolveImage = { repository.getImageFile(it) },
                onImportImage = { uri ->
                    ImageUtils.importAndCompressImage(context, uri, repository.imagesDir)
                },
                onSave = { updated ->
                    val newList = if (current.isNew && guides.none { it.id == updated.id }) {
                        guides + updated
                    } else {
                        guides.map { if (it.id == updated.id) updated else it }
                    }
                    updateGuides(newList)
                    screen = Screen.EditDashboard
                },
                onEditStep = { draftGuide, stepIndex ->
                    screen = Screen.StepEditor(
                        editor = current.copy(guide = draftGuide),
                        stepIndex = stepIndex,
                        newStep = if (stepIndex > draftGuide.steps.lastIndex) GuideStep(text = "") else null
                    )
                },
                onCancel = { screen = Screen.EditDashboard }
            )
        }

        is Screen.StepEditor -> {
            val step = current.newStep ?: current.editor.guide.steps.getOrNull(current.stepIndex)
            if (step == null) {
                screen = current.editor
            } else {
                StepEditorScreen(
                    stepNumber = current.stepIndex + 1,
                    initialStep = step,
                    resolveImage = { repository.getImageFile(it) },
                    onImportImage = { uri ->
                        ImageUtils.importAndCompressImage(context, uri, repository.imagesDir)
                    },
                    onSave = { editedStep ->
                        val draft = current.editor.guide
                        val updatedSteps = when {
                            current.newStep == null -> draft.steps.mapIndexed { idx, old ->
                                if (idx == current.stepIndex) editedStep else old
                            }
                            editedStep.hasContent -> draft.steps + editedStep
                            else -> draft.steps
                        }
                        screen = current.editor.copy(guide = draft.copy(steps = updatedSteps))
                    },
                    onCancel = {
                        screen = current.editor
                    }
                )
            }
        }

        Screen.Settings -> {
            SettingsScreen(
                settings = settings,
                isSpeaking = isSpeaking,
                statusMessage = backupStatus,
                statusIsError = backupFailed,
                isBusy = isBusy,
                onSaveSettings = { updated ->
                    settings = updated
                    runCatching { repository.saveSettings(updated) }.onFailure {
                        toast("Speichern hat nicht geklappt. Ist noch Speicherplatz frei?")
                    }
                },
                onTestSpeech = { rate ->
                    ttsHelper.speak("Das ist ein Test für die Vorlesegeschwindigkeit.", rate)
                },
                onStopSpeech = { ttsHelper.stop() },
                onExportBackup = { uri ->
                    scope.launch {
                        isBusy = true
                        val res = withContext(Dispatchers.IO) { repository.exportBackupZip(uri, guides, settings) }
                        isBusy = false
                        res.fold(
                            onSuccess = { setStatus("Backup erfolgreich gespeichert.") },
                            onFailure = {
                                setStatus("Fehler beim Export: ${it.localizedMessage ?: "Unbekannt"}", failed = true)
                            }
                        )
                    }
                },
                onImportBackup = { uri -> readImportFile(uri, fromSettings = true) },
                onResetStarters = {
                    updateGuides(DefaultGuides.createStarterGuides())
                    setStatus("Die 6 Startbeispiele wurden wiederhergestellt.")
                },
                onBack = { screen = Screen.EditDashboard }
            )
        }
    }
}

/**
 * Rückfrage vor jedem Import. Aus den Einstellungen heraus darf alles ersetzt werden, eine von außen
 * geöffnete Datei (z. B. aus WhatsApp) kann dagegen nur Anleitungen hinzufügen und nie etwas löschen.
 */
@Composable
private fun ImportDialog(
    request: PendingImport,
    currentCount: Int,
    onMerge: () -> Unit,
    onReplace: () -> Unit,
    onDismiss: () -> Unit
) {
    val incoming = request.content.guides
    if (!request.fromSettings) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(if (incoming.size == 1) "Neue Anleitung" else "Neue Anleitungen") },
            text = {
                Text(
                    text = if (incoming.size == 1) {
                        "Möchtest du „${incoming.first().title}“ hinzufügen?"
                    } else {
                        "Möchtest du ${incoming.size} Anleitungen hinzufügen?"
                    },
                    fontSize = 21.sp,
                    lineHeight = 29.sp
                )
            },
            confirmButton = {
                Button(onClick = onMerge) { Text("Hinzufügen", fontSize = 19.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Nein", fontSize = 19.sp) }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Wie importieren?") },
        text = {
            Text(
                "Die Datei enthält ${incoming.size} Anleitung${if (incoming.size == 1) "" else "en"}.\n\n" +
                    "Hinzufügen: Deine $currentCount vorhandenen bleiben erhalten. Bereits früher importierte werden aktualisiert.\n\n" +
                    "Alles ersetzen: Deine $currentCount vorhandenen werden gelöscht" +
                    if (request.content.settings != null) " und die Einstellungen samt PIN überschrieben." else "."
            )
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onMerge) { Text("Hinzufügen", fontWeight = FontWeight.Bold) }
                TextButton(onClick = onReplace) { Text("Alles ersetzen", color = AppColors.MarkerRed) }
                TextButton(onClick = onDismiss) { Text("Abbrechen") }
            }
        }
    )
}
