package com.example.report.ui.components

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
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 7. MOTOR MAP — Central Motor Hub Radiating Energy Packets to Linked Tag Nodes */
internal fun DrawScope.drawMotorMapNetwork(tFast: Float, tSlow: Float) {
    val cx = size.width * 0.74f
    val cy = size.height * 0.54f
    val nodes = listOf(
        Offset(cx - 64.dp.toPx(), cy - 18.dp.toPx()),
        Offset(cx - 52.dp.toPx(), cy + 20.dp.toPx()),
        Offset(cx + 58.dp.toPx(), cy - 20.dp.toPx()),
        Offset(cx + 68.dp.toPx(), cy + 16.dp.toPx()),
        Offset(cx, cy - 26.dp.toPx()),
    )

    nodes.forEachIndexed { idx, node ->
        drawLine(AnimCyan.copy(alpha = 0.35f), Offset(cx, cy), node, 1.4.dp.toPx())
        // Travelling data/power pulse along each link
        val p = (tFast + idx * 0.2f) % 1f
        val px = cx + (node.x - cx) * p
        val py = cy + (node.y - cy) * p
        drawCircle(AnimGold.copy(alpha = 0.92f), radius = 2.6.dp.toPx(), center = Offset(px, py))
        // Tag node circle
        drawCircle(AnimCyan.copy(alpha = 0.25f), radius = 7.dp.toPx(), center = node)
        drawCircle(AnimCyan.copy(alpha = 0.85f), radius = 4.dp.toPx(), center = node, style = Stroke(1.3.dp.toPx()))
    }

    // Rotating motor ring hub
    rotate(degrees = tSlow * 360f, pivot = Offset(cx, cy)) {
        drawCircle(AnimGold.copy(alpha = 0.78f), radius = 14.dp.toPx(), center = Offset(cx, cy), style = Stroke(1.6.dp.toPx()))
        for (i in 0..3) {
            val a = i * (PI / 2.0)
            drawCircle(AnimGold, radius = 2.dp.toPx(), center = Offset(cx + cos(a).toFloat() * 14.dp.toPx(), cy + sin(a).toFloat() * 14.dp.toPx()))
        }
    }
    drawCircle(AnimAmber.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = 0.9f), radius = 3.5.dp.toPx(), center = Offset(cx, cy))
}

