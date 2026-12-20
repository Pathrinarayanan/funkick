package com.funkick.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.funkick.app.core.model.Category
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val Cream = Color(0xFFFFF3E2)
private val Sun = Color(0xFFFFB067)
private val Night = Color(0xFF12131A)

/**
 * Original illustrated covers, one scene per category, varied by [seed].
 * Drawn in code so they are crisp at any size and work offline.
 */
@Composable
fun CoverArt(category: Category, seed: Int, modifier: Modifier = Modifier) {
    Canvas(modifier.clipToBounds()) {
        val r = Random(seed)
        val tone = category.tone
        val sky = when (category) {
            Category.MOVIES, Category.EVENTS -> listOf(Night, tone)
            Category.TRIPS -> listOf(tone, lerp(tone, Sun, 0.75f))
            else -> listOf(lerp(tone, Night, 0.2f), lerp(tone, Cream, 0.35f))
        }
        drawRect(Brush.verticalGradient(sky))
        when (category) {
            Category.TRIPS -> sea(r, tone)
            Category.CAFE -> cafe(r, tone)
            Category.SPORTS -> pitch(tone)
            Category.EVENTS -> stage(r, tone)
            Category.MOVIES -> cinema(r, tone)
            Category.EXPLORE -> city(r, tone)
        }
    }
}

private fun DrawScope.sun(x: Float, y: Float, radius: Float) {
    drawCircle(Sun.copy(alpha = 0.18f), radius * 1.9f, Offset(x, y))
    drawCircle(Sun.copy(alpha = 0.30f), radius * 1.4f, Offset(x, y))
    drawCircle(Color(0xFFFFD49A), radius, Offset(x, y))
}

private fun DrawScope.wave(y: Float, amp: Float, color: Color, shift: Float) {
    val w = size.width
    val path = Path().apply {
        moveTo(0f, y)
        var x = -shift
        while (x < w) {
            quadraticTo(x + w * 0.125f, y - amp, x + w * 0.25f, y)
            quadraticTo(x + w * 0.375f, y + amp, x + w * 0.5f, y)
            x += w * 0.5f
        }
        lineTo(w, size.height); lineTo(0f, size.height); close()
    }
    drawPath(path, color)
}

