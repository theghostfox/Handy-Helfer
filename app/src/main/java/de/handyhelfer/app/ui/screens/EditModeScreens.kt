package de.handyhelfer.app.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.handyhelfer.app.data.LoadNotice
import de.handyhelfer.app.model.AppSettings
import de.handyhelfer.app.model.Guide
import de.handyhelfer.app.model.GuideStep
import de.handyhelfer.app.model.HighlightMarker
import de.handyhelfer.app.model.MarkerStyle
import de.handyhelfer.app.ui.components.AnnotatedScreenshot
import de.handyhelfer.app.ui.components.AppPickerDialog
import de.handyhelfer.app.ui.components.UnsavedChangesDialog
import de.handyhelfer.app.ui.components.rememberThumbnailBitmap
import de.handyhelfer.app.ui.theme.AppColors
import de.handyhelfer.app.ui.theme.IconOptions
import de.handyhelfer.app.ui.theme.TilePalettes
import de.handyhelfer.app.ui.theme.iconForKey
import de.handyhelfer.app.ui.theme.paletteForKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// 1. Übersicht im Bearbeitungsmodus
// ---------------------------------------------------------------------------

@Composable
fun EditDashboardScreen(
    guides: List<Guide>,
    loadNotice: LoadNotice?,
    templates: List<Guide>,
    onDismissNotice: () -> Unit,
    onAddGuide: () -> Unit,
    onAddTemplate: (Guide) -> Unit,
    onShareGuide: (Guide) -> Unit,
    onEditGuide: (Guide) -> Unit,
    onMoveGuide: (Int, Int) -> Unit,
    onDeleteGuide: (Guide) -> Unit,
    onOpenSettings: () -> Unit,
    onExitEditMode: () -> Unit
) {
    var guideToDelete by remember { mutableStateOf<Guide?>(null) }
    var showTemplates by remember { mutableStateOf(false) }

    BackHandler { onExitEditMode() }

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

            OutlinedButton(
                onClick = { showTemplates = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.LibraryAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Fertige Vorlage hinzufügen")
            }

            if (loadNotice != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                    border = BorderStroke(1.dp, Color(0xFFB45309))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = when (loadNotice) {
                                LoadNotice.RESTORED_FROM_BACKUP_COPY ->
                                    "Die gespeicherten Anleitungen waren beschädigt. Der letzte gute Stand wurde wiederhergestellt. Bitte prüfe, ob die letzte Änderung fehlt."
                                LoadNotice.RESET_TO_STARTERS ->
                                    "Die gespeicherten Anleitungen waren beschädigt und ließen sich nicht wiederherstellen. Es werden die Startbeispiele gezeigt. Falls du ein ZIP-Backup hast, kannst du es unter „Optionen“ importieren."
                            },
                            fontSize = 14.sp,
                            color = AppColors.TextPrimary
                        )
                        TextButton(onClick = onDismissNotice, modifier = Modifier.align(Alignment.End)) {
                            Text("Verstanden")
                        }
                    }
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
                            .clickable { onEditGuide(guide) }
                            .padding(start = 12.dp, end = 12.dp, top = 12.dp),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = guide.title,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val withoutText = guide.steps.count { it.text.isBlank() }
                            Text(
                                text = "${guide.steps.size} Schritt${if (guide.steps.size == 1) "" else "e"}" +
                                    if (withoutText > 0) " • $withoutText ohne Text" else "",
                                fontSize = 13.sp,
                                color = if (withoutText > 0) Color(0xFFB45309) else AppColors.TextSecondary
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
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
                        IconButton(onClick = { onShareGuide(guide) }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Teilen", tint = AppColors.CallGreen)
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

    if (showTemplates) {
        AlertDialog(
            onDismissRequest = { showTemplates = false },
            title = { Text("Vorlage hinzufügen") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    templates.forEach { template ->
                        val palette = paletteForKey(template.colorKey)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showTemplates = false
                                    onAddTemplate(template)
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = iconForKey(template.iconKey),
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(template.title, fontSize = 17.sp, color = AppColors.TextPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplates = false }) { Text("Abbrechen") }
            }
        )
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
// 2. Anleitung bearbeiten (Titel, Symbol, Farbe, Schritte + Multi-Screenshot-Import)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuideEditorScreen(
    initialGuide: Guide,
    savedGuide: Guide,
    resolveImage: (String?) -> File?,
    onImportImage: (Uri) -> String?,
    onSave: (Guide) -> Unit,
    onEditStep: (Guide, Int) -> Unit,
    onCancel: () -> Unit
) {
    var title by remember(initialGuide.id) { mutableStateOf(initialGuide.title) }
    var iconKey by remember(initialGuide.id) { mutableStateOf(initialGuide.iconKey) }
    var colorKey by remember(initialGuide.id) { mutableStateOf(initialGuide.colorKey) }
    var steps by remember(initialGuide.id, initialGuide.steps) { mutableStateOf(initialGuide.steps) }
    var isImportingImages by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isImportingImages = true
                val newSteps = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        val saved = onImportImage(uri)
                        saved?.let {
                            GuideStep(
                                text = "",
                                imageFileName = it,
                                marker = null
                            )
                        }
                    }
                }
                if (newSteps.isNotEmpty()) {
                    steps = steps + newSteps
                }
                isImportingImages = false
            }
        }
    }

    fun currentGuide(): Guide = initialGuide.copy(
        title = title.trim().ifBlank { "Neue Anleitung" },
        iconKey = iconKey,
        colorKey = colorKey,
        steps = steps
    )

    // Pfeil oben links und Zurück-Geste verhalten sich gleich: Bei Änderungen wird immer nachgefragt
    var confirmLeave by remember { mutableStateOf(false) }
    fun requestLeave() {
        val unchanged = currentGuide().copy(title = title.trim()) == savedGuide.copy(title = savedGuide.title.trim())
        if (unchanged && !isImportingImages) onCancel() else confirmLeave = true
    }

    BackHandler { requestLeave() }
    if (confirmLeave) {
        UnsavedChangesDialog(
            saveEnabled = !isImportingImages,
            onSave = { onSave(currentGuide()) },
            onDiscard = onCancel,
            onDismiss = { confirmLeave = false }
        )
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
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { requestLeave() }) {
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

            // Schritte-Kopfzeile + Multi-Screenshot-Import
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Schritte (${steps.size})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            // Index hinter dem letzten Schritt = neuer Schritt
                            onEditStep(currentGuide(), steps.size)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Schritt +")
                    }

                    Button(
                        onClick = {
                            multiPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isImportingImages,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isImportingImages) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isImportingImages) "Lädt..." else "Mehrere Bilder")
                    }
                }
            }

            if (steps.isEmpty()) {
                Text(
                    text = "Tipp: Mit „Mehrere Bilder“ kannst du direkt alle Screenshots auf einmal als Schritte anlegen und danach nur noch kurz Text & Markierung ergänzen.",
                    color = AppColors.TextSecondary,
                    fontSize = 14.sp
                )
            }

            steps.forEachIndexed { idx, step ->
                val thumbFile = resolveImage(step.imageFileName)
                val thumbBitmap = rememberThumbnailBitmap(thumbFile)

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
                        if (thumbBitmap != null) {
                            Image(
                                bitmap = thumbBitmap.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, AppColors.Border, RoundedCornerShape(8.dp))
                                    .clickable { onEditStep(currentGuide(), idx) }
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onEditStep(currentGuide(), idx) }
                        ) {
                            val badge = buildString {
                                append("Schritt ${idx + 1}")
                                if (step.imageFileName != null) append(" • Bild")
                                if (step.appPackage != null) append(" • App")
                                if (step.marker != null) {
                                    append(
                                        when (step.marker.style) {
                                            MarkerStyle.CIRCLE -> " • Kreis"
                                            MarkerStyle.CIRCLE_WITH_ARROW -> " • Pfeil"
                                            MarkerStyle.SWIPE_ARROW -> " • Wischen"
                                        }
                                    )
                                }
                            }
                            Text(
                                text = badge,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.PrimaryBlue
                            )
                            Text(
                                text = step.text.ifBlank { "Text fehlt noch – zum Bearbeiten tippen" },
                                fontSize = 15.sp,
                                color = if (step.text.isBlank()) Color(0xFFB45309) else AppColors.TextPrimary,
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
// 3. Einzelnen Schritt bearbeiten: Screenshot, Ausschnitt (Zoom) & 3 Markierungen
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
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
    var cropTop by remember(initialStep.id) { mutableFloatStateOf(initialStep.cropTop.coerceIn(0f, 0.70f)) }
    var appPackage by remember(initialStep.id) { mutableStateOf(initialStep.appPackage) }
    var appLabel by remember(initialStep.id) { mutableStateOf(initialStep.appLabel) }
    var showAppPicker by remember { mutableStateOf(false) }
    var isImportingImage by remember { mutableStateOf(false) }
    var importFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var cropBottom by remember(initialStep.id) {
        mutableFloatStateOf(initialStep.cropBottom.coerceIn((initialStep.cropTop + 0.30f).coerceAtMost(1f), 1f))
    }

    fun updateCrop(newTop: Float, newBottom: Float) {
        val safeTop = newTop.coerceIn(0f, 0.70f)
        val safeBottom = newBottom.coerceIn((safeTop + 0.30f).coerceAtMost(1f), 1f)
        cropTop = safeTop
        cropBottom = safeBottom
        // Falls eine Markierung außerhalb des neuen Ausschnitts liegt, sanft ins Sichtfeld holen
        marker?.let { m ->
            val span = (safeBottom - safeTop).coerceAtLeast(0.30f)
            val minY = safeTop + 0.08f * span
            val maxY = safeBottom - 0.08f * span
            val clampedY = if (m.y < safeTop || m.y > safeBottom) m.y.coerceIn(minY, maxY) else m.y
            val clampedEndY = if (m.endY < safeTop || m.endY > safeBottom) m.endY.coerceIn(minY, maxY) else m.endY
            if (clampedY != m.y || clampedEndY != m.endY) {
                marker = m.copy(y = clampedY, endY = clampedEndY)
            }
        }
    }

    fun switchMarkerStyle(newStyle: MarkerStyle) {
        val span = (cropBottom - cropTop).coerceAtLeast(0.30f)
        val midY = cropTop + span * 0.5f
        val cur = marker
        marker = if (cur == null) {
            if (newStyle == MarkerStyle.SWIPE_ARROW) {
                HighlightMarker(
                    x = 0.5f,
                    y = (midY + span * 0.22f).coerceIn(0.08f, 0.92f),
                    endX = 0.5f,
                    endY = (midY - span * 0.22f).coerceIn(0.08f, 0.92f),
                    style = MarkerStyle.SWIPE_ARROW
                )
            } else {
                HighlightMarker(x = 0.5f, y = midY, radius = 0.09f, style = newStyle)
            }
        } else if (newStyle == MarkerStyle.SWIPE_ARROW && cur.style != MarkerStyle.SWIPE_ARROW) {
            val defaultEndY = if (cur.y > midY) {
                (cur.y - span * 0.32f).coerceAtLeast(cropTop + span * 0.10f)
            } else {
                (cur.y + span * 0.32f).coerceAtMost(cropBottom - span * 0.10f)
            }
            cur.copy(style = MarkerStyle.SWIPE_ARROW, endX = cur.x, endY = defaultEndY)
        } else {
            cur.copy(style = newStyle)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImportingImage = true
                val saved = withContext(Dispatchers.IO) { onImportImage(uri) }
                isImportingImage = false
                importFailed = saved == null
                if (saved != null) {
                    imageFileName = saved
                    cropTop = 0f
                    cropBottom = 1f
                    if (marker == null) {
                        marker = HighlightMarker(x = 0.5f, y = 0.5f, radius = 0.09f)
                    }
                }
            }
        }
    }

    fun buildStep(): GuideStep = initialStep.copy(
        text = text.trim(),
        imageFileName = imageFileName,
        marker = if (imageFileName != null) marker else null,
        cropTop = if (imageFileName != null) cropTop else 0f,
        cropBottom = if (imageFileName != null) cropBottom else 1f,
        appPackage = appPackage,
        appLabel = appLabel
    )

    var confirmLeave by remember { mutableStateOf(false) }
    fun requestLeave() {
        if (buildStep() == initialStep && !isImportingImage) onCancel() else confirmLeave = true
    }

    BackHandler { requestLeave() }
    if (confirmLeave) {
        UnsavedChangesDialog(
            saveEnabled = !isImportingImage,
            onSave = { onSave(buildStep()) },
            onDiscard = onCancel,
            onDismiss = { confirmLeave = false }
        )
    }
    if (showAppPicker) {
        AppPickerDialog(
            onPick = { app ->
                appPackage = app.packageName
                appLabel = app.label
                showAppPicker = false
            },
            onDismiss = { showAppPicker = false }
        )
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
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { requestLeave() }) {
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
                    enabled = !isImportingImage,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        when {
                            isImportingImage -> "Lädt..."
                            imageFileName == null -> "Screenshot wählen"
                            else -> "Bild ändern"
                        }
                    )
                }

                if (imageFileName != null) {
                    OutlinedButton(
                        onClick = {
                            imageFileName = null
                            marker = null
                            cropTop = 0f
                            cropBottom = 1f
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Bild entfernen", tint = AppColors.MarkerRed)
                    }
                }
            }

            if (importFailed) {
                Text("Das Bild konnte nicht geladen werden.", color = AppColors.MarkerRed, fontSize = 14.sp)
            }

            // Optionaler Knopf, der direkt die passende App öffnet
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showAppPicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (appPackage == null) "Knopf „App öffnen“ hinzufügen" else "Knopf: „${appLabel ?: appPackage} öffnen“")
                }
                if (appPackage != null) {
                    OutlinedButton(
                        onClick = {
                            appPackage = null
                            appLabel = null
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "App-Knopf entfernen", tint = AppColors.MarkerRed)
                    }
                }
            }

            val imgFile = resolveImage(imageFileName)
            if (imgFile != null) {
                val hint = when (marker?.style) {
                    MarkerStyle.SWIPE_ARROW -> "Wische mit dem Finger auf dem Bild (oder ziehe Startpunkt / Pfeilspitze):"
                    else -> "Auf das Bild tippen oder ziehen, um die rote Markierung zu setzen:"
                }
                Text(text = hint, fontSize = 14.sp, color = AppColors.TextSecondary)

                AnnotatedScreenshot(
                    imageFile = imgFile,
                    marker = marker,
                    cropTop = cropTop,
                    cropBottom = cropBottom,
                    maxHeight = 360.dp,
                    onMarkerChange = { updated -> marker = updated }
                )

                // Markierungs-Optionen (Kreis / Kreis+Pfeil / Wisch-Pfeil / Aus)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.Surface)
                        .border(1.dp, AppColors.Border, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Markierung", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        if (marker != null) {
                            TextButton(onClick = { marker = null }) {
                                Text("Entfernen", color = AppColors.MarkerRed)
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = marker?.style == MarkerStyle.CIRCLE,
                            onClick = { switchMarkerStyle(MarkerStyle.CIRCLE) },
                            label = { Text("Kreis") }
                        )
                        FilterChip(
                            selected = marker?.style == MarkerStyle.CIRCLE_WITH_ARROW,
                            onClick = { switchMarkerStyle(MarkerStyle.CIRCLE_WITH_ARROW) },
                            label = { Text("Kreis + Pfeil") }
                        )
                        FilterChip(
                            selected = marker?.style == MarkerStyle.SWIPE_ARROW,
                            onClick = { switchMarkerStyle(MarkerStyle.SWIPE_ARROW) },
                            label = { Text("Wisch-Pfeil") }
                        )
                    }

                    val m = marker
                    if (m != null && m.style != MarkerStyle.SWIPE_ARROW) {
                        Text("Kreisgröße", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = AppColors.TextSecondary)
                        Slider(
                            value = m.radius,
                            onValueChange = { marker = m.copy(radius = it) },
                            valueRange = 0.04f..0.24f
                        )
                    }
                }

                // Screenshot-Ausschnitt (Zoom/Crop)
                val cropSpan = (cropBottom - cropTop).coerceIn(0.30f, 1.0f)
                val isFull = cropTop <= 0.01f && cropBottom >= 0.99f
                val isTopPreset = cropTop <= 0.01f && abs(cropBottom - 0.55f) < 0.03f
                val isMidPreset = abs(cropTop - 0.22f) < 0.03f && abs(cropBottom - 0.78f) < 0.03f
                val isBottomPreset = abs(cropTop - 0.45f) < 0.03f && cropBottom >= 0.99f

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.Surface)
                        .border(1.dp, AppColors.Border, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Ausschnitt (Zoom)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = isFull,
                            onClick = { updateCrop(0f, 1f) },
                            label = { Text("Ganz") }
                        )
                        FilterChip(
                            selected = isTopPreset,
                            onClick = { updateCrop(0f, 0.55f) },
                            label = { Text("Oben") }
                        )
                        FilterChip(
                            selected = isMidPreset,
                            onClick = { updateCrop(0.22f, 0.78f) },
                            label = { Text("Mitte") }
                        )
                        FilterChip(
                            selected = isBottomPreset,
                            onClick = { updateCrop(0.45f, 1f) },
                            label = { Text("Unten") }
                        )
                    }

                    Text(
                        text = "Ausschnitt-Höhe: ${(cropSpan * 100).roundToInt()} %",
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary
                    )
                    Slider(
                        value = cropSpan,
                        onValueChange = { newSpan ->
                            val center = (cropTop + cropBottom) / 2f
                            val clampedSpan = newSpan.coerceIn(0.35f, 1.0f)
                            val newTop = (center - clampedSpan / 2f).coerceIn(0f, 1f - clampedSpan)
                            updateCrop(newTop, newTop + clampedSpan)
                        },
                        valueRange = 0.35f..1.0f
                    )

                    if (cropSpan < 0.98f) {
                        val maxTop = (1f - cropSpan).coerceAtLeast(0.01f)
                        Text(
                            text = "Position (Oben ↔ Unten)",
                            fontSize = 13.sp,
                            color = AppColors.TextSecondary
                        )
                        Slider(
                            value = cropTop.coerceIn(0f, maxTop),
                            onValueChange = { newTop ->
                                updateCrop(newTop, newTop + cropSpan)
                            },
                            valueRange = 0f..maxTop
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Einstellungen & ZIP-Backup
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    isSpeaking: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    isBusy: Boolean,
    onSaveSettings: (AppSettings) -> Unit,
    onTestSpeech: (Float) -> Unit,
    onStopSpeech: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onResetStarters: () -> Unit,
    onBack: () -> Unit
) {
    var homeTitle by remember(settings) { mutableStateOf(settings.homeTitle) }
    var helperName by remember(settings) { mutableStateOf(settings.helperName) }
    var helperPhone by remember(settings) { mutableStateOf(settings.helperPhone) }
    var extraLargeText by remember(settings) { mutableStateOf(settings.extraLargeText) }
    var singleColumnHome by remember(settings) { mutableStateOf(settings.singleColumnHome) }
    var keepScreenOn by remember(settings) { mutableStateOf(settings.keepScreenOn) }
    var showReadButton by remember(settings) { mutableStateOf(settings.showReadButton) }
    var autoReadSteps by remember(settings) { mutableStateOf(settings.autoReadSteps) }
    var speechRate by remember(settings) { mutableFloatStateOf(settings.speechRate.coerceIn(0.60f, 1.00f)) }
    var doubleTapProtection by remember(settings) { mutableStateOf(settings.doubleTapProtection) }
    var hapticFeedbackEnabled by remember(settings) { mutableStateOf(settings.hapticFeedbackEnabled) }
    var unlockHoldSeconds by remember(settings) { mutableFloatStateOf(settings.unlockHoldSeconds) }
    var editPin by remember(settings) { mutableStateOf(settings.editPin) }
    var confirmReset by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { onStopSpeech() }
    }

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
                homeTitle = homeTitle.trim().ifBlank { "Handy-Helfer" },
                helperName = helperName.trim(),
                helperPhone = helperPhone.trim(),
                extraLargeText = extraLargeText,
                singleColumnHome = singleColumnHome,
                keepScreenOn = keepScreenOn,
                showReadButton = showReadButton,
                autoReadSteps = autoReadSteps,
                speechRate = speechRate.coerceIn(0.60f, 1.00f),
                doubleTapProtection = doubleTapProtection,
                hapticFeedbackEnabled = hapticFeedbackEnabled,
                unlockHoldSeconds = unlockHoldSeconds.coerceIn(1.0f, 4.0f),
                editPin = editPin.filter { it.isDigit() }.take(4)
            )
        )
    }

    BackHandler {
        onStopSpeech()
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
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    onStopSpeech()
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
                    onStopSpeech()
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!statusMessage.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (statusIsError) Color(0xFFFEF2F2) else Color(0xFFECFDF3)
                    ),
                    border = BorderStroke(1.dp, if (statusIsError) AppColors.MarkerRed else AppColors.CallGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMessage,
                        color = if (statusIsError) AppColors.MarkerRed else AppColors.CallGreen,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // --- Startseite & Hilfe-Anruf ---
            Text("Startseite & Hilfe-Button", fontSize = 17.sp, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = homeTitle,
                onValueChange = { homeTitle = it },
                label = { Text("Titel oben auf der Startseite") },
                placeholder = { Text("Handy-Helfer") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = helperName,
                onValueChange = { helperName = it },
                label = { Text("Name auf dem Anruf-Button (z. B. Enkel)") },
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

            // --- Darstellung & Bedienung ---
            Text("Darstellung & Bedienung", fontSize = 17.sp, fontWeight = FontWeight.Bold)

            SettingSwitchRow(
                title = "1-Spalten-Ansicht (große Zeilen)",
                subtitle = "Zeigt Themen als breite Zeilen untereinander statt 2 Spalten",
                checked = singleColumnHome,
                onCheckedChange = { singleColumnHome = it }
            )

            SettingSwitchRow(
                title = "Extra große Schrift",
                subtitle = "Vergrößert Kachel- und Schritt-Texte zusätzlich",
                checked = extraLargeText,
                onCheckedChange = { extraLargeText = it }
            )

            SettingSwitchRow(
                title = "Bildschirm in Anleitungen wach halten",
                subtitle = "Verhindert automatisches Abdunkeln beim Lesen",
                checked = keepScreenOn,
                onCheckedChange = { keepScreenOn = it }
            )

            SettingSwitchRow(
                title = "Doppeltipp-Schutz",
                subtitle = "Verhindert versehentliches Überspringen von Schritten",
                checked = doubleTapProtection,
                onCheckedChange = { doubleTapProtection = it }
            )

            SettingSwitchRow(
                title = "Vibrations-Feedback",
                subtitle = "Kurzes spürbares Klicken beim Antippen der Hauptbuttons",
                checked = hapticFeedbackEnabled,
                onCheckedChange = { hapticFeedbackEnabled = it }
            )

            HorizontalDivider()

            // --- Sprachausgabe (Vorlesen) ---
            Text("Vorlesen (Sprachausgabe)", fontSize = 17.sp, fontWeight = FontWeight.Bold)

            SettingSwitchRow(
                title = "Vorlese-Button anzeigen",
                subtitle = "Aus = Button „Vorlesen lassen“ komplett ausblenden",
                checked = showReadButton,
                onCheckedChange = { showReadButton = it }
            )

            SettingSwitchRow(
                title = "Schritte automatisch vorlesen",
                subtitle = "Liest jeden Schritt beim Öffnen und Weiterblättern sofort vor",
                checked = autoReadSteps,
                onCheckedChange = { autoReadSteps = it }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.Surface)
                    .border(1.dp, AppColors.Border, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sprechtempo: ${(speechRate * 100).roundToInt()} %",
                        fontWeight = FontWeight.SemiBold
                    )
                    FilledTonalButton(
                        onClick = {
                            if (isSpeaking) onStopSpeech() else onTestSpeech(speechRate)
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSpeaking) "Stopp" else "Testen")
                    }
                }
                Slider(
                    value = speechRate,
                    onValueChange = { speechRate = it },
                    valueRange = 0.60f..1.00f
                )
            }

            HorizontalDivider()

            // --- Schutz fürs "+" ---
            Text("Bearbeitungsmodus schützen", fontSize = 17.sp, fontWeight = FontWeight.Bold)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Haltedauer für das „+“-Symbol",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(1.5f to "1,5 Sek.", 2.5f to "2,5 Sek.", 3.5f to "3,5 Sek.").forEach { (sec, label) ->
                        FilterChip(
                            selected = abs(unlockHoldSeconds - sec) < 0.1f,
                            onClick = { unlockHoldSeconds = sec },
                            label = { Text(label) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = editPin,
                onValueChange = { raw -> editPin = raw.filter { it.isDigit() }.take(4) },
                label = { Text("Optionale 4-stellige PIN (leer = ohne PIN)") },
                placeholder = { Text("z. B. 1234") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()

            // --- Sicherung ---
            Text("Sicherung (ZIP-Backup)", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "Sichert alle Anleitungen, Screenshots und Einstellungen als eine ZIP-Datei – ideal bei Handywechsel. Beim Importieren wirst du gefragt, ob alles ersetzt oder nur ergänzt werden soll.",
                fontSize = 13.sp,
                color = AppColors.TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        persist()
                        exportLauncher.launch("HandyHelfer-Backup.zip")
                    },
                    enabled = !isBusy,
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
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importieren")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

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

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, fontSize = 13.sp, color = AppColors.TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
