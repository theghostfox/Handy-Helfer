package de.handyhelfer.app.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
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
import androidx.compose.runtime.rememberUpdatedState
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
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

fun performButtonHaptic(view: View, enabled: Boolean) {
    if (enabled) {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }
}

class TapGuard(private val cooldownMs: Long = 450L) {
    private var lastTapMs: Long = 0L

    fun allow(enabled: Boolean): Boolean {
        if (!enabled) return true
        val now = SystemClock.elapsedRealtime()
        if (now - lastTapMs < cooldownMs) return false
        lastTapMs = now
        return true
    }
}

/**
 * Unauffälliges "+" oben rechts: reagiert NICHT auf kurzes Antippen,
 * sondern öffnet erst nach konfigurierbarer Haltedauer den Bearbeitungsmodus.
 */
@Composable
fun HoldToUnlockPlusButton(
    holdDurationMs: Long = 1500L,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val latestOnUnlocked by rememberUpdatedState(onUnlocked)
    val safeDuration = holdDurationMs.coerceIn(800L, 5000L)
    var progress by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }

    LaunchedEffect(isHolding, safeDuration) {
        if (isHolding) {
            val startTime = System.currentTimeMillis()
            while (isHolding) {
                val elapsed = System.currentTimeMillis() - startTime
                progress = (elapsed.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                if (elapsed >= safeDuration) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    isHolding = false
                    progress = 0f
                    latestOnUnlocked()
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
            contentDescription = "Bearbeitungsmodus (gedrückt halten)",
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

@Composable
fun rememberThumbnailBitmap(file: File?): Bitmap? {
    val state by produceState<Bitmap?>(initialValue = null, key1 = file?.absolutePath) {
        value = withContext(Dispatchers.IO) {
            ImageUtils.loadThumbnail(file)
        }
    }
    return state
}

private enum class SwipeDragMode {
    DRAG_START,
    DRAG_END,
    DRAW_NEW
}

/**
 * Zeigt einen Screenshot (optional vertikal zugeschnitten/gezoomt) mit Markierung:
 * - CIRCLE (roter Kreis)
 * - CIRCLE_WITH_ARROW (roter Kreis + Zeigepfeil)
 * - SWIPE_ARROW (roter Wisch-Pfeil von Startpunkt zu Zielpunkt)
 *
 * Wenn [onMarkerChange] gesetzt ist, lässt sich die Markierung direkt per Finger setzen/ziehen.
 */
@Composable
fun AnnotatedScreenshot(
    imageFile: File?,
    marker: HighlightMarker?,
    cropTop: Float = 0f,
    cropBottom: Float = 1f,
    maxHeight: Dp = 420.dp,
    onMarkerChange: ((HighlightMarker) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val fullBitmap = rememberLoadedBitmap(imageFile) ?: return
    val safeTop = cropTop.coerceIn(0f, 0.70f)
    val safeBottom = cropBottom.coerceIn((safeTop + 0.30f).coerceAtMost(1f), 1f)
    val span = (safeBottom - safeTop).coerceAtLeast(0.30f)

    val croppedBitmap = remember(fullBitmap, safeTop, safeBottom) {
        if (safeTop <= 0.005f && safeBottom >= 0.995f) {
            fullBitmap
        } else {
            val yStart = (safeTop * fullBitmap.height).toInt().coerceIn(0, (fullBitmap.height - 2).coerceAtLeast(0))
            val cropH = ((safeBottom - safeTop) * fullBitmap.height).toInt().coerceIn(1, fullBitmap.height - yStart)
            Bitmap.createBitmap(fullBitmap, 0, yStart, fullBitmap.width, cropH)
        }
    }

    val imageBitmap = remember(croppedBitmap) { croppedBitmap.asImageBitmap() }
    val aspectRatio = remember(croppedBitmap) {
        (croppedBitmap.width.toFloat() / croppedBitmap.height.toFloat()).coerceIn(0.35f, 2.5f)
    }

    val latestMarker by rememberUpdatedState(marker)
    val latestOnMarkerChange by rememberUpdatedState(onMarkerChange)
    val latestSafeTop by rememberUpdatedState(safeTop)
    val latestSpan by rememberUpdatedState(span)
    val isEditing = onMarkerChange != null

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
                    if (isEditing) {
                        Modifier.pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                down.consume()

                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val top = latestSafeTop
                                val curSpan = latestSpan

                                fun toFull(pos: Offset): Pair<Float, Float> {
                                    val vx = (pos.x / w).coerceIn(0.03f, 0.97f)
                                    val vy = (pos.y / h).coerceIn(0.03f, 0.97f)
                                    val fy = (top + vy * curSpan).coerceIn(0.01f, 0.99f)
                                    return vx to fy
                                }

                                fun toView(fx: Float, fy: Float): Offset {
                                    val vy = ((fy - top) / curSpan).coerceIn(0f, 1f)
                                    return Offset(fx * w, vy * h)
                                }

                                val initial = latestMarker
                                val (downFx, downFy) = toFull(down.position)

                                if (initial != null && initial.style == MarkerStyle.SWIPE_ARROW) {
                                    val startPx = toView(initial.x, initial.y)
                                    val endPx = toView(initial.endX, initial.endY)
                                    val grabPx = 34.dp.toPx()
                                    val distStart = hypot(
                                        (down.position.x - startPx.x).toDouble(),
                                        (down.position.y - startPx.y).toDouble()
                                    ).toFloat()
                                    val distEnd = hypot(
                                        (down.position.x - endPx.x).toDouble(),
                                        (down.position.y - endPx.y).toDouble()
                                    ).toFloat()

                                    val mode = when {
                                        distStart <= grabPx && distStart <= distEnd -> SwipeDragMode.DRAG_START
                                        distEnd <= grabPx -> SwipeDragMode.DRAG_END
                                        else -> SwipeDragMode.DRAW_NEW
                                    }

                                    var draggedEnough = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull() ?: break
                                        if (!change.pressed) break
                                        change.consume()
                                        val (curFx, curFy) = toFull(change.position)
                                        val m = latestMarker ?: initial
                                        when (mode) {
                                            SwipeDragMode.DRAG_START -> {
                                                latestOnMarkerChange?.invoke(m.copy(x = curFx, y = curFy))
                                            }
                                            SwipeDragMode.DRAG_END -> {
                                                latestOnMarkerChange?.invoke(m.copy(endX = curFx, endY = curFy))
                                            }
                                            SwipeDragMode.DRAW_NEW -> {
                                                val movedDist = hypot(
                                                    (change.position.x - down.position.x).toDouble(),
                                                    (change.position.y - down.position.y).toDouble()
                                                ).toFloat()
                                                if (movedDist > 12.dp.toPx() || draggedEnough) {
                                                    draggedEnough = true
                                                    latestOnMarkerChange?.invoke(
                                                        m.copy(
                                                            x = downFx,
                                                            y = downFy,
                                                            endX = curFx,
                                                            endY = curFy
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    val base = initial ?: HighlightMarker(
                                        x = downFx,
                                        y = downFy,
                                        radius = 0.09f,
                                        style = MarkerStyle.CIRCLE
                                    )
                                    latestOnMarkerChange?.invoke(base.copy(x = downFx, y = downFy))

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull() ?: break
                                        if (!change.pressed) break
                                        change.consume()
                                        val (curFx, curFy) = toFull(change.position)
                                        val m = latestMarker ?: base
                                        latestOnMarkerChange?.invoke(m.copy(x = curFx, y = curFy))
                                    }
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
                    fun mapPoint(fx: Float, fy: Float): Offset {
                        val vy = ((fy - safeTop) / span).coerceIn(0f, 1f)
                        return Offset(fx * size.width, vy * size.height)
                    }

                    if (marker.style == MarkerStyle.SWIPE_ARROW) {
                        val start = mapPoint(marker.x, marker.y)
                        val end = mapPoint(marker.endX, marker.endY)
                        val dx = end.x - start.x
                        val dy = end.y - start.y
                        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()

                        // Sanfter Start-Hof + weißer Kontrastrand + roter Startpunkt
                        drawCircle(
                            color = AppColors.MarkerRed.copy(alpha = 0.22f),
                            radius = 20.dp.toPx(),
                            center = start
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.94f),
                            radius = 12.dp.toPx(),
                            center = start
                        )
                        drawCircle(
                            color = AppColors.MarkerRed,
                            radius = 8.dp.toPx(),
                            center = start
                        )

                        if (dist > 6.dp.toPx()) {
                            val angle = atan2(dy.toDouble(), dx.toDouble())
                            val headLen = 22.dp.toPx()
                            val shaftEnd = Offset(
                                end.x - (headLen * 0.55f) * cos(angle).toFloat(),
                                end.y - (headLen * 0.55f) * sin(angle).toFloat()
                            )

                            // Schaft mit weißem Kontrastrand
                            drawLine(
                                color = Color.White.copy(alpha = 0.94f),
                                start = start,
                                end = shaftEnd,
                                strokeWidth = 13.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = AppColors.MarkerRed,
                                start = start,
                                end = shaftEnd,
                                strokeWidth = 7.dp.toPx(),
                                cap = StrokeCap.Round
                            )

                            // Große klare Pfeilspitze
                            val wing1 = Offset(
                                end.x - headLen * cos(angle - 0.55).toFloat(),
                                end.y - headLen * sin(angle - 0.55).toFloat()
                            )
                            val wing2 = Offset(
                                end.x - headLen * cos(angle + 0.55).toFloat(),
                                end.y - headLen * sin(angle + 0.55).toFloat()
                            )
                            val headPath = Path().apply {
                                moveTo(end.x, end.y)
                                lineTo(wing1.x, wing1.y)
                                lineTo(wing2.x, wing2.y)
                                close()
                            }
                            drawPath(
                                path = headPath,
                                color = Color.White.copy(alpha = 0.94f),
                                style = Stroke(width = 5.dp.toPx())
                            )
                            drawPath(path = headPath, color = AppColors.MarkerRed)
                        }
                    } else {
                        val center = mapPoint(marker.x, marker.y)
                        val radiusPx = marker.radius * min(size.width, size.height)
                        val outerStroke = 10.dp.toPx()
                        val innerStroke = 5.dp.toPx()

                        drawCircle(
                            color = Color.White.copy(alpha = 0.92f),
                            radius = radiusPx,
                            center = center,
                            style = Stroke(width = outerStroke)
                        )
                        drawCircle(
                            color = AppColors.MarkerRed,
                            radius = radiusPx,
                            center = center,
                            style = Stroke(width = innerStroke)
                        )

                        if (marker.style == MarkerStyle.CIRCLE_WITH_ARROW) {
                            val arrowLength = min(size.width, size.height) * 0.24f
                            val normY = ((marker.y - safeTop) / span).coerceIn(0f, 1f)
                            val dirX = if (marker.x > 0.5f) -1f else 1f
                            val dirY = if (normY > 0.55f) -0.75f else 0.75f
                            val len = hypot(dirX.toDouble(), dirY.toDouble()).toFloat()
                            val ux = dirX / len
                            val uy = dirY / len

                            val tip = Offset(
                                center.x + ux * (radiusPx + 8.dp.toPx()),
                                center.y + uy * (radiusPx + 8.dp.toPx())
                            )
                            val start = Offset(
                                (tip.x + ux * arrowLength).coerceIn(16.dp.toPx(), size.width - 16.dp.toPx()),
                                (tip.y + uy * arrowLength).coerceIn(16.dp.toPx(), size.height - 16.dp.toPx())
                            )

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
}
