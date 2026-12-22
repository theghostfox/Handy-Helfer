package de.handyhelfer.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import de.handyhelfer.app.model.AppSettings
import de.handyhelfer.app.model.Guide
import de.handyhelfer.app.ui.components.HoldToUnlockPlusButton
import de.handyhelfer.app.ui.components.TapGuard
import de.handyhelfer.app.ui.components.performButtonHaptic
import de.handyhelfer.app.ui.theme.AppColors
import de.handyhelfer.app.ui.theme.iconForKey
import de.handyhelfer.app.ui.theme.paletteForKey

@Composable
fun HomeScreen(
    guides: List<Guide>,
    settings: AppSettings,
    onSelectGuide: (Guide) -> Unit,
    onCallHelper: () -> Unit,
    onEnterEditMode: () -> Unit
) {
    val view = LocalView.current
    val tapGuard = remember { TapGuard(450L) }
    val textScale = if (settings.extraLargeText) 1.15f else 1.0f
    val headerTitle = settings.homeTitle.ifBlank { "Handy-Helfer" }

    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    fun handleSelectGuide(guide: Guide) {
        if (!tapGuard.allow(settings.doubleTapProtection)) return
        performButtonHaptic(view, settings.hapticFeedbackEnabled)
        onSelectGuide(guide)
    }

    fun handleCallHelper() {
        if (!tapGuard.allow(settings.doubleTapProtection)) return
        performButtonHaptic(view, settings.hapticFeedbackEnabled)
        onCallHelper()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(top = 14.dp, bottom = 20.dp)
    ) {
        // Kopfzeile mit eigenem Titel und unauffälligem "+" (gedrückt halten)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headerTitle,
                    fontSize = (28 * textScale).sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tippe auf ein Thema:",
                    fontSize = (18 * textScale).sp,
                    color = AppColors.TextSecondary
                )
            }
            HoldToUnlockPlusButton(
                holdDurationMs = (settings.unlockHoldSeconds * 1000L).toLong(),
                onUnlocked = {
                    if (settings.editPin.isBlank()) {
                        onEnterEditMode()
                    } else {
                        pinInput = ""
                        pinError = false
                        showPinDialog = true
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (guides.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Noch keine Anleitungen vorhanden.\nHalte oben rechts das „+“ kurz gedrückt, um eine anzulegen.",
                    fontSize = 18.sp,
                    color = AppColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else if (settings.singleColumnHome || LocalDensity.current.fontScale >= 1.3f) {
            // Bei großer Systemschrift passen lange Titel nur in die breiten Zeilen
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(guides, key = { it.id }) { guide ->
                    GuideRowTile(
                        guide = guide,
                        textScale = textScale,
                        onClick = { handleSelectGuide(guide) }
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(guides, key = { it.id }) { guide ->
                    GuideGridTile(
                        guide = guide,
                        textScale = textScale,
                        onClick = { handleSelectGuide(guide) }
                    )
                }
            }
        }

        // Notausgang: Großer Anruf-Button (erscheint automatisch, sobald eine Nummer hinterlegt ist)
        if (settings.helperPhone.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            val label = if (settings.helperName.isNotBlank()) {
                "${settings.helperName} anrufen"
            } else {
                "Hilfe anrufen"
            }
            Button(
                onClick = ::handleCallHelper,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.CallGreen,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Phone,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    fontSize = (21 * textScale).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Bearbeitungsmodus – PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }.take(4)
                            pinInput = clean
                            pinError = false
                            if (clean == settings.editPin) {
                                showPinDialog = false
                                onEnterEditMode()
                            }
                        },
                        label = { Text("PIN eingeben") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = pinError,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError) {
                        Text(
                            text = "PIN stimmt nicht.",
                            color = AppColors.MarkerRed,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pinInput == settings.editPin) {
                        showPinDialog = false
                        onEnterEditMode()
                    } else {
                        pinError = true
                    }
                }) {
                    Text("Öffnen", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

/**
 * Kachel-Titel. Passt ein langes Wort wie „Sprachnachricht“ nicht in die Breite, wird nur dieser Titel
 * etwas kleiner, statt mitten im Wort umzubrechen.
 */
@Composable
private fun TileTitle(
    title: String,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    textAlign: TextAlign,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier) {
        // Schrittweise messen statt rechnen: Android vergrößert große Schrift nicht gleichmäßig
        val words = title.split(' ')
        val shrink = (100 downTo 60 step 5).map { it / 100f }.firstOrNull { factor ->
            val style = TextStyle(fontSize = fontSize * factor, fontWeight = FontWeight.Bold, letterSpacing = 0.sp)
            words.all { measurer.measure(it, style, softWrap = false, maxLines = 1).size.width <= constraints.maxWidth }
        } ?: 0.6f
        Text(
            text = title,
            fontSize = fontSize * shrink,
            lineHeight = lineHeight,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.sp,
            color = AppColors.TextPrimary,
            textAlign = textAlign,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun GuideGridTile(
    guide: Guide,
    textScale: Float,
    onClick: () -> Unit
) {
    val palette = paletteForKey(guide.colorKey)
    val icon = iconForKey(guide.iconKey)

    // Symbol, Abstände und zwei Textzeilen: wächst mit der Schriftgröße, bleibt aber in jeder Reihe gleich hoch
    val twoLines = with(LocalDensity.current) { (23 * textScale).sp.toDp() * 2 }
    val tileHeight = max(152.dp, 102.dp + twoLines)

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(tileHeight),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
        border = BorderStroke(2.dp, palette.accent.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(palette.tintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            TileTitle(
                title = guide.title,
                fontSize = (19 * textScale).sp,
                lineHeight = (23 * textScale).sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GuideRowTile(
    guide: Guide,
    textScale: Float,
    onClick: () -> Unit
) {
    val palette = paletteForKey(guide.colorKey)
    val icon = iconForKey(guide.iconKey)

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 92.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
        border = BorderStroke(2.dp, palette.accent.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 92.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(palette.tintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            TileTitle(
                title = guide.title,
                fontSize = (21 * textScale).sp,
                lineHeight = (26 * textScale).sp,
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}
