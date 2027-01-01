package com.example.report.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class HeaderAnimationType {
    HOME,
    DAILY_REPORTS,
    LUBRICATION,
    VIBRATION,
    INSULATION,
    THERMAL,
    MOTOR_MAP,
    FLOW,
    SCHEDULE,
    EQUIPMENT_HISTORY,
    EVALUATION,
    ATTENDANCE,
    MASTER_DATA,
    CONTACT_TREE,
}

internal val AnimGold = Color(0xFFFBBF24)
internal val AnimAmber = Color(0xFFF59E0B)
internal val AnimCyan = Color(0xFF38BDF8)
internal val AnimTeal = Color(0xFF2DD4BF)
internal val AnimRed = Color(0xFFFB7185)
internal val AnimGreen = Color(0xFF4ADE80)
internal val AnimLine = Color(0xFFE2E8F0)

/**
 * Subtle, expressive engineering animation drawn behind the BrandedTopBar.
 * Uses pure Jetpack Compose Canvas with smooth 60fps infinite transitions.
 */
@Composable
fun ScreenHeaderAnimation(
    type: HeaderAnimationType,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "header_anim_${type.name}")
    val tFast by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "t_fast",
    )
    val tSlow by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
        label = "t_slow",
    )
    val tPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "t_pulse",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        // Subtle drafting grid watermark along background
        val step = 22.dp.toPx()
        var gx = 0f
        while (gx < size.width) {
            drawLine(Color.White.copy(alpha = 0.035f), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
            gx += step
        }
        var gy = 0f
        while (gy < size.height) {
            drawLine(Color.White.copy(alpha = 0.035f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
            gy += step
        }

        when (type) {
            HeaderAnimationType.HOME -> drawHomeRadar(tFast, tSlow)
            HeaderAnimationType.DAILY_REPORTS -> drawExplodedMotor(tPulse, tFast)
            HeaderAnimationType.LUBRICATION -> drawGreaseGunMotor(tFast, tPulse)
            HeaderAnimationType.VIBRATION -> drawVibrationWaves(tFast)
            HeaderAnimationType.INSULATION -> drawInsulationMegger(tFast, tPulse)
            HeaderAnimationType.THERMAL -> drawThermalScan(tFast, tPulse)
            HeaderAnimationType.MOTOR_MAP -> drawMotorMapNetwork(tFast, tSlow)
            HeaderAnimationType.FLOW -> drawFlowProcess(tFast, tSlow)
            HeaderAnimationType.SCHEDULE -> drawScheduleAlarm(tFast, tPulse)
            HeaderAnimationType.EQUIPMENT_HISTORY -> drawHistoryGears(tSlow, tFast)
            HeaderAnimationType.EVALUATION -> drawEvaluationGauge(tPulse, tFast)
            HeaderAnimationType.ATTENDANCE -> drawAttendanceClock(tSlow, tFast)
            HeaderAnimationType.MASTER_DATA -> drawMasterDataSync(tFast, tSlow)
            HeaderAnimationType.CONTACT_TREE -> drawContactTreeHeader(tFast, tPulse)
        }
    }
}

/** 1. HOME — Substation control radar rings + live telemetry bars */
private fun DrawScope.drawHomeRadar(tFast: Float, tSlow: Float) {
    val cx = size.width * 0.72f
    val cy = size.height * 0.56f
    val maxR = size.height * 0.92f

    // Expanding radar rings
    for (i in 0..2) {
        val p = (tFast + i / 3f) % 1f
        drawCircle(
            color = AnimCyan.copy(alpha = (1f - p) * 0.34f),
            radius = maxR * (0.18f + 0.82f * p),
            center = Offset(cx, cy),
            style = Stroke(width = 1.6.dp.toPx()),
        )
    }
    // Sweeping radar wedge line
    val angleRad = tSlow * 2f * PI.toFloat()
    drawLine(
        color = AnimGold.copy(alpha = 0.55f),
        start = Offset(cx, cy),
        end = Offset(cx + cos(angleRad) * maxR * 0.72f, cy + sin(angleRad) * maxR * 0.72f),
        strokeWidth = 1.8.dp.toPx(),
        cap = StrokeCap.Round,
    )
    // Central hub
    drawCircle(AnimGold.copy(alpha = 0.85f), radius = 6.dp.toPx(), center = Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = 0.9f), radius = 2.5.dp.toPx(), center = Offset(cx, cy))

    // Alert beacon dots along orbit
    for (k in 0..3) {
        val a = angleRad + k * (PI.toFloat() / 2f) + 0.5f
        val r = maxR * (0.34f + (k % 2) * 0.22f)
        val dotColor = if (k == 1) AnimRed else if (k == 2) AnimGold else AnimGreen
        drawCircle(dotColor.copy(alpha = 0.75f), radius = 3.dp.toPx(), center = Offset(cx + cos(a) * r, cy + sin(a) * r))
    }

    // Equalizer telemetry bars on far right
    val barBaseX = size.width * 0.88f
    val barBaseY = size.height * 0.82f
    for (i in 0..4) {
        val h = (10f + 22f * ((sin(tFast * 2f * PI + i * 1.1) + 1.0) / 2.0)).toFloat().dp.toPx()
        drawRoundRect(
            color = if (i == 3) AnimGold.copy(alpha = 0.45f) else AnimCyan.copy(alpha = 0.35f),
            topLeft = Offset(barBaseX + i * 7.dp.toPx(), barBaseY - h),
            size = Size(4.dp.toPx(), h),
            cornerRadius = CornerRadius(2.dp.toPx()),
        )
    }
}

