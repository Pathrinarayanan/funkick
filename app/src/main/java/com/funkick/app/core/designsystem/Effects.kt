package com.funkick.app.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Piece(val angle: Float, val speed: Float, val size: Float, val spin: Float, val color: Color)

/** A one-shot burst from the lower centre. Change [trigger] to a new positive value to play. */
@Composable
fun Confetti(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger <= 0 || reducedMotion()) return
    val colors = listOf(FK.colors.kick, FK.colors.lagoon, FK.colors.gold, FK.colors.ink, Color(0xFFFFB067))
    val pieces = remember(trigger) {
        val r = Random(trigger)
        List(110) {
            Piece(
                angle = (-90f + (r.nextFloat() - 0.5f) * 130f) * (Math.PI.toFloat() / 180f),
                speed = 0.55f + r.nextFloat() * 0.8f,
                size = 5f + r.nextFloat() * 7f,
                spin = (r.nextFloat() - 0.5f) * 900f,
                color = colors[r.nextInt(colors.size)],
            )
        }
    }
    val t = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) { t.animateTo(1f, tween(1700, easing = LinearEasing)) }
    if (t.value >= 1f) return
    Canvas(modifier) {
        val p = t.value
        val origin = Offset(size.width / 2, size.height * 0.82f)
        pieces.forEach {
            val travel = it.speed * size.height * p * (1f - p * 0.35f)
            val x = origin.x + cos(it.angle) * travel
            val y = origin.y + sin(it.angle) * travel + size.height * 0.7f * p * p
            val s = it.size.dp.toPx()
            rotate(it.spin * p, Offset(x, y)) {
                drawRect(it.color.copy(alpha = ((1f - p) * 2f).coerceAtMost(1f)), Offset(x - s / 2, y - s / 4), Size(s, s / 2))
            }
        }
    }
}