private fun DrawScope.sea(r: Random, tone: Color) {
    val w = size.width
    val h = size.height
    sun(w * (0.25f + r.nextFloat() * 0.5f), h * 0.52f, h * 0.17f)
    wave(h * 0.62f, h * 0.03f, lerp(tone, Cream, 0.2f), r.nextFloat() * w * 0.3f)
    wave(h * 0.72f, h * 0.045f, tone, r.nextFloat() * w * 0.3f)
    wave(h * 0.85f, h * 0.05f, lerp(tone, Night, 0.45f), r.nextFloat() * w * 0.3f)
    repeat(3) {
        val x = w * (0.1f + r.nextFloat() * 0.8f)
        val y = h * (0.12f + r.nextFloat() * 0.2f)
        val s = h * 0.035f
        drawArc(Cream, 200f, 140f, false, Offset(x - s, y), Size(s, s), style = Stroke(h * 0.008f, cap = StrokeCap.Round))
        drawArc(Cream, 200f, 140f, false, Offset(x, y), Size(s, s), style = Stroke(h * 0.008f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.cafe(r: Random, tone: Color) {
    val w = size.width
    val h = size.height
    sun(w * 0.78f, h * 0.24f, h * 0.11f)
    drawRect(lerp(tone, Night, 0.45f), Offset(0f, h * 0.76f), Size(w, h * 0.24f))
    val cups = listOf(0.3f to 1f, 0.58f to 0.82f)
    cups.forEach { (fx, s) ->
        val cw = h * 0.3f * s
        val ch = h * 0.26f * s
        val x = w * fx
        val top = h * 0.76f - ch
        drawArc(Cream, -90f, 180f, false, Offset(x + cw * 0.75f, top + ch * 0.15f), Size(cw * 0.45f, ch * 0.5f), style = Stroke(h * 0.025f))
        drawRoundRect(Cream, Offset(x, top), Size(cw, ch), CornerRadius(cw * 0.22f))
        drawOval(lerp(tone, Night, 0.3f), Offset(x + cw * 0.08f, top - ch * 0.06f), Size(cw * 0.84f, ch * 0.18f))
        repeat(2) { i ->
            val sx = x + cw * (0.32f + 0.34f * i)
            val steam = Path().apply {
                moveTo(sx, top - h * 0.05f)
                cubicTo(sx - h * 0.05f, top - h * 0.11f, sx + h * 0.05f, top - h * 0.15f, sx, top - h * 0.22f)
            }
            drawPath(steam, Cream.copy(alpha = 0.5f + r.nextFloat() * 0.3f), style = Stroke(h * 0.012f, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.pitch(tone: Color) {
    val w = size.width
    val h = size.height
    drawRect(lerp(tone, Night, 0.25f), Offset(0f, h * 0.45f), Size(w, h * 0.55f))
    repeat(6) { i -> if (i % 2 == 0) drawRect(Color.White.copy(alpha = 0.05f), Offset(w * i / 6f, h * 0.45f), Size(w / 6f, h * 0.55f)) }
    val line = Stroke(h * 0.01f)
    drawOval(Cream.copy(alpha = 0.7f), Offset(w * 0.32f, h * 0.58f), Size(w * 0.36f, h * 0.3f), style = line)
    drawLine(Cream.copy(alpha = 0.7f), Offset(w * 0.5f, h * 0.45f), Offset(w * 0.5f, h), h * 0.01f)
    val c = Offset(w * 0.5f, h * 0.55f)
    drawOval(Night.copy(alpha = 0.3f), Offset(c.x - h * 0.13f, h * 0.7f), Size(h * 0.26f, h * 0.05f))
    drawCircle(Cream, h * 0.14f, c)
    val pent = Path()
    for (i in 0..4) {
        val a = -PI / 2 + i * 2 * PI / 5
        val p = Offset(c.x + (cos(a) * h * 0.055f).toFloat(), c.y + (sin(a) * h * 0.055f).toFloat())
        if (i == 0) pent.moveTo(p.x, p.y) else pent.lineTo(p.x, p.y)
        drawLine(Night, p, Offset(c.x + (cos(a) * h * 0.14f).toFloat(), c.y + (sin(a) * h * 0.14f).toFloat()), h * 0.01f)
    }
    pent.close()
    drawPath(pent, Night)
    listOf(0.12f, 0.88f).forEach { fx ->
        drawLine(Cream.copy(alpha = 0.6f), Offset(w * fx, h * 0.45f), Offset(w * fx, h * 0.14f), h * 0.012f)
        sun(w * fx, h * 0.14f, h * 0.035f)
    }
}

private fun DrawScope.stage(r: Random, tone: Color) {
    val w = size.width
    val h = size.height
    listOf(0.2f, 0.5f, 0.8f).forEach { fx ->
        val beam = Path().apply {
            moveTo(w * fx, 0f); lineTo(w * fx - w * 0.16f, h * 0.82f); lineTo(w * fx + w * 0.16f, h * 0.82f); close()
        }
        drawPath(beam, Brush.verticalGradient(listOf(Cream.copy(alpha = 0.3f), Color.Transparent), 0f, h * 0.82f))
    }
    repeat(28) {
        drawCircle(Sun.copy(alpha = 0.4f + r.nextFloat() * 0.6f), h * (0.006f + r.nextFloat() * 0.01f), Offset(r.nextFloat() * w, r.nextFloat() * h * 0.5f))
    }
    drawRect(lerp(tone, Night, 0.6f), Offset(0f, h * 0.8f), Size(w, h * 0.2f))
    var x = 0f
    while (x < w) {
        val head = h * (0.05f + r.nextFloat() * 0.02f)
        drawCircle(Night, head, Offset(x, h * 0.86f))
        drawOval(Night, Offset(x - head * 1.6f, h * 0.89f), Size(head * 3.2f, h * 0.25f))
        x += head * 2.6f
    }
}

private fun DrawScope.cinema(r: Random, tone: Color) {
    val w = size.width
    val h = size.height
    drawRoundRect(Cream.copy(alpha = 0.16f), Offset(w * 0.11f, h * 0.1f), Size(w * 0.78f, h * 0.48f), CornerRadius(h * 0.04f))
    drawRoundRect(Brush.verticalGradient(listOf(Cream, Sun), h * 0.13f, h * 0.55f), Offset(w * 0.14f, h * 0.13f), Size(w * 0.72f, h * 0.42f), CornerRadius(h * 0.025f))
    val play = Path().apply { moveTo(w * 0.47f, h * 0.26f); lineTo(w * 0.47f, h * 0.42f); lineTo(w * 0.55f, h * 0.34f); close() }
    drawPath(play, tone)
    for (row in 0..1) {
        val y = h * (0.74f + row * 0.15f)
        val seat = h * 0.13f
        var x = -seat * (row * 0.5f)
        while (x < w) {
            drawRoundRect(lerp(tone, Night, 0.55f + row * 0.25f), Offset(x, y), Size(seat, h * 0.3f), CornerRadius(seat * 0.4f))
            if (r.nextFloat() > 0.6f) drawCircle(Night, seat * 0.28f, Offset(x + seat / 2, y))
            x += seat * 1.18f
        }
    }
}

private fun DrawScope.city(r: Random, tone: Color) {
    val w = size.width
    val h = size.height
    sun(w * (0.2f + r.nextFloat() * 0.6f), h * 0.3f, h * 0.12f)
    var x = 0f
    while (x < w) {
        val bw = h * (0.12f + r.nextFloat() * 0.12f)
        val bh = h * (0.14f + r.nextFloat() * 0.2f)
        drawRect(lerp(tone, Night, 0.25f), Offset(x, h * 0.8f - bh), Size(bw, bh))
        x += bw
    }
    // A stepped temple tower.
    val cx = w * (0.3f + r.nextFloat() * 0.4f)
    repeat(6) { i ->
        val tw = h * (0.42f - i * 0.055f)
        drawRect(lerp(tone, Cream, 0.15f + i * 0.04f), Offset(cx - tw / 2, h * (0.74f - i * 0.085f)), Size(tw, h * 0.07f))
    }
    drawCircle(Cream, h * 0.03f, Offset(cx, h * 0.29f))
    drawRect(lerp(tone, Night, 0.55f), Offset(0f, h * 0.8f), Size(w, h * 0.2f))
    repeat(7) {
        val px = r.nextFloat() * w
        drawCircle(lerp(Color(0xFF2F6B4F), Night, 0.3f), h * 0.07f, Offset(px, h * 0.8f))
    }
}