/** 8. FLOW — Process Flow Sheet P&ID with Flowing Particles & Spinning Fan */
internal fun DrawScope.drawFlowProcess(tFast: Float, tSlow: Float) {
    val startX = size.width * 0.50f
    val yTop = size.height * 0.34f
    val yBot = size.height * 0.72f
    val midX = size.width * 0.72f
    val endX = size.width * 0.92f

    // Process piping schematic
    val pipe = Path().apply {
        moveTo(startX, yBot)
        lineTo(midX - 18.dp.toPx(), yBot)
        lineTo(midX, yTop)
        lineTo(endX, yTop)
    }
    drawPath(pipe, AnimCyan.copy(alpha = 0.45f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Mini silo box
    drawRoundRect(
        color = AnimLine.copy(alpha = 0.7f),
        topLeft = Offset(startX - 12.dp.toPx(), yBot - 22.dp.toPx()),
        size = Size(16.dp.toPx(), 24.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx()),
        style = Stroke(1.4.dp.toPx()),
    )

    // Flowing material dots along pipe
    for (i in 0..4) {
        val p = (tFast + i * 0.2f) % 1f
        val pt = when {
            p < 0.4f -> {
                val f = p / 0.4f
                Offset(startX + (midX - 18.dp.toPx() - startX) * f, yBot)
            }
            p < 0.65f -> {
                val f = (p - 0.4f) / 0.25f
                Offset((midX - 18.dp.toPx()) + 18.dp.toPx() * f, yBot + (yTop - yBot) * f)
            }
            else -> {
                val f = (p - 0.65f) / 0.35f
                Offset(midX + (endX - midX) * f, yTop)
            }
        }
        drawCircle(AnimGold.copy(alpha = 0.92f), radius = 2.6.dp.toPx(), center = pt)
    }

    // Spinning .M0 fan symbol at top-right
    val fanX = endX - 6.dp.toPx()
    val fanY = yTop + 18.dp.toPx()
    drawCircle(AnimTeal.copy(alpha = 0.75f), radius = 10.dp.toPx(), center = Offset(fanX, fanY), style = Stroke(1.4.dp.toPx()))
    rotate(degrees = tSlow * 720f, pivot = Offset(fanX, fanY)) {
        for (i in 0..2) {
            rotate(degrees = i * 120f, pivot = Offset(fanX, fanY)) {
                drawLine(AnimGold, Offset(fanX, fanY), Offset(fanX, fanY - 8.dp.toPx()), 1.8.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}

/** 9. SCHEDULE — PM Calendar Grid + Ringing 7:45 AM Alarm Bell */
internal fun DrawScope.drawScheduleAlarm(tFast: Float, tPulse: Float) {
    // Mini calendar grid
    val gx = size.width * 0.56f
    val gy = size.height * 0.32f
    val gw = 46.dp.toPx()
    val gh = 36.dp.toPx()
    drawRoundRect(AnimLine.copy(alpha = 0.14f), Offset(gx, gy), Size(gw, gh), CornerRadius(5.dp.toPx()))
    drawRoundRect(AnimLine.copy(alpha = 0.7f), Offset(gx, gy), Size(gw, gh), CornerRadius(5.dp.toPx()), style = Stroke(1.4.dp.toPx()))
    drawLine(AnimCyan.copy(alpha = 0.7f), Offset(gx, gy + 9.dp.toPx()), Offset(gx + gw, gy + 9.dp.toPx()), 1.4.dp.toPx())

    val activeIdx = (tFast * 6f).toInt() % 6
    for (r in 0..1) {
        for (c in 0..2) {
            val idx = r * 3 + c
            val dx = gx + 9.dp.toPx() + c * 13.dp.toPx()
            val dy = gy + 17.dp.toPx() + r * 11.dp.toPx()
            drawCircle(
                color = if (idx <= activeIdx) AnimGreen.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.25f),
                radius = 3.dp.toPx(),
                center = Offset(dx, dy),
            )
        }
    }

    // Ringing alarm bell on right
    val bx = size.width * 0.83f
    val by = size.height * 0.54f
    val swing = sin(tFast * 8f * PI.toFloat()) * 14f * (0.4f + 0.6f * tPulse)
    rotate(degrees = swing, pivot = Offset(bx, by - 14.dp.toPx())) {
        val bell = Path().apply {
            moveTo(bx - 10.dp.toPx(), by + 8.dp.toPx())
            cubicTo(bx - 10.dp.toPx(), by - 10.dp.toPx(), bx - 6.dp.toPx(), by - 14.dp.toPx(), bx, by - 14.dp.toPx())
            cubicTo(bx + 6.dp.toPx(), by - 14.dp.toPx(), bx + 10.dp.toPx(), by - 10.dp.toPx(), bx + 10.dp.toPx(), by + 8.dp.toPx())
            close()
        }
        drawPath(bell, AnimGold.copy(alpha = 0.3f))
        drawPath(bell, AnimGold.copy(alpha = 0.9f), style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
        drawCircle(AnimAmber, radius = 3.dp.toPx(), center = Offset(bx, by + 11.dp.toPx()))
    }
    // Sound wave arcs
    val waveAlpha = (1f - tPulse) * 0.6f
    drawArc(AnimGold.copy(alpha = waveAlpha), -35f, 70f, false, Offset(bx - 18.dp.toPx(), by - 14.dp.toPx()), Size(36.dp.toPx(), 28.dp.toPx()), style = Stroke(1.4.dp.toPx()))
    drawArc(AnimGold.copy(alpha = waveAlpha), 145f, 70f, false, Offset(bx - 18.dp.toPx(), by - 14.dp.toPx()), Size(36.dp.toPx(), 28.dp.toPx()), style = Stroke(1.4.dp.toPx()))
}

/** 10. EQUIPMENT HISTORY — Interlocked Rotating Gears & Milestone Timeline */
internal fun DrawScope.drawHistoryGears(tSlow: Float, tFast: Float) {
    val g1 = Offset(size.width * 0.72f, size.height * 0.56f)
    val g2 = Offset(g1.x + 29.dp.toPx(), g1.y - 10.dp.toPx())
    drawGear(g1, radius = 16.dp.toPx(), teeth = 8, angleDeg = tSlow * 360f, color = AnimCyan)
    drawGear(g2, radius = 11.dp.toPx(), teeth = 6, angleDeg = -tSlow * 480f + 22f, color = AnimGold)

    // History timeline dots sweeping
    val tlStart = size.width * 0.44f
    val tlEnd = size.width * 0.64f
    val tlY = size.height * 0.62f
    drawLine(AnimLine.copy(alpha = 0.45f), Offset(tlStart, tlY), Offset(tlEnd, tlY), 1.5.dp.toPx())
    val cursorX = tlStart + (tlEnd - tlStart) * tFast
    drawCircle(AnimGold, radius = 4.dp.toPx(), center = Offset(cursorX, tlY))
    for (i in 0..3) {
        val x = tlStart + i * ((tlEnd - tlStart) / 3f)
        drawCircle(if (x <= cursorX) AnimGreen else AnimCyan.copy(alpha = 0.55f), radius = 2.8.dp.toPx(), center = Offset(x, tlY))
    }
}

private fun DrawScope.drawGear(center: Offset, radius: Float, teeth: Int, angleDeg: Float, color: Color) {
    rotate(degrees = angleDeg, pivot = center) {
        drawCircle(color.copy(alpha = 0.16f), radius = radius * 0.85f, center = center)
        drawCircle(color.copy(alpha = 0.82f), radius = radius * 0.80f, center = center, style = Stroke(1.6.dp.toPx()))
        drawCircle(color.copy(alpha = 0.75f), radius = radius * 0.34f, center = center, style = Stroke(1.4.dp.toPx()))
        for (i in 0 until teeth) {
            rotate(degrees = i * (360f / teeth), pivot = center) {
                drawLine(
                    color = color.copy(alpha = 0.85f),
                    start = Offset(center.x, center.y - radius * 0.78f),
                    end = Offset(center.x, center.y - radius * 1.12f),
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/** 11. EVALUATION — Rising KPI Bars & Sweeping Performance Arc */
internal fun DrawScope.drawEvaluationGauge(tPulse: Float, tFast: Float) {
    val bx = size.width * 0.62f
    val baseY = size.height * 0.78f
    val heights = listOf(0.32f, 0.52f, 0.44f, 0.74f, 0.90f)
    heights.forEachIndexed { idx, frac ->
        val anim = (0.75f + 0.25f * sin(tFast * 2f * PI.toFloat() + idx * 0.8f))
        val h = size.height * 0.52f * frac * anim
        val color = if (idx == 4) AnimGold else AnimGreen
        drawRoundRect(
            color = color.copy(alpha = 0.65f),
            topLeft = Offset(bx + idx * 11.dp.toPx(), baseY - h),
            size = Size(7.dp.toPx(), h),
            cornerRadius = CornerRadius(2.dp.toPx()),
        )
    }

    // Sparkling KPI star on right
    val sx = size.width * 0.88f
    val sy = size.height * 0.44f
    val scale = 0.85f + 0.28f * tPulse
    drawStar(Offset(sx, sy), outerR = 11.dp.toPx() * scale, innerR = 4.5.dp.toPx() * scale, color = AnimGold)
}

private fun DrawScope.drawStar(center: Offset, outerR: Float, innerR: Float, color: Color) {
    val path = Path()
    for (i in 0..9) {
        val a = -PI / 2.0 + i * (PI / 5.0)
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + cos(a).toFloat() * r
        val y = center.y + sin(a).toFloat() * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color.copy(alpha = 0.4f))
    drawPath(path, color.copy(alpha = 0.9f), style = Stroke(1.3.dp.toPx()))
}

/** 12. ATTENDANCE — Analog Shift Clock with Sweeping Hands */
internal fun DrawScope.drawAttendanceClock(tSlow: Float, tFast: Float) {
    val cx = size.width * 0.78f
    val cy = size.height * 0.54f
    val r = (size.height * 0.36f).coerceIn(18.dp.toPx(), 28.dp.toPx())

    drawCircle(AnimCyan.copy(alpha = 0.14f), radius = r, center = Offset(cx, cy))
    drawCircle(AnimLine.copy(alpha = 0.82f), radius = r, center = Offset(cx, cy), style = Stroke(1.8.dp.toPx()))
    // Tick marks
    for (i in 0..11) {
        val a = i * (PI / 6.0)
        drawLine(
            color = AnimGold.copy(alpha = 0.7f),
            start = Offset(cx + cos(a).toFloat() * r * 0.82f, cy + sin(a).toFloat() * r * 0.82f),
            end = Offset(cx + cos(a).toFloat() * r * 0.96f, cy + sin(a).toFloat() * r * 0.96f),
            strokeWidth = 1.4.dp.toPx(),
        )
    }
    // Minute hand
    val minA = tFast * 2f * PI.toFloat() - PI.toFloat() / 2f
    drawLine(AnimGold, Offset(cx, cy), Offset(cx + cos(minA) * r * 0.68f, cy + sin(minA) * r * 0.68f), 1.8.dp.toPx(), cap = StrokeCap.Round)
    // Hour hand
    val hrA = tSlow * 2f * PI.toFloat() - PI.toFloat() / 2f
    drawLine(Color.White, Offset(cx, cy), Offset(cx + cos(hrA) * r * 0.45f, cy + sin(hrA) * r * 0.45f), 2.2.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(AnimGold, radius = 2.5.dp.toPx(), center = Offset(cx, cy))

    // Shift wave arc on left of clock
    val waveStart = size.width * 0.50f
    val path = Path()
    for (i in 0..24) {
        val f = i / 24f
        val x = waveStart + f * 62.dp.toPx()
        val y = cy + sin(f * 6f + tFast * 2f * PI.toFloat()) * 8.dp.toPx()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, AnimTeal.copy(alpha = 0.55f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
}

/** 13. MASTER DATA — Stacked Database Cylinders & Sync Arrows */
internal fun DrawScope.drawMasterDataSync(tFast: Float, tSlow: Float) {
    val cx = size.width * 0.72f
    val cy = size.height * 0.54f
    val w = 38.dp.toPx()
    val ovalH = 9.dp.toPx()

    // 3 stacked DB discs
    for (i in -1..1) {
        val dy = cy + i * 11.dp.toPx()
        drawOval(AnimCyan.copy(alpha = 0.16f + (1 - i) * 0.06f), Offset(cx - w / 2f, dy - ovalH / 2f), Size(w, ovalH))
        drawOval(AnimCyan.copy(alpha = 0.78f), Offset(cx - w / 2f, dy - ovalH / 2f), Size(w, ovalH), style = Stroke(1.4.dp.toPx()))
    }
    drawLine(AnimCyan.copy(alpha = 0.75f), Offset(cx - w / 2f, cy - 11.dp.toPx()), Offset(cx - w / 2f, cy + 11.dp.toPx()), 1.4.dp.toPx())
    drawLine(AnimCyan.copy(alpha = 0.75f), Offset(cx + w / 2f, cy - 11.dp.toPx()), Offset(cx + w / 2f, cy + 11.dp.toPx()), 1.4.dp.toPx())

    // Spinning sync ring next to DB
    val sx = cx + 44.dp.toPx()
    val sr = 13.dp.toPx()
    rotate(degrees = tSlow * 360f, pivot = Offset(sx, cy)) {
        drawArc(AnimGold.copy(alpha = 0.85f), 20f, 120f, false, Offset(sx - sr, cy - sr), Size(sr * 2, sr * 2), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        drawArc(AnimGreen.copy(alpha = 0.80f), 200f, 120f, false, Offset(sx - sr, cy - sr), Size(sr * 2, sr * 2), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }

    // Travelling packet between DB and sync icon
    val px = cx + w / 2f + (sx - sr - (cx + w / 2f)) * tFast
    drawCircle(AnimGold, radius = 2.6.dp.toPx(), center = Offset(px, cy))
}

/** 14. CONTACT TREE (تواصل بي) — Animated Hierarchy Tree & Live Call Signal Waves */
internal fun DrawScope.drawContactTreeHeader(tFast: Float, tPulse: Float) {
    val root = Offset(size.width * 0.72f, size.height * 0.24f)
    val midLeft = Offset(size.width * 0.61f, size.height * 0.52f)
    val midRight = Offset(size.width * 0.83f, size.height * 0.52f)
    val leaves = listOf(
        Offset(size.width * 0.55f, size.height * 0.78f),
        Offset(size.width * 0.67f, size.height * 0.78f),
        Offset(size.width * 0.77f, size.height * 0.78f),
        Offset(size.width * 0.89f, size.height * 0.78f),
    )

    val links = listOf(
        root to midLeft,
        root to midRight,
        midLeft to leaves[0],
        midLeft to leaves[1],
        midRight to leaves[2],
        midRight to leaves[3],
    )

    links.forEachIndexed { idx, (a, b) ->
        drawLine(AnimCyan.copy(alpha = 0.36f), a, b, 1.5.dp.toPx(), cap = StrokeCap.Round)
        val p = (tFast + idx * 0.16f) % 1f
        val px = a.x + (b.x - a.x) * p
        val py = a.y + (b.y - a.y) * p
        drawCircle(AnimGold.copy(alpha = 0.9f), radius = 2.3.dp.toPx(), center = Offset(px, py))
    }

    // Pulsing signal ring around top Manager node
    val ringR = (8.dp.toPx() + tPulse * 14.dp.toPx())
    drawCircle(
        color = AnimGreen.copy(alpha = (1f - tPulse) * 0.55f),
        radius = ringR,
        center = root,
        style = Stroke(1.4.dp.toPx()),
    )

    // Draw nodes
    drawCircle(AnimGold.copy(alpha = 0.9f), radius = 6.dp.toPx(), center = root)
    drawCircle(Color.White.copy(alpha = 0.95f), radius = 2.4.dp.toPx(), center = root)

    listOf(midLeft, midRight).forEach { pt ->
        drawCircle(AnimTeal.copy(alpha = 0.3f), radius = 7.dp.toPx(), center = pt)
        drawCircle(AnimTeal.copy(alpha = 0.9f), radius = 4.4.dp.toPx(), center = pt, style = Stroke(1.4.dp.toPx()))
    }
    leaves.forEach { pt ->
        drawCircle(AnimGreen.copy(alpha = 0.85f), radius = 3.2.dp.toPx(), center = pt)
    }
}

