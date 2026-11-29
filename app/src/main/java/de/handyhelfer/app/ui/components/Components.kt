package de.handyhelfer.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.handyhelfer.app.model.HighlightMarker
import de.handyhelfer.app.model.MarkerStyle
import de.handyhelfer.app.ui.theme.AppColors
import de.handyhelfer.app.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Unauffälliges "+" oben rechts: reagiert NICHT auf kurzes Antippen,
 * sondern öffnet erst nach 1,5 Sekunden Gedrückthalten den Bearbeitungsmodus.
 */
@Composable
fun HoldToUnlockPlusButton(
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var progress by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }

    LaunchedEffect(isHolding) {
        if (isHolding) {
            val holdDurationMs = 1500L
            val startTime = System.currentTimeMillis()
            while (isHolding) {
                val elapsed = System.currentTimeMillis() - startTime
                progress = (elapsed.toFloat() / holdDurationMs).coerceIn(0f, 1f)
                if (elapsed >= holdDurationMs) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    isHolding = false
                    progress = 0f
                    onUnlocked()
                    break
                }
                delay(16L)
            }
        } else {
            progress = 0f
        }
    }

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        tryAwaitRelease()
                        isHolding = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (progress > 0.04f) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(38.dp),
                strokeWidth = 3.dp,
                color = AppColors.PrimaryBlue,
                trackColor = Color(0xFFE2E8F0)
            )
        }
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "Bearbeitungsmodus (1,5 Sekunden halten)",
            tint = if (isHolding) AppColors.PrimaryBlue else Color(0xFFB8C0CC),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun rememberLoadedBitmap(file: File?): Bitmap? {
    val state by produceState<Bitmap?>(initialValue = null, key1 = file?.absolutePath) {
        value = withContext(Dispatchers.IO) {
            ImageUtils.loadBitmap(file)
        }
    }
    return state
}

/**
 * Zeigt einen Screenshot mit passgenauem Seitenverhältnis und optionalem rotem Kreis/Pfeil.
 * Wenn [onMarkerMove] gesetzt ist, lässt sich der Kreis direkt per Finger tippen oder verschieben.
 */
@Composable
fun AnnotatedScreenshot(
    imageFile: File?,
    marker: HighlightMarker?,
    maxHeight: Dp = 420.dp,
    onMarkerMove: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bitmap = rememberLoadedBitmap(imageFile) ?: return
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val aspectRatio = remember(bitmap) {
        (bitmap.width.toFloat() / bitmap.height.toFloat()).coerceIn(0.35f, 2.5f)
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .heightIn(max = maxHeight)
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFE5E7EB))
                .border(1.5.dp, AppColors.Border, RoundedCornerShape(16.dp))
                .then(
                    if (onMarkerMove != null) {
                        Modifier.pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                down.consume()
                                onMarkerMove(
                                    (down.position.x / size.width).coerceIn(0.05f, 0.95f),
                                    (down.position.y / size.height).coerceIn(0.05f, 0.95f)
                                )
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    if (!change.pressed) break
                                    change.consume()
                                    onMarkerMove(
                                        (change.position.x / size.width).coerceIn(0.05f, 0.95f),
                                        (change.position.y / size.height).coerceIn(0.05f, 0.95f)
                                    )
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Screenshot zur Anleitung",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            if (marker != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = marker.x * size.width
                    val cy = marker.y * size.height
                    val radiusPx = marker.radius * min(size.width, size.height)
                    val outerStroke = 10.dp.toPx()
                    val innerStroke = 5.dp.toPx()

                    // Weißer Kontrastrand, damit Rot auf jedem Hintergrund sofort auffällt
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f),
                        radius = radiusPx,
                        center = Offset(cx, cy),
                        style = Stroke(width = outerStroke)
                    )
                    // Kräftiger roter Markierungskreis
                    drawCircle(
                        color = AppColors.MarkerRed,
                        radius = radiusPx,
                        center = Offset(cx, cy),
                        style = Stroke(width = innerStroke)
                    )

                    if (marker.style == MarkerStyle.CIRCLE_WITH_ARROW) {
                        val arrowLength = min(size.width, size.height) * 0.24f
                        val dirX = if (marker.x > 0.5f) -1f else 1f
                        val dirY = if (marker.y > 0.55f) -0.75f else 0.75f
                        val len = kotlin.math.hypot(dirX.toDouble(), dirY.toDouble()).toFloat()
                        val ux = dirX / len
                        val uy = dirY / len

                        val tip = Offset(
                            cx + ux * (radiusPx + 8.dp.toPx()),
                            cy + uy * (radiusPx + 8.dp.toPx())
                        )
                        val start = Offset(
                            (tip.x + ux * arrowLength).coerceIn(16.dp.toPx(), size.width - 16.dp.toPx()),
                            (tip.y + uy * arrowLength).coerceIn(16.dp.toPx(), size.height - 16.dp.toPx())
                        )

                        // Pfeilschaft (weißer Rand + Rot)
                        drawLine(
                            color = Color.White.copy(alpha = 0.92f),
                            start = start,
                            end = tip,
                            strokeWidth = 11.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = AppColors.MarkerRed,
                            start = start,
                            end = tip,
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Pfeilspitze
                        val angle = atan2((tip.y - start.y).toDouble(), (tip.x - start.x).toDouble())
                        val headLen = 16.dp.toPx()
                        val wing1 = Offset(
                            tip.x - headLen * cos(angle - 0.55).toFloat(),
                            tip.y - headLen * sin(angle - 0.55).toFloat()
                        )
                        val wing2 = Offset(
                            tip.x - headLen * cos(angle + 0.55).toFloat(),
                            tip.y - headLen * sin(angle + 0.55).toFloat()
                        )
                        val arrowHead = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(wing1.x, wing1.y)
                            lineTo(wing2.x, wing2.y)
                            close()
                        }
                        drawPath(arrowHead, color = AppColors.MarkerRed)
                    }
                }
            }
        }
    }
}
