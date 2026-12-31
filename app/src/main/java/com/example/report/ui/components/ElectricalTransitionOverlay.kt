package com.example.report.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
 * Fast, non-blocking electrical tools & symbols overlay played when switching tabs.
 * Draws animated circuit traces, 3-phase sine wave, lightning bolt, wrench, rotor gear,
 * earth/ground symbol, multimeter dial, and capacitor nodes matched to the target module.
 */
@Composable
fun ElectricalTransitionOverlay(
    triggerKey: Int,
    targetTab: Int,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(1f) }

    LaunchedEffect(triggerKey) {
        if (triggerKey <= 0) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing),
        )
    }

    val p = progress.value
    if (triggerKey <= 0 || p >= 0.999f) return

    val accent = remember(targetTab) { tabAccentColor(targetTab) }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f

            // Bell-curve alpha: peaks smoothly at p = 0.36 then fades cleanly
            val envelope = sin(p * PI).toFloat().coerceIn(0f, 1f)
            val sweepX = w * p

            // 1. Subtle deep-navy pulse backdrop
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AppColors.PrimaryDeep.copy(alpha = 0.34f * envelope),
                        AppColors.PrimaryDeep.copy(alpha = 0.14f * envelope),
                    ),
                    center = Offset(cx, cy),
                    radius = size.maxDimension * 0.72f,
                ),
            )

            // 2. Diagonal electrical energy sweep band
            val bandW = w * 0.28f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        accent.copy(alpha = 0.18f * envelope),
                        Color.White.copy(alpha = 0.12f * envelope),
                        Color.Transparent,
                    ),
                    start = Offset(sweepX - bandW, 0f),
                    end = Offset(sweepX + bandW, h * 0.35f),
                ),
            )

            // 3. Three-phase sine wave rushing across the center band
            drawThreePhaseWave(
                width = w,
                centerY = cy,
                phaseShift = p * 5.2f,
                amplitude = 26.dp.toPx() * (0.4f + 0.6f * envelope),
                accent = accent,
                alpha = 0.42f * envelope,
            )

            // 4. Circuit bus lines & pulsing nodes at top and bottom
            drawCircuitTraces(
                width = w,
                height = h,
                progress = p,
                accent = accent,
                alpha = 0.38f * envelope,
            )

            // 5. Rotating outer precision ring around the center symbol
            val ringRadius = (46f + 22f * p).dp.toPx()
            drawCircle(
                color = accent.copy(alpha = 0.55f * envelope),
                radius = ringRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawArc(
                color = Color.White.copy(alpha = 0.65f * envelope),
                startAngle = p * 280f - 90f,
                sweepAngle = 78f,
                useCenter = false,
                topLeft = Offset(cx - ringRadius - 7.dp.toPx(), cy - ringRadius - 7.dp.toPx()),
                size = Size((ringRadius + 7.dp.toPx()) * 2f, (ringRadius + 7.dp.toPx()) * 2f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )

            // 6. Floating electrical tools & symbols around the canvas
            val drift = (p - 0.5f) * 32.dp.toPx()
            val symbolColor = accent.copy(alpha = 0.7f * envelope)
            val whiteSym = Color.White.copy(alpha = 0.58f * envelope)

            // Top-left: Motor rotor gear
            drawMotorGear(
                center = Offset(w * 0.18f + drift * 0.5f, h * 0.28f - drift * 0.3f),
                outerRadius = 22.dp.toPx(),
                rotationDeg = p * 110f,
                color = symbolColor,
            )

            // Top-right: Lightning bolt
            drawLightningBolt(
                center = Offset(w * 0.82f - drift * 0.4f, h * 0.25f + drift * 0.25f),
                scale = 0.9f,
                color = whiteSym,
            )

            // Bottom-left: Industrial wrench
            drawWrenchIcon(
                center = Offset(w * 0.2f - drift * 0.3f, h * 0.72f - drift * 0.35f),
                sizePx = 30.dp.toPx(),
                rotationDeg = -28f + p * 52f,
                color = whiteSym,
            )

            // Bottom-right: Ground / Earth symbol
            drawGroundSymbol(
                center = Offset(w * 0.8f + drift * 0.4f, h * 0.74f + drift * 0.2f),
                widthPx = 30.dp.toPx(),
                color = symbolColor,
            )

            // Far-left mid: Capacitor symbol
            drawCapacitorSymbol(
                center = Offset(w * 0.12f, cy + drift * 0.45f),
                sizePx = 24.dp.toPx(),
                color = whiteSym,
            )

            // Far-right mid: Resistor zigzag
            drawResistorSymbol(
                center = Offset(w * 0.88f, cy - drift * 0.45f),
                widthPx = 32.dp.toPx(),
                color = symbolColor,
            )

            // 7. Hero center symbol matched to destination tab
            val heroScale = 0.78f + 0.38f * envelope
            translate(left = cx, top = cy) {
                when (targetTab) {
                    1 -> drawThreePhaseWave(
                        width = 64.dp.toPx() * heroScale,
                        centerY = 0f,
                        phaseShift = p * 6f,
                        amplitude = 14.dp.toPx() * heroScale,
                        accent = Color.White,
                        alpha = 0.9f * envelope,
                        centered = true,
                    )
                    2 -> drawLightningBolt(
                        center = Offset.Zero,
                        scale = 1.45f * heroScale,
                        color = accent.copy(alpha = 0.95f * envelope),
                    )
                    3 -> drawWrenchIcon(
                        center = Offset.Zero,
                        sizePx = 42.dp.toPx() * heroScale,
                        rotationDeg = -35f + p * 70f,
                        color = Color.White.copy(alpha = 0.92f * envelope),
                    )
                    4, 8 -> drawMotorGear(
                        center = Offset.Zero,
                        outerRadius = 28.dp.toPx() * heroScale,
                        rotationDeg = p * 140f,
                        color = Color.White.copy(alpha = 0.92f * envelope),
                    )
                    else -> drawMultimeterDial(
                        center = Offset.Zero,
                        radiusPx = 26.dp.toPx() * heroScale,
                        needleAngle = -140f + p * 180f,
                        color = Color.White.copy(alpha = 0.9f * envelope),
                        accent = accent.copy(alpha = 0.95f * envelope),
                    )
                }
            }
        }
    }
}