/**
 * 2. DAILY REPORTS — Electric Motor Complete Disassembly (Exploded View!)
 * Smoothly slides DE end-shield + shaft, rotor core, stator housing, bearings,
 * NDE end-shield, and cooling fan apart and back together.
 */
private fun DrawScope.drawExplodedMotor(tPulse: Float, tFast: Float) {
    // Pause slightly closed and fully exploded for crisp mechanical clarity
    val ease = ((sin((tPulse - 0.5f) * PI).toFloat() + 1f) / 2f)
    val explode = ease * 36.dp.toPx()
    val cx = size.width * 0.67f
    val cy = size.height * 0.56f
    val h = (size.height * 0.44f).coerceIn(28.dp.toPx(), 48.dp.toPx())
    val stroke = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
    val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)

    // Center assembly axis dashed guide line
    drawLine(
        color = AnimCyan.copy(alpha = 0.32f + ease * 0.25f),
        start = Offset(cx - 108.dp.toPx() - explode, cy),
        end = Offset(cx + 108.dp.toPx() + explode, cy),
        strokeWidth = 1.2.dp.toPx(),
        pathEffect = dash,
    )

    // --- Stator housing (center, stationary with cooling fins) ---
    val stW = 36.dp.toPx()
    drawRoundRect(
        color = AnimLine.copy(alpha = 0.14f),
        topLeft = Offset(cx - stW / 2f, cy - h * 0.52f),
        size = Size(stW, h * 1.04f),
        cornerRadius = CornerRadius(3.dp.toPx()),
    )
    drawRoundRect(
        color = AnimLine.copy(alpha = 0.72f),
        topLeft = Offset(cx - stW / 2f, cy - h * 0.52f),
        size = Size(stW, h * 1.04f),
        cornerRadius = CornerRadius(3.dp.toPx()),
        style = stroke,
    )
    // Cooling fins
    for (i in 0..4) {
        val fy = cy - h * 0.40f + i * (h * 0.20f)
        drawLine(AnimCyan.copy(alpha = 0.5f), Offset(cx - stW / 2f + 2.dp.toPx(), fy), Offset(cx + stW / 2f - 2.dp.toPx(), fy), 1.4.dp.toPx())
    }
    // Terminal box on top of stator
    drawRoundRect(
        color = AnimGold.copy(alpha = 0.65f),
        topLeft = Offset(cx - 9.dp.toPx(), cy - h * 0.52f - 7.dp.toPx()),
        size = Size(18.dp.toPx(), 7.dp.toPx()),
        cornerRadius = CornerRadius(1.5.dp.toPx()),
        style = stroke,
    )

    // --- Rotor (slides left slightly) ---
    val rotorX = cx - explode * 0.58f
    val rW = 24.dp.toPx()
    val rH = h * 0.56f
    drawRoundRect(
        color = AnimAmber.copy(alpha = 0.22f),
        topLeft = Offset(rotorX - rW / 2f, cy - rH / 2f),
        size = Size(rW, rH),
        cornerRadius = CornerRadius(2.dp.toPx()),
    )
    drawRoundRect(
        color = AnimGold.copy(alpha = 0.85f),
        topLeft = Offset(rotorX - rW / 2f, cy - rH / 2f),
        size = Size(rW, rH),
        cornerRadius = CornerRadius(2.dp.toPx()),
        style = stroke,
    )
    // Rotor copper bars
    val barShift = (tFast * 6.dp.toPx())
    for (b in -1..1) {
        val by = cy + b * 6.dp.toPx() + ((barShift % 4.dp.toPx()) - 2.dp.toPx()) * 0.2f
        drawLine(AnimGold.copy(alpha = 0.6f), Offset(rotorX - rW / 2f + 2.dp.toPx(), by), Offset(rotorX + rW / 2f - 2.dp.toPx(), by), 1.3.dp.toPx())
    }

    // --- DE Bearing (slides further left) ---
    val deBrgX = cx - 26.dp.toPx() - explode * 0.88f
    drawBearingRing(deBrgX, cy, h * 0.22f, AnimCyan)

    // --- DE End-Shield + Drive Shaft (slides far left) ---
    val deShieldX = cx - 34.dp.toPx() - explode * 1.18f
    drawEndShield(deShieldX, cy, h * 0.96f, isLeft = true, color = AnimLine)
    // Shaft stub
    drawRect(
        color = AnimLine.copy(alpha = 0.82f),
        topLeft = Offset(deShieldX - 24.dp.toPx(), cy - 3.5.dp.toPx()),
        size = Size(20.dp.toPx(), 7.dp.toPx()),
    )

    // --- NDE Bearing (slides right) ---
    val ndeBrgX = cx + 26.dp.toPx() + explode * 0.72f
    drawBearingRing(ndeBrgX, cy, h * 0.22f, AnimCyan)

    // --- NDE End-Shield (slides further right) ---
    val ndeShieldX = cx + 34.dp.toPx() + explode * 1.02f
    drawEndShield(ndeShieldX, cy, h * 0.96f, isLeft = false, color = AnimLine)

    // --- Cooling Fan & Fan Cowl (slides far right) ---
    val fanX = cx + 48.dp.toPx() + explode * 1.38f
    rotate(degrees = tFast * 360f, pivot = Offset(fanX, cy)) {
        for (i in 0..5) {
            val a = i * 60f
            rotate(degrees = a, pivot = Offset(fanX, cy)) {
                drawLine(AnimGold.copy(alpha = 0.85f), Offset(fanX, cy), Offset(fanX, cy - h * 0.30f), 2.2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
    drawCircle(AnimGold.copy(alpha = 0.85f), radius = 3.5.dp.toPx(), center = Offset(fanX, cy))

    // Fan cover arc
    val cowlX = cx + 56.dp.toPx() + explode * 1.60f
    drawEndShield(cowlX, cy, h * 0.82f, isLeft = false, color = AnimCyan.copy(alpha = 0.72f))
}

private fun DrawScope.drawBearingRing(cx: Float, cy: Float, r: Float, color: Color) {
    drawCircle(color.copy(alpha = 0.16f), radius = r, center = Offset(cx, cy))
    drawCircle(color.copy(alpha = 0.88f), radius = r, center = Offset(cx, cy), style = Stroke(1.6.dp.toPx()))
    drawCircle(color.copy(alpha = 0.75f), radius = r * 0.52f, center = Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
    for (i in 0..5) {
        val a = i * (PI / 3.0)
        val br = r * 0.76f
        drawCircle(AnimGold, radius = 1.6.dp.toPx(), center = Offset(cx + cos(a).toFloat() * br, cy + sin(a).toFloat() * br))
    }
}

private fun DrawScope.drawEndShield(x: Float, cy: Float, height: Float, isLeft: Boolean, color: Color) {
    val w = 8.dp.toPx()
    val sign = if (isLeft) -1f else 1f
    val path = Path().apply {
        moveTo(x, cy - height / 2f)
        lineTo(x + sign * w, cy - height * 0.36f)
        lineTo(x + sign * w, cy + height * 0.36f)
        lineTo(x, cy + height / 2f)
        close()
    }
    drawPath(path, color.copy(alpha = 0.16f))
    drawPath(path, color.copy(alpha = 0.82f), style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round))
}

/**
 * 3. LUBRICATION — Manual Grease Gun Greasing an Electric Motor Bearing!
 * Features a lever-action grease gun pumping back and forth and squeezing
 * golden grease droplets straight into the motor bearing nipple.
 */
private fun DrawScope.drawGreaseGunMotor(tFast: Float, tPulse: Float) {
    val cy = size.height * 0.60f
    val motorX = size.width * 0.78f
    val mW = 54.dp.toPx()
    val mH = (size.height * 0.52f).coerceIn(32.dp.toPx(), 48.dp.toPx())

    // --- Electric Motor housing on the right ---
    drawRoundRect(
        color = AnimLine.copy(alpha = 0.14f),
        topLeft = Offset(motorX - mW / 2f, cy - mH / 2f),
        size = Size(mW, mH),
        cornerRadius = CornerRadius(5.dp.toPx()),
    )
    drawRoundRect(
        color = AnimLine.copy(alpha = 0.75f),
        topLeft = Offset(motorX - mW / 2f, cy - mH / 2f),
        size = Size(mW, mH),
        cornerRadius = CornerRadius(5.dp.toPx()),
        style = Stroke(1.6.dp.toPx()),
    )
    // Cooling fins
    for (i in 0..3) {
        val fy = cy - mH * 0.30f + i * (mH * 0.20f)
        drawLine(AnimCyan.copy(alpha = 0.45f), Offset(motorX - mW * 0.35f, fy), Offset(motorX + mW * 0.35f, fy), 1.4.dp.toPx())
    }
    // Rotating motor DE bearing face on left edge
    val brgX = motorX - mW / 2f - 4.dp.toPx()
    drawBearingRing(brgX, cy, mH * 0.28f, AnimCyan)
    rotate(degrees = tFast * 360f, pivot = Offset(brgX, cy)) {
        drawLine(AnimGold.copy(alpha = 0.85f), Offset(brgX - 5.dp.toPx(), cy), Offset(brgX + 5.dp.toPx(), cy), 1.5.dp.toPx())
    }

    // Grease nipple sticking out toward grease gun nozzle
    val nippleX = brgX - mH * 0.28f
    val nippleY = cy - 4.dp.toPx()
    drawLine(AnimGold, Offset(nippleX - 5.dp.toPx(), nippleY), Offset(nippleX + 1.dp.toPx(), nippleY), 2.8.dp.toPx(), cap = StrokeCap.Round)

    // --- Manual Grease Gun on the left ---
    val pumpOsc = sin(tFast * 2f * PI.toFloat() * 2f) // 2 pumps per cycle
    val gunHeadX = nippleX - 30.dp.toPx()
    val gunHeadY = nippleY - 8.dp.toPx()

    // Slight recoil when pumping
    val recoilX = if (pumpOsc > 0f) pumpOsc * 2.dp.toPx() else 0f

    // Flexible hose / nozzle reaching the grease nipple
    val nozzlePath = Path().apply {
        moveTo(gunHeadX + recoilX, gunHeadY)
        cubicTo(
            gunHeadX + 12.dp.toPx(), gunHeadY - 4.dp.toPx(),
            nippleX - 18.dp.toPx(), nippleY - 1.dp.toPx(),
            nippleX - 4.dp.toPx(), nippleY,
        )
    }
    drawPath(nozzlePath, AnimLine.copy(alpha = 0.85f), style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))

    // Gun body cylinder (angled slightly upward left)
    rotate(degrees = -18f, pivot = Offset(gunHeadX + recoilX, gunHeadY)) {
        val cylW = 46.dp.toPx()
        val cylH = 14.dp.toPx()
        val topLeft = Offset(gunHeadX + recoilX - cylW, gunHeadY - cylH / 2f)
        // Barrel filled partially with golden grease
        drawRoundRect(AnimGold.copy(alpha = 0.26f), topLeft, Size(cylW * 0.72f, cylH), CornerRadius(3.dp.toPx()))
        drawRoundRect(AnimLine.copy(alpha = 0.88f), topLeft, Size(cylW, cylH), CornerRadius(3.dp.toPx()), style = Stroke(1.8.dp.toPx()))
        // Grease gun head collar
        drawRoundRect(AnimAmber.copy(alpha = 0.82f), Offset(gunHeadX + recoilX - 10.dp.toPx(), gunHeadY - cylH * 0.62f), Size(11.dp.toPx(), cylH * 1.24f), CornerRadius(2.dp.toPx()))
        // Rear T-handle plunger rod
        drawLine(AnimLine.copy(alpha = 0.75f), Offset(topLeft.x - 10.dp.toPx(), gunHeadY), Offset(topLeft.x, gunHeadY), 2.dp.toPx())
        drawLine(AnimGold.copy(alpha = 0.85f), Offset(topLeft.x - 10.dp.toPx(), gunHeadY - 6.dp.toPx()), Offset(topLeft.x - 10.dp.toPx(), gunHeadY + 6.dp.toPx()), 2.5.dp.toPx(), cap = StrokeCap.Round)
    }

    // Animated pumping lever handle!
    val leverAngle = -25f + (pumpOsc * 0.5f + 0.5f) * 38f
    rotate(degrees = leverAngle, pivot = Offset(gunHeadX + recoilX - 6.dp.toPx(), gunHeadY + 4.dp.toPx())) {
        val pivotX = gunHeadX + recoilX - 6.dp.toPx()
        val pivotY = gunHeadY + 4.dp.toPx()
        drawLine(AnimGold, Offset(pivotX, pivotY), Offset(pivotX - 30.dp.toPx(), pivotY + 12.dp.toPx()), 3.4.dp.toPx(), cap = StrokeCap.Round)
        // Rubber grip
        drawLine(AnimAmber, Offset(pivotX - 20.dp.toPx(), pivotY + 8.dp.toPx()), Offset(pivotX - 34.dp.toPx(), pivotY + 14.dp.toPx()), 5.dp.toPx(), cap = StrokeCap.Round)
    }

    // Animated golden grease droplets squeezed into the bearing!
    for (d in 0..2) {
        val dpProg = (tFast * 2f + d * 0.33f) % 1f
        val dx = nippleX - 3.dp.toPx() + dpProg * 14.dp.toPx()
        val dy = nippleY + sin(dpProg * PI.toFloat()) * 4.dp.toPx()
        val alpha = (1f - dpProg) * 0.95f
        drawCircle(AnimGold.copy(alpha = alpha), radius = (2.6f - dpProg * 1.1f).dp.toPx(), center = Offset(dx, dy))
    }
    // Glow pulse inside bearing housing receiving grease
    drawCircle(
        color = AnimGold.copy(alpha = 0.14f + tPulse * 0.24f),
        radius = mH * 0.30f,
        center = Offset(brgX, cy),
    )
}

/** 4. VIBRATION — Live Tri-Axial V/H/A Oscilloscope Waveforms */
private fun DrawScope.drawVibrationWaves(tFast: Float) {
    val startX = size.width * 0.42f
    val endX = size.width * 0.96f
    val w = (endX - startX).coerceAtLeast(10f)
    val cy = size.height * 0.56f
    val phase = tFast * 2f * PI.toFloat()

    // Baseline
    drawLine(Color.White.copy(alpha = 0.18f), Offset(startX, cy), Offset(endX, cy), 1.dp.toPx())

    val traces = listOf(
        Triple(AnimGreen, 0.32f, 0f),   // Vertical
        Triple(AnimCyan, 0.22f, 2.0f),  // Horizontal
        Triple(AnimGold, 0.14f, 4.1f),  // Axial
    )
    traces.forEach { (color, ampFactor, offsetPhase) ->
        val path = Path()
        val steps = 48
        for (i in 0..steps) {
            val frac = i.toFloat() / steps
            val x = startX + frac * w
            val env = sin(frac * PI.toFloat())
            val y = cy + sin(frac * 14f - phase * 2f + offsetPhase) * size.height * ampFactor * env
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color.copy(alpha = 0.72f), style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
    }

    // Accelerometer sensor dot bouncing on right edge
    val probeY = cy + sin(phase * 2f) * 9.dp.toPx()
    drawLine(AnimGold.copy(alpha = 0.75f), Offset(endX - 10.dp.toPx(), probeY), Offset(endX - 10.dp.toPx(), probeY + 12.dp.toPx()), 2.dp.toPx())
    drawCircle(AnimGold, radius = 4.dp.toPx(), center = Offset(endX - 10.dp.toPx(), probeY))
}

/** 5. INSULATION — High-Voltage Megger Dial & Test Arc Sparks */
private fun DrawScope.drawInsulationMegger(tFast: Float, tPulse: Float) {
    val cx = size.width * 0.78f
    val cy = size.height * 0.76f
    val r = (size.height * 0.56f).coerceIn(28.dp.toPx(), 46.dp.toPx())

    // Semicircular analog Megger arc
    drawArc(
        color = AnimCyan.copy(alpha = 0.35f),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2, r * 2),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
    )
    // Colored zone arc (safe green on right)
    drawArc(
        color = AnimGreen.copy(alpha = 0.78f),
        startAngle = 290f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2, r * 2),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
    )
    // Needle sweeping smoothly
    val needleAngle = (195f + tPulse * 145f) * PI.toFloat() / 180f
    drawLine(
        color = AnimGold,
        start = Offset(cx, cy),
        end = Offset(cx + cos(needleAngle) * r * 0.85f, cy + sin(needleAngle) * r * 0.85f),
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawCircle(AnimGold, radius = 4.dp.toPx(), center = Offset(cx, cy))

    // Animated HV lightning bolt left of dial
    val bx = size.width * 0.60f
    val by = size.height * 0.54f
    val boltAlpha = 0.35f + 0.65f * ((sin(tFast * 4f * PI.toFloat()) + 1f) / 2f)
    val bolt = Path().apply {
        moveTo(bx + 6.dp.toPx(), by - 18.dp.toPx())
        lineTo(bx - 6.dp.toPx(), by + 1.dp.toPx())
        lineTo(bx + 2.dp.toPx(), by + 1.dp.toPx())
        lineTo(bx - 5.dp.toPx(), by + 18.dp.toPx())
        lineTo(bx + 9.dp.toPx(), by - 3.dp.toPx())
        lineTo(bx + 1.dp.toPx(), by - 3.dp.toPx())
        close()
    }
    drawPath(bolt, AnimGold.copy(alpha = boltAlpha * 0.55f))
    drawPath(bolt, AnimCyan.copy(alpha = boltAlpha), style = Stroke(1.2.dp.toPx()))
}

/** 6. THERMAL — Infrared Camera Scan & Heat Signature Contours */
private fun DrawScope.drawThermalScan(tFast: Float, tPulse: Float) {
    val cx = size.width * 0.74f
    val cy = size.height * 0.54f
    val boxW = 92.dp.toPx()
    val boxH = (size.height * 0.64f).coerceIn(36.dp.toPx(), 54.dp.toPx())

    // Glowing thermal contour blob inside motor silhouette
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                AnimRed.copy(alpha = 0.58f + tPulse * 0.22f),
                AnimAmber.copy(alpha = 0.36f),
                AnimCyan.copy(alpha = 0.14f),
                Color.Transparent,
            ),
            center = Offset(cx, cy),
            radius = boxW * 0.42f,
        ),
        radius = boxW * 0.42f,
        center = Offset(cx, cy),
    )

    // IR camera reticle corners
    val left = cx - boxW / 2f
    val top = cy - boxH / 2f
    val right = cx + boxW / 2f
    val bottom = cy + boxH / 2f
    val corner = 11.dp.toPx()
    val stroke = 2.dp.toPx()
    val cColor = AnimGold.copy(alpha = 0.85f)
    // Top-left
    drawLine(cColor, Offset(left, top), Offset(left + corner, top), stroke)
    drawLine(cColor, Offset(left, top), Offset(left, top + corner), stroke)
    // Top-right
    drawLine(cColor, Offset(right, top), Offset(right - corner, top), stroke)
    drawLine(cColor, Offset(right, top), Offset(right, top + corner), stroke)
    // Bottom-left
    drawLine(cColor, Offset(left, bottom), Offset(left + corner, bottom), stroke)
    drawLine(cColor, Offset(left, bottom), Offset(left, bottom - corner), stroke)
    // Bottom-right
    drawLine(cColor, Offset(right, bottom), Offset(right - corner, bottom), stroke)
    drawLine(cColor, Offset(right, bottom), Offset(right, bottom - corner), stroke)

    // Vertical laser scanline sweeping across reticle
    val scanX = left + ((sin(tFast * 2f * PI.toFloat()) + 1f) / 2f) * boxW
    drawLine(AnimRed.copy(alpha = 0.82f), Offset(scanX, top + 2.dp.toPx()), Offset(scanX, bottom - 2.dp.toPx()), 1.8.dp.toPx())
    // Crosshair target at hotspot
    drawCircle(Color.White.copy(alpha = 0.8f), radius = 6.dp.toPx(), center = Offset(cx, cy), style = Stroke(1.3.dp.toPx()))
    drawCircle(AnimRed, radius = 2.dp.toPx(), center = Offset(cx, cy))
}
