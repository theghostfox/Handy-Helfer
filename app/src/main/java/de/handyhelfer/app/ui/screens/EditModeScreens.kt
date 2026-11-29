package de.handyhelfer.app.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.handyhelfer.app.model.AppSettings
import de.handyhelfer.app.model.Guide
import de.handyhelfer.app.model.GuideStep
import de.handyhelfer.app.model.HighlightMarker
import de.handyhelfer.app.model.MarkerStyle
import de.handyhelfer.app.ui.components.AnnotatedScreenshot
import de.handyhelfer.app.ui.theme.AppColors
import de.handyhelfer.app.ui.theme.IconOptions
import de.handyhelfer.app.ui.theme.TilePalettes
import de.handyhelfer.app.ui.theme.iconForKey
import de.handyhelfer.app.ui.theme.paletteForKey
import java.io.File

// ---------------------------------------------------------------------------
// 1. Übersicht im Bearbeitungsmodus
// ---------------------------------------------------------------------------

@Composable
fun EditDashboardScreen(
    guides: List<Guide>,
    onAddGuide: () -> Unit,
    onEditGuide: (Guide) -> Unit,
    onMoveGuide: (Int, Int) -> Unit,
    onDeleteGuide: (Guide) -> Unit,
    onOpenSettings: () -> Unit,
    onExitEditMode: () -> Unit
) {
    var guideToDelete by remember { mutableStateOf<Guide?>(null) }

    BackHandler { onExitEditMode() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .navigationBarsPadding()
    ) {
        // Dunkler eindeutiger Bearbeitungs-Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.EditHeaderBg)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bearbeitungsmodus",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Anleitungen & Einstellungen pflegen",
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp
                )
            }
            Button(
                onClick = onExitEditMode,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.CallGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Fertig", fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddGuide,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Neue Anleitung", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Einstellungen")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Optionen")
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            guides.forEachIndexed { index, guide ->
                val palette = paletteForKey(guide.colorKey)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
                    border = BorderStroke(1.dp, AppColors.Border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(palette.tintBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconForKey(guide.iconKey),
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onEditGuide(guide) }
                        ) {
                            Text(
                                text = guide.title,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${guide.steps.size} Schritt${if (guide.steps.size == 1) "" else "e"}",
                                fontSize = 13.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                        IconButton(
                            onClick = { onMoveGuide(index, index - 1) },
                            enabled = index > 0
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Nach oben")
                        }
                        IconButton(
                            onClick = { onMoveGuide(index, index + 1) },
                            enabled = index < guides.lastIndex
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Nach unten")
                        }
                        IconButton(onClick = { onEditGuide(guide) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Bearbeiten", tint = AppColors.PrimaryBlue)
                        }
                        IconButton(onClick = { guideToDelete = guide }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Löschen", tint = AppColors.MarkerRed)
                        }
                    }
                }
            }
        }
    }

    guideToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { guideToDelete = null },
            title = { Text("Anleitung löschen?") },
            text = { Text("Möchtest du „${target.title}“ wirklich dauerhaft entfernen?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteGuide(target)
                    guideToDelete = null
                }) {
                    Text("Löschen", color = AppColors.MarkerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { guideToDelete = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

// ---------------------------------------------------------------------------
// 2. Anleitung bearbeiten (Titel, Symbol, Farbe, Schritte)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuideEditorScreen(
    initialGuide: Guide,
    onSave: (Guide) -> Unit,
    onEditStep: (Guide, Int) -> Unit,
    onCancel: () -> Unit
) {
    var title by remember(initialGuide.id) { mutableStateOf(initialGuide.title) }
    var iconKey by remember(initialGuide.id) { mutableStateOf(initialGuide.iconKey) }
    var colorKey by remember(initialGuide.id) { mutableStateOf(initialGuide.colorKey) }
    var steps by remember(initialGuide.id, initialGuide.steps) { mutableStateOf(initialGuide.steps) }

    fun currentGuide(): Guide = initialGuide.copy(
        title = title.trim().ifBlank { "Neue Anleitung" },
        iconKey = iconKey,
        colorKey = colorKey,
        steps = steps
    )

    BackHandler { onSave(currentGuide()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.EditHeaderBg)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = Color.White)
                }
                Text(
                    text = "Anleitung bearbeiten",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Button(
                onClick = { onSave(currentGuide()) },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.CallGreen),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Speichern", fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Titel auf der Kachel (kurz & klar)") },
                placeholder = { Text("z. B. Foto schicken") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Farbauswahl
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Kachel-Farbe", fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TilePalettes.forEach { pal ->
                        val selected = pal.key == colorKey
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(pal.accent)
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) AppColors.TextPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorKey = pal.key },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            // Symbolauswahl
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Symbol", fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
                val activePalette = paletteForKey(colorKey)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconOptions.forEach { opt ->
                        val selected = opt.key == iconKey
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) activePalette.tintBg else AppColors.Surface)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) activePalette.accent else AppColors.Border,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { iconKey = opt.key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = opt.label,
                                tint = if (selected) activePalette.accent else AppColors.TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Schritte-Liste
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Schritte (${steps.size})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
                FilledTonalButton(
                    onClick = {
                        val updatedSteps = steps + GuideStep(text = "")
                        steps = updatedSteps
                        val updatedGuide = currentGuide().copy(steps = updatedSteps)
                        onEditStep(updatedGuide, updatedSteps.lastIndex)
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Schritt +")
                }
            }

            if (steps.isEmpty()) {
                Text(
                    text = "Tippe auf „Schritt +“, um den ersten Schritt mit Text & optionalem Screenshot anzulegen.",
                    color = AppColors.TextSecondary,
                    fontSize = 14.sp
                )
            }

            steps.forEachIndexed { idx, step ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
                    border = BorderStroke(1.dp, AppColors.Border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onEditStep(currentGuide(), idx) }
                        ) {
                            Text(
                                text = "Schritt ${idx + 1}" + if (step.imageFileName != null) " • mit Bild" else "",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.PrimaryBlue
                            )
                            Text(
                                text = step.text.ifBlank { "(Noch kein Text – zum Bearbeiten tippen)" },
                                fontSize = 15.sp,
                                color = AppColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    val mutable = steps.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx - 1, item)
                                    steps = mutable
                                }
                            },
                            enabled = idx > 0
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Hoch")
                        }
                        IconButton(
                            onClick = {
                                if (idx < steps.lastIndex) {
                                    val mutable = steps.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx + 1, item)
                                    steps = mutable
                                }
                            },
                            enabled = idx < steps.lastIndex
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Runter")
                        }
                        IconButton(onClick = { onEditStep(currentGuide(), idx) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Bearbeiten", tint = AppColors.PrimaryBlue)
                        }
                        IconButton(onClick = {
                            steps = steps.filterIndexed { i, _ -> i != idx }
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Löschen", tint = AppColors.MarkerRed)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Einzelnen Schritt bearbeiten + Screenshot & roten Kreis per Finger setzen
// ---------------------------------------------------------------------------

@Composable
fun StepEditorScreen(
    stepNumber: Int,
    initialStep: GuideStep,
    resolveImage: (String?) -> File?,
    onImportImage: (Uri) -> String?,
    onSave: (GuideStep) -> Unit,
    onCancel: () -> Unit
) {
    var text by remember(initialStep.id) { mutableStateOf(initialStep.text) }
    var imageFileName by remember(initialStep.id) { mutableStateOf(initialStep.imageFileName) }
    var marker by remember(initialStep.id) { mutableStateOf(initialStep.marker) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = onImportImage(uri)
            if (saved != null) {
                imageFileName = saved
                if (marker == null) {
                    marker = HighlightMarker(x = 0.5f, y = 0.5f, radius = 0.09f)
                }
            }
        }
    }

    fun buildStep(): GuideStep = initialStep.copy(
        text = text.trim(),
        imageFileName = imageFileName,
        marker = if (imageFileName != null) marker else null
    )

    BackHandler { onSave(buildStep()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.EditHeaderBg)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = Color.White)
                }
                Text(
                    text = "Schritt $stepNumber bearbeiten",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Button(
                onClick = { onSave(buildStep()) },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.CallGreen),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Übernehmen", fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Kurzer, klarer Satz für Oma") },
                placeholder = { Text("z. B. Tippe unten rechts auf den grünen Pfeil.") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (imageFileName == null) "Screenshot wählen" else "Bild ändern")
                }

                if (imageFileName != null) {
                    OutlinedButton(
                        onClick = {
                            imageFileName = null
                            marker = null
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Bild entfernen", tint = AppColors.MarkerRed)
                    }
                }
            }

            val imgFile = resolveImage(imageFileName)
            if (imgFile != null) {
                Text(
                    text = "Auf das Bild tippen oder ziehen, um den roten Kreis genau zu setzen:",
                    fontSize = 14.sp,
                    color = AppColors.TextSecondary
                )

                AnnotatedScreenshot(
                    imageFile = imgFile,
                    marker = marker,
                    maxHeight = 360.dp,
                    onMarkerMove = { nx, ny ->
                        val cur = marker ?: HighlightMarker(x = nx, y = ny)
                        marker = cur.copy(x = nx, y = ny)
                    }
                )

                if (marker != null) {
                    val m = marker!!
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppColors.Surface)
                            .border(1.dp, AppColors.Border, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Kreisgröße anpassen", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Slider(
                            value = m.radius,
                            onValueChange = { marker = m.copy(radius = it) },
                            valueRange = 0.04f..0.24f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val nextStyle = if (m.style == MarkerStyle.CIRCLE) {
                                        MarkerStyle.CIRCLE_WITH_ARROW
                                    } else {
                                        MarkerStyle.CIRCLE
                                    }
                                    marker = m.copy(style = nextStyle)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    if (m.style == MarkerStyle.CIRCLE) "Pfeil hinzufügen" else "Nur Kreis"
                                )
                            }
                            TextButton(onClick = { marker = null }) {
                                Text("Kreis weg", color = AppColors.MarkerRed)
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { marker = HighlightMarker(x = 0.5f, y = 0.5f) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Roten Markierungskreis einblenden")
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Einstellungen & ZIP-Backup
// ---------------------------------------------------------------------------

@Composable
fun SettingsScreen(
    settings: AppSettings,
    statusMessage: String?,
    onSaveSettings: (AppSettings) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onResetStarters: () -> Unit,
    onBack: () -> Unit
) {
    var helperName by remember(settings) { mutableStateOf(settings.helperName) }
    var helperPhone by remember(settings) { mutableStateOf(settings.helperPhone) }
    var extraLargeText by remember(settings) { mutableStateOf(settings.extraLargeText) }
    var slowSpeech by remember(settings) { mutableStateOf(settings.slowSpeech) }
    var confirmReset by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    fun persist() {
        onSaveSettings(
            AppSettings(
                helperName = helperName.trim(),
                helperPhone = helperPhone.trim(),
                extraLargeText = extraLargeText,
                slowSpeech = slowSpeech
            )
        )
    }

    BackHandler {
        persist()
        onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.EditHeaderBg)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    persist()
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = Color.White)
                }
                Text(
                    text = "Optionen & Backup",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Button(
                onClick = {
                    persist()
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.CallGreen),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Speichern", fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!statusMessage.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF3)),
                    border = BorderStroke(1.dp, AppColors.CallGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMessage,
                        color = AppColors.CallGreen,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Text("Hilfe-Anruf-Button", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = helperName,
                onValueChange = { helperName = it },
                label = { Text("Name (z. B. Lukas oder Enkel)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = helperPhone,
                onValueChange = { helperPhone = it },
                label = { Text("Telefonnummer (leer = Button ausgeblendet)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()

            Text("Darstellung & Vorlesen", fontSize = 17.sp, fontWeight = FontWeight.Bold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Extra große Schrift", fontWeight = FontWeight.SemiBold)
                    Text("Vergrößert Kachel- und Schritt-Texte zusätzlich", fontSize = 13.sp, color = AppColors.TextSecondary)
                }
                Switch(checked = extraLargeText, onCheckedChange = { extraLargeText = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Langsam vorlesen", fontWeight = FontWeight.SemiBold)
                    Text("Deutlicheres Tempo für die Sprachausgabe", fontSize = 13.sp, color = AppColors.TextSecondary)
                }
                Switch(checked = slowSpeech, onCheckedChange = { slowSpeech = it })
            }

            HorizontalDivider()

            Text("Sicherung (ZIP-Backup)", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "Sichert alle Anleitungen, Screenshots und Einstellungen als eine ZIP-Datei – ideal bei Handywechsel.",
                fontSize = 13.sp,
                color = AppColors.TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { exportLauncher.launch("HandyHelfer-Backup.zip") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exportieren")
                }

                OutlinedButton(
                    onClick = {
                        importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importieren")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { confirmReset = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, tint = AppColors.MarkerRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Standard-Beispiele wiederherstellen", color = AppColors.MarkerRed)
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Beispiele wiederherstellen?") },
            text = { Text("Alle aktuellen Anleitungen werden durch die 6 Pixel-Startbeispiele ersetzt.") },
            confirmButton = {
                TextButton(onClick = {
                    onResetStarters()
                    confirmReset = false
                }) {
                    Text("Zurücksetzen", color = AppColors.MarkerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}
