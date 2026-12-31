package com.example.report.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.example.report.ui.theme.AppColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight, non-blocking electrical tools & symbols animation overlay
 * played briefly when navigating between screens/tabs.
 */
@Composable
fun ElectricalTransitionOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier,
) {
    var hasMounted by remember { mutableStateOf(false) }
    var activeRun by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        if (!hasMounted) {
            hasMounted = true
            return@LaunchedEffect
        }
        activeRun = true
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
        )
        activeRun = false
    }

    if (!activeRun) return

    val accentGold = AppColors.AccentGold
    val accentBright = AppColors.AccentBright
    val primary = AppColors.Primary
    val primaryDeep = AppColors.PrimaryDeep
    val teal = AppColors.InfoTeal

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        // Smooth bell curve alpha so the overlay fades in quickly and dissolves cleanly
        val envelope = sin(p * PI).toFloat().coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val travel = (p - 0.5f) * 2f // -1f .. +1f

        // Subtle energized backdrop wash & horizontal scan line
        drawRect(
            color = primaryDeep.copy(alpha = 0.08f * envelope),
            size = size,
        )

        // AC sine wave sweeping across the center horizon
        drawAcSineWave(
            width = w,
            centerY = cy,
            phase = p * 2.5f * PI.toFloat(),
            amplitude = h * 0.032f * envelope,
            color = primary.copy(alpha = 0.38f * envelope),
            highlightColor = accentBright.copy(alpha = 0.55f * envelope),
        )

        // Top-bar energy sweep beam
        val beamX = w * p
        drawLine(
            color = accentGold.copy(alpha = 0.65f * envelope),
            start = Offset((beamX - w * 0.25f).coerceAtLeast(0f), 3.dp.toPx()),
            end = Offset(beamX, 3.dp.toPx()),
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Center badge halo
        val minDim = minOf(w, h)
        val badgeRadius = minDim * 0.105f * (0.88f + 0.18f * envelope)
        drawCircle(
            color = Color.White.copy(alpha = 0.72f * envelope),
            radius = badgeRadius,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = primary.copy(alpha = 0.30f * envelope),
            radius = badgeRadius * 1.18f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx()),
        )

        // Center Rotating Motor Stator / Gear Symbol
        translate(left = cx, top = cy) {
            rotate(degrees = p * 120f, pivot = Offset.Zero) {
                drawGearRing(
                    outerR = badgeRadius * 0.78f,
                    innerR = badgeRadius * 0.58f,
                    teeth = 8,
                    color = primary.copy(alpha = 0.72f * envelope),
                )
            }
            // Center Lightning Bolt inside gear
            drawLightningBolt(
                scale = badgeRadius * 0.022f * (0.9f + 0.2f * envelope),
                fillColor = accentBright.copy(alpha = 0.92f * envelope),
                strokeColor = primaryDeep.copy(alpha = 0.65f * envelope),
            )
        }

        // Floating Wrench (top-left sweeping inward)
        val toolScale = (minDim / 420f).coerceIn(0.8f, 1.45f)
        translate(
            left = w * (0.20f + 0.06f * p),
            top = h * (0.31f - 0.02f * travel),
        ) {
            rotate(degrees = -28f + 22f * p, pivot = Offset.Zero) {
                drawWrenchIcon(
                    sizePx = 30.dp.toPx() * toolScale,
                    color = primaryDeep.copy(alpha = 0.55f * envelope),
                )
            }
        }

        // Floating Insulated Pliers (bottom-right sweeping inward)
        translate(
            left = w * (0.80f - 0.06f * p),
            top = h * (0.69f + 0.02f * travel),
        ) {
            rotate(degrees = 25f - 20f * p, pivot = Offset.Zero) {
                drawPliersIcon(
                    sizePx = 30.dp.toPx() * toolScale,
                    metalColor = primary.copy(alpha = 0.55f * envelope),
                    gripColor = accentGold.copy(alpha = 0.68f * envelope),
                )
            }
        }

        // Earth / Ground Symbol (bottom-left)
        translate(
            left = w * (0.22f + 0.03f * travel),
            top = h * (0.68f - 0.02f * p),
        ) {
            drawGroundSymbol(
                sizePx = 22.dp.toPx() * toolScale,
                color = teal.copy(alpha = 0.62f * envelope),
            )
        }

        // Resistor Zigzag Symbol (top-right)
        translate(
            left = w * (0.78f - 0.03f * travel),
            top = h * (0.32f + 0.02f * p),
        ) {
            drawResistorSymbol(
                widthPx = 34.dp.toPx() * toolScale,
                heightPx = 14.dp.toPx() * toolScale,
                color = primary.copy(alpha = 0.52f * envelope),
            )
        }
    }
}