private fun tabAccentColor(tab: Int): Color = when (tab) {
    0 -> AppColors.AccentBright
    1 -> Color(0xFF38BDF8)
    2 -> Color(0xFFFBBF24)
    3 -> Color(0xFF34D399)
    4 -> Color(0xFF60A5FA)
    5 -> Color(0xFFA78BFA)
    6 -> Color(0xFF2DD4BF)
    8 -> Color(0xFFFB7185)
    else -> AppColors.AccentGold
}

private fun DrawScope.drawThreePhaseWave(
    width: Float,
    centerY: Float,
    phaseShift: Float,
    amplitude: Float,
    accent: Color,
    alpha: Float,
    centered: Boolean = false,
) {
    val startX = if (centered) -width / 2f else 0f
    val endX = if (centered) width / 2f else width
    val steps = 42
    val phaseOffsets = listOf(0f, (2f * PI / 3f).toFloat(), (4f * PI / 3f).toFloat())
    val colors = listOf(
        accent.copy(alpha = alpha),
        Color.White.copy(alpha = alpha * 0.72f),
        AppColors.AccentGold.copy(alpha = alpha * 0.65f),
    )

    phaseOffsets.forEachIndexed { idx, offset ->
        val path = Path()
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = startX + (endX - startX) * t
            val y = centerY + sin(t * 2f * PI.toFloat() * (if (centered) 1.5f else 2.2f) + phaseShift + offset) * amplitude
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = colors[idx],
            style = Stroke(width = (if (centered) 2.6f else 1.8f).dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawCircuitTraces(
    width: Float,
    height: Float,
    progress: Float,
    accent: Color,
    alpha: Float,
) {
    val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val yTop = height * 0.16f
    val yBot = height * 0.84f
    val reach = width * (0.25f + 0.55f * progress)

    val topPath = Path().apply {
        moveTo(0f, yTop)
        lineTo(reach * 0.55f, yTop)
        lineTo(reach * 0.65f, yTop + 18.dp.toPx())
        lineTo(reach, yTop + 18.dp.toPx())
    }
    drawPath(topPath, accent.copy(alpha = alpha), style = stroke)
    drawCircle(Color.White.copy(alpha = alpha * 1.4f), 3.5.dp.toPx(), Offset(reach, yTop + 18.dp.toPx()))

    val botStart = width - reach
    val botPath = Path().apply {
        moveTo(width, yBot)
        lineTo(width - reach * 0.55f, yBot)
        lineTo(width - reach * 0.65f, yBot - 18.dp.toPx())
        lineTo(botStart, yBot - 18.dp.toPx())
    }
    drawPath(botPath, Color.White.copy(alpha = alpha * 0.85f), style = stroke)
    drawCircle(accent.copy(alpha = alpha * 1.4f), 3.5.dp.toPx(), Offset(botStart, yBot - 18.dp.toPx()))
}

private fun DrawScope.drawLightningBolt(center: Offset, scale: Float, color: Color) {
    val s = 14.dp.toPx() * scale
    val path = Path().apply {
        moveTo(center.x + s * 0.15f, center.y - s)
        lineTo(center.x - s * 0.52f, center.y + s * 0.08f)
        lineTo(center.x - s * 0.02f, center.y + s * 0.08f)
        lineTo(center.x - s * 0.22f, center.y + s)
        lineTo(center.x + s * 0.55f, center.y - s * 0.12f)
        lineTo(center.x + s * 0.04f, center.y - s * 0.12f)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawMotorGear(
    center: Offset,
    outerRadius: Float,
    rotationDeg: Float,
    color: Color,
) {
    val teeth = 8
    val innerR = outerRadius * 0.72f
    rotate(degrees = rotationDeg, pivot = center) {
        for (i in 0 until teeth) {
            val angle = (i * (360f / teeth)) * (PI / 180.0)
            val start = Offset(
                center.x + (innerR * cos(angle)).toFloat(),
                center.y + (innerR * sin(angle)).toFloat(),
            )
            val end = Offset(
                center.x + (outerRadius * cos(angle)).toFloat(),
                center.y + (outerRadius * sin(angle)).toFloat(),
            )
            drawLine(color = color, start = start, end = end, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
        }
        drawCircle(
            color = color,
            radius = innerR,
            center = center,
            style = Stroke(width = 2.4.dp.toPx()),
        )
        drawCircle(
            color = color,
            radius = outerRadius * 0.28f,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}

private fun DrawScope.drawWrenchIcon(
    center: Offset,
    sizePx: Float,
    rotationDeg: Float,
    color: Color,
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val half = sizePx * 0.5f
        // Handle bar
        drawLine(
            color = color,
            start = Offset(center.x - half * 0.75f, center.y),
            end = Offset(center.x + half * 0.55f, center.y),
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        // Open jaw end
        drawArc(
            color = color,
            startAngle = 35f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(center.x + half * 0.3f, center.y - sizePx * 0.24f),
            size = Size(sizePx * 0.48f, sizePx * 0.48f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
        // Ring end
        drawCircle(
            color = color,
            radius = sizePx * 0.14f,
            center = Offset(center.x - half * 0.78f, center.y),
            style = Stroke(width = 2.5.dp.toPx()),
        )
    }
}

private fun DrawScope.drawGroundSymbol(center: Offset, widthPx: Float, color: Color) {
    val stroke = 2.4.dp.toPx()
    drawLine(
        color = color,
        start = Offset(center.x, center.y - widthPx * 0.45f),
        end = Offset(center.x, center.y),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    listOf(0f to 1f, 0.24f to 0.66f, 0.48f to 0.34f).forEach { (dy, ratio) ->
        val y = center.y + widthPx * dy
        val hw = widthPx * 0.5f * ratio
        drawLine(
            color = color,
            start = Offset(center.x - hw, y),
            end = Offset(center.x + hw, y),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawCapacitorSymbol(center: Offset, sizePx: Float, color: Color) {
    val stroke = 2.5.dp.toPx()
    val gap = sizePx * 0.16f
    val halfH = sizePx * 0.45f
    drawLine(color, Offset(center.x - sizePx * 0.6f, center.y), Offset(center.x - gap, center.y), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x + gap, center.y), Offset(center.x + sizePx * 0.6f, center.y), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x - gap, center.y - halfH), Offset(center.x - gap, center.y + halfH), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x + gap, center.y - halfH), Offset(center.x + gap, center.y + halfH), strokeWidth = stroke, cap = StrokeCap.Round)
}

private fun DrawScope.drawResistorSymbol(center: Offset, widthPx: Float, color: Color) {
    val hw = widthPx * 0.5f
    val hh = widthPx * 0.22f
    val path = Path().apply {
        moveTo(center.x - hw * 1.25f, center.y)
        lineTo(center.x - hw * 0.78f, center.y)
        lineTo(center.x - hw * 0.55f, center.y - hh)
        lineTo(center.x - hw * 0.22f, center.y + hh)
        lineTo(center.x + hw * 0.12f, center.y - hh)
        lineTo(center.x + hw * 0.45f, center.y + hh)
        lineTo(center.x + hw * 0.72f, center.y)
        lineTo(center.x + hw * 1.25f, center.y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawMultimeterDial(
    center: Offset,
    radiusPx: Float,
    needleAngle: Float,
    color: Color,
    accent: Color,
) {
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - radiusPx * 0.9f, center.y - radiusPx),
        size = Size(radiusPx * 1.8f, radiusPx * 2f),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 2.2.dp.toPx()),
    )
    drawArc(
        color = accent,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(center.x - radiusPx * 0.58f, center.y - radiusPx * 0.65f),
        size = Size(radiusPx * 1.16f, radiusPx * 1.16f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
    )
    val rad = needleAngle * (PI / 180.0)
    drawLine(
        color = accent,
        start = Offset(center.x, center.y + radiusPx * 0.2f),
        end = Offset(
            center.x + (radiusPx * 0.52f * cos(rad)).toFloat(),
            center.y + radiusPx * 0.2f + (radiusPx * 0.52f * sin(rad)).toFloat(),
        ),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(center.x, center.y + radiusPx * 0.2f))
}
