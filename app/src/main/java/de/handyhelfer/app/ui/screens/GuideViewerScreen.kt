package de.handyhelfer.app.ui.screens

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.handyhelfer.app.model.AppSettings
import de.handyhelfer.app.model.Guide
import de.handyhelfer.app.ui.components.AnnotatedScreenshot
import de.handyhelfer.app.ui.components.TapGuard
import de.handyhelfer.app.ui.components.findActivity
import de.handyhelfer.app.ui.components.performButtonHaptic
import de.handyhelfer.app.ui.theme.AppColors
import de.handyhelfer.app.ui.theme.iconForKey
import de.handyhelfer.app.ui.theme.paletteForKey
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun GuideViewerScreen(
    guide: Guide,
    settings: AppSettings,
    isSpeaking: Boolean,
    resolveImage: (String?) -> File?,
    onSpeak: (String, Boolean) -> Unit,
    onStopSpeaking: () -> Unit,
    onCallHelper: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val navTapGuard = remember { TapGuard(450L) }

    var stepIndex by remember(guide.id) { mutableIntStateOf(0) }
    val totalSteps = guide.steps.size.coerceAtLeast(1)
    val currentStep = guide.steps.getOrNull(stepIndex)
    val isFirstStep = stepIndex == 0
    val isLastStep = stepIndex >= totalSteps - 1
    val textScale = if (settings.extraLargeText) 1.16f else 1.0f
    val palette = paletteForKey(guide.colorKey)

    // Bildschirm während einer Anleitung wach halten (optional in den Einstellungen)
    DisposableEffect(settings.keepScreenOn) {
        val window = context.findActivity()?.window
        if (settings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Bei Schrittwechsel laufende Sprachausgabe stoppen und optional automatisch vorlesen
    LaunchedEffect(guide.id, stepIndex, settings.autoReadSteps) {
        onStopSpeaking()
        if (settings.autoReadSteps && currentStep != null && currentStep.text.isNotBlank()) {
            delay(260L)
            onSpeak(currentStep.text, true)
        }
    }
    DisposableEffect(Unit) {
        onDispose { onStopSpeaking() }
    }

    BackHandler {
        if (!isFirstStep) {
            stepIndex--
        } else {
            onClose()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(top = 12.dp, bottom = 22.dp)
    ) {
        // Obere Leiste: Startseite + Schritt-Fortschritt
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = {
                    if (!navTapGuard.allow(settings.doubleTapProtection)) return@OutlinedButton
                    performButtonHaptic(view, settings.hapticFeedbackEnabled)
                    onClose()
                },
                modifier = Modifier.height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, AppColors.Border)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    tint = AppColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Startseite",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary
                )
            }

            Text(
                text = "Schritt ${stepIndex + 1} von $totalSteps",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = palette.accent
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { (stepIndex + 1).toFloat() / totalSteps.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = palette.accent,
            trackColor = Color(0xFFE5E7EB)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = guide.title,
            fontSize = (22 * textScale).sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Mittlerer Inhaltsbereich: Bild + 1 großer klarer Text + optionaler Vorlese-Knopf
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (currentStep == null) {
                Text(
                    text = "Für diese Anleitung wurden noch keine Schritte eingetragen.",
                    fontSize = 20.sp,
                    color = AppColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            } else {
                val imgFile = resolveImage(currentStep.imageFileName)
                if (imgFile != null) {
                    AnnotatedScreenshot(
                        imageFile = imgFile,
                        marker = currentStep.marker,
                        cropTop = currentStep.cropTop,
                        cropBottom = currentStep.cropBottom,
                        maxHeight = 360.dp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(palette.tintBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconForKey(guide.iconKey),
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
                    border = BorderStroke(1.5.dp, AppColors.Border)
                ) {
                    Text(
                        text = currentStep.text,
                        fontSize = ((if (imgFile != null) 22 else 25) * textScale).sp,
                        lineHeight = ((if (imgFile != null) 31 else 35) * textScale).sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextPrimary,
                        textAlign = if (imgFile == null) TextAlign.Center else TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    )
                }

                if (settings.showReadButton) {
                    Spacer(modifier = Modifier.height(14.dp))
                    FilledTonalButton(
                        onClick = {
                            performButtonHaptic(view, settings.hapticFeedbackEnabled)
                            if (isSpeaking) onStopSpeaking() else onSpeak(currentStep.text, false)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isSpeaking) "Vorlesen stoppen" else "Vorlesen lassen",
                            fontSize = (19 * textScale).sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Auf dem letzten Schritt: optionaler Hilfe-Anruf-Button
                if (isLastStep && settings.helperPhone.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val name = settings.helperName.ifBlank { "Hilfe" }
                    OutlinedButton(
                        onClick = {
                            if (!navTapGuard.allow(settings.doubleTapProtection)) return@OutlinedButton
                            performButtonHaptic(view, settings.hapticFeedbackEnabled)
                            onCallHelper()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, AppColors.CallGreen)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = AppColors.CallGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Klappt nicht? $name anrufen",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.CallGreen
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Feste große Daumen-Navigation unten (mit Doppeltipp-Schutz, Haptik & Gesten-Abstand)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (isFirstStep) return@OutlinedButton
                    if (!navTapGuard.allow(settings.doubleTapProtection)) return@OutlinedButton
                    performButtonHaptic(view, settings.hapticFeedbackEnabled)
                    stepIndex--
                },
                enabled = !isFirstStep,
                modifier = Modifier
                    .weight(0.45f)
                    .height(68.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    2.dp,
                    if (isFirstStep) Color(0xFFE5E7EB) else AppColors.TextPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Zurück",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    if (!navTapGuard.allow(settings.doubleTapProtection)) return@Button
                    performButtonHaptic(view, settings.hapticFeedbackEnabled)
                    if (isLastStep) onClose() else stepIndex++
                },
                modifier = Modifier
                    .weight(0.55f)
                    .height(68.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLastStep) AppColors.CallGreen else AppColors.PrimaryBlue,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (isLastStep) "Fertig" else "Weiter",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (isLastStep) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