private fun DrawScope.drawAcSineWave(
    width: Float,
    centerY: Float,
    phase: Float,
    amplitude: Float,
    color: Color,
    highlightColor: Color,
) {
    val path = Path()
    val steps = 48
    for (i in 0..steps) {
        val frac = i.toFloat() / steps
        val x = frac * width
        val y = centerY + sin(frac * 4f * PI.toFloat() + phase) * amplitude
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    val hPath = Path()
    for (i in 0..steps) {
        val frac = i.toFloat() / steps
        val x = frac * width
        val y = centerY + sin(frac * 4f * PI.toFloat() + phase + 0.8f) * (amplitude * 0.55f)
        if (i == 0) hPath.moveTo(x, y) else hPath.lineTo(x, y)
    }
    drawPath(
        path = hPath,
        color = highlightColor,
        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawGearRing(
    outerR: Float,
    innerR: Float,
    teeth: Int,
    color: Color,
) {
    val path = Path()
    val step = (2.0 * PI) / teeth
    for (i in 0 until teeth) {
        val a0 = i * step
        val a1 = a0 + step * 0.22
        val a2 = a0 + step * 0.45
        val a3 = a0 + step * 0.72
        val p0 = Offset((cos(a0) * innerR).toFloat(), (sin(a0) * innerR).toFloat())
        val p1 = Offset((cos(a1) * outerR).toFloat(), (sin(a1) * outerR).toFloat())
        val p2 = Offset((cos(a2) * outerR).toFloat(), (sin(a2) * outerR).toFloat())
        val p3 = Offset((cos(a3) * innerR).toFloat(), (sin(a3) * innerR).toFloat())
        if (i == 0) path.moveTo(p0.x, p0.y) else path.lineTo(p0.x, p0.y)
        path.lineTo(p1.x, p1.y)
        path.lineTo(p2.x, p2.y)
        path.lineTo(p3.x, p3.y)
    }
    path.close()
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawLightningBolt(
    scale: Float,
    fillColor: Color,
    strokeColor: Color,
) {
    val s = scale * 1.4f
    val path = Path().apply {
        moveTo(3f * s, -16f * s)
        lineTo(-9f * s, 2f * s)
        lineTo(-1f * s, 2f * s)
        lineTo(-4f * s, 16f * s)
        lineTo(10f * s, -2f * s)
        lineTo(2f * s, -2f * s)
        close()
    }
    drawPath(path = path, color = fillColor)
    drawPath(path = path, color = strokeColor, style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawWrenchIcon(sizePx: Float, color: Color) {
    val strokeW = sizePx * 0.17f
    val half = sizePx * 0.5f
    // Shaft
    drawLine(
        color = color,
        start = Offset(-half * 0.65f, half * 0.65f),
        end = Offset(half * 0.35f, -half * 0.35f),
        strokeWidth = strokeW,
        cap = StrokeCap.Round,
    )
    // Open-end head
    val headCenter = Offset(half * 0.45f, -half * 0.45f)
    val headR = sizePx * 0.24f
    drawArc(
        color = color,
        startAngle = 20f,
        sweepAngle = 250f,
        useCenter = false,
        topLeft = Offset(headCenter.x - headR, headCenter.y - headR),
        size = Size(headR * 2f, headR * 2f),
        style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round),
    )
    // Tail ring
    drawCircle(
        color = color,
        radius = sizePx * 0.14f,
        center = Offset(-half * 0.68f, half * 0.68f),
        style = Stroke(width = strokeW * 0.7f),
    )
}

private fun DrawScope.drawPliersIcon(sizePx: Float, metalColor: Color, gripColor: Color) {
    val sw = sizePx * 0.13f
    // Metal jaws
    drawLine(metalColor, Offset(-sizePx * 0.14f, -sizePx * 0.45f), Offset(0f, -sizePx * 0.05f), sw, StrokeCap.Round)
    drawLine(metalColor, Offset(sizePx * 0.14f, -sizePx * 0.45f), Offset(0f, -sizePx * 0.05f), sw, StrokeCap.Round)
    drawCircle(metalColor, radius = sizePx * 0.09f, center = Offset(0f, -sizePx * 0.02f))
    // Insulated handles
    drawLine(gripColor, Offset(-sizePx * 0.04f, sizePx * 0.06f), Offset(-sizePx * 0.28f, sizePx * 0.48f), sw * 1.15f, StrokeCap.Round)
    drawLine(gripColor, Offset(sizePx * 0.04f, sizePx * 0.06f), Offset(sizePx * 0.28f, sizePx * 0.48f), sw * 1.15f, StrokeCap.Round)
}

private fun DrawScope.drawGroundSymbol(sizePx: Float, color: Color) {
    val sw = 2.4.dp.toPx()
    val half = sizePx * 0.5f
    drawLine(color, Offset(0f, -half), Offset(0f, 0f), sw, StrokeCap.Round)
    drawLine(color, Offset(-half, 0f), Offset(half, 0f), sw, StrokeCap.Round)
    drawLine(color, Offset(-half * 0.65f, half * 0.42f), Offset(half * 0.65f, half * 0.42f), sw, StrokeCap.Round)
    drawLine(color, Offset(-half * 0.3f, half * 0.84f), Offset(half * 0.3f, half * 0.84f), sw, StrokeCap.Round)
}

private fun DrawScope.drawResistorSymbol(widthPx: Float, heightPx: Float, color: Color) {
    val sw = 2.2.dp.toPx()
    val path = Path().apply {
        val left = -widthPx / 2f
        val seg = widthPx / 8f
        val hy = heightPx / 2f
        moveTo(left, 0f)
        lineTo(left + seg, 0f)
        lineTo(left + seg * 1.6f, -hy)
        lineTo(left + seg * 2.8f, hy)
        lineTo(left + seg * 4.0f, -hy)
        lineTo(left + seg * 5.2f, hy)
        lineTo(left + seg * 6.4f, -hy)
        lineTo(left + seg * 7.0f, 0f)
        lineTo(left + widthPx, 0f)
    }
    drawPath(path = path, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawRoundRect(
        color = color.copy(alpha = 0.25f),
        topLeft = Offset(-widthPx * 0.38f, -heightPx * 0.68f),
        size = Size(widthPx * 0.76f, heightPx * 1.36f),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(width = 1.dp.toPx()),
    )
}
