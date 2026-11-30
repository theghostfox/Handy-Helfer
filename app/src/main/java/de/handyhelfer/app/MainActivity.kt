package de.handyhelfer.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import de.handyhelfer.app.data.AppRepository
import de.handyhelfer.app.data.DefaultGuides
import de.handyhelfer.app.model.Guide
import de.handyhelfer.app.ui.screens.EditDashboardScreen
import de.handyhelfer.app.ui.screens.GuideEditorScreen
import de.handyhelfer.app.ui.screens.GuideViewerScreen
import de.handyhelfer.app.ui.screens.HomeScreen
import de.handyhelfer.app.ui.screens.SettingsScreen
import de.handyhelfer.app.ui.screens.StepEditorScreen
import de.handyhelfer.app.ui.theme.HandyHelferTheme
import de.handyhelfer.app.util.ImageUtils
import de.handyhelfer.app.util.TtsHelper

private sealed interface Screen {
    data object Home : Screen
    data class GuideViewer(val guideId: String) : Screen
    data object EditDashboard : Screen
    data class GuideEditor(val guide: Guide, val isNew: Boolean) : Screen
    data class StepEditor(val guide: Guide, val isNewGuide: Boolean, val stepIndex: Int) : Screen
    data object Settings : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HandyHelferTheme {
                HandyHelferApp()
            }
        }
    }
}

@Composable
private fun HandyHelferApp() {
    val context = LocalContext.current
    val repository = remember { AppRepository(context) }

    var guides by remember { mutableStateOf(repository.loadGuides()) }
    var settings by remember { mutableStateOf(repository.loadSettings()) }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var isSpeaking by remember { mutableStateOf(false) }
    var backupStatus by remember { mutableStateOf<String?>(null) }

    val ttsHelper = remember {
        TtsHelper(context) { speaking -> isSpeaking = speaking }
    }
    DisposableEffect(Unit) {
        onDispose { ttsHelper.shutdown() }
    }

    fun updateGuides(newList: List<Guide>) {
        guides = newList
        repository.saveGuides(newList)
    }

    fun dialHelper() {
        val phone = settings.helperPhone.trim()
        if (phone.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
        context.startActivity(intent)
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
                    onCallHelper = ::dialHelper,
                    onClose = { screen = Screen.Home }
                )
            }
        }

        Screen.EditDashboard -> {
            EditDashboardScreen(
                guides = guides,
                onAddGuide = {
                    val fresh = Guide(title = "", iconKey = "help", colorKey = "blue", steps = emptyList())
                    screen = Screen.GuideEditor(fresh, isNew = true)
                },
                onEditGuide = { guide ->
                    screen = Screen.GuideEditor(guide, isNew = false)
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
                        guide = draftGuide,
                        isNewGuide = current.isNew,
                        stepIndex = stepIndex
                    )
                },
                onCancel = { screen = Screen.EditDashboard }
            )
        }

        is Screen.StepEditor -> {
            val step = current.guide.steps.getOrNull(current.stepIndex)
            if (step == null) {
                screen = Screen.GuideEditor(current.guide, current.isNewGuide)
            } else {
                StepEditorScreen(
                    stepNumber = current.stepIndex + 1,
                    initialStep = step,
                    resolveImage = { repository.getImageFile(it) },
                    onImportImage = { uri ->
                        ImageUtils.importAndCompressImage(context, uri, repository.imagesDir)
                    },
                    onSave = { editedStep ->
                        val updatedSteps = current.guide.steps.mapIndexed { idx, old ->
                            if (idx == current.stepIndex) editedStep else old
                        }
                        val updatedGuide = current.guide.copy(steps = updatedSteps)
                        screen = Screen.GuideEditor(updatedGuide, current.isNewGuide)
                    },
                    onCancel = {
                        screen = Screen.GuideEditor(current.guide, current.isNewGuide)
                    }
                )
            }
        }

        Screen.Settings -> {
            SettingsScreen(
                settings = settings,
                isSpeaking = isSpeaking,
                statusMessage = backupStatus,
                onSaveSettings = { updated ->
                    settings = updated
                    repository.saveSettings(updated)
                },
                onTestSpeech = { rate ->
                    ttsHelper.speak("Das ist ein Test für die Vorlesegeschwindigkeit.", rate)
                },
                onStopSpeech = { ttsHelper.stop() },
                onExportBackup = { uri ->
                    val res = repository.exportBackupZip(uri, guides, settings)
                    backupStatus = if (res.isSuccess) {
                        "Backup erfolgreich gespeichert."
                    } else {
                        "Fehler beim Export: ${res.exceptionOrNull()?.localizedMessage ?: "Unbekannt"}"
                    }
                },
                onImportBackup = { uri ->
                    val res = repository.importBackupZip(uri)
                    if (res.isSuccess) {
                        val (importedGuides, importedSettings) = res.getOrThrow()
                        guides = importedGuides
                        settings = importedSettings
                        backupStatus = "Backup mit ${importedGuides.size} Anleitungen wiederhergestellt."
                    } else {
                        backupStatus = "Fehler beim Import: ${res.exceptionOrNull()?.localizedMessage ?: "Unbekannt"}"
                    }
                },
                onResetStarters = {
                    updateGuides(DefaultGuides.createStarterGuides())
                    backupStatus = "Die 6 Startbeispiele wurden wiederhergestellt."
                },
                onBack = { screen = Screen.EditDashboard }
            )
        }
    }
}
