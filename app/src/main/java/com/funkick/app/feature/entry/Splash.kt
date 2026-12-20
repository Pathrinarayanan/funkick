package com.funkick.app.feature.entry

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.funkick.app.core.designsystem.KickMark
import com.funkick.app.core.designsystem.Motion
import com.funkick.app.core.designsystem.reducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Brand reveal: the mark draws itself, the ball pops, then the name and promise arrive. */
@Composable
fun SplashOverlay(onDone: () -> Unit) {
    val draw = remember { Animatable(0f) }
    val ball = remember { Animatable(0f) }
    val letters = remember { Animatable(0f) }
    val words = remember { Animatable(0f) }
    val reduced = reducedMotion()
    LaunchedEffect(Unit) {
        if (reduced) {
            listOf(draw, ball).forEach { it.snapTo(1f) }
            letters.snapTo(7f); words.snapTo(3f)
            delay(600)
        } else {
            draw.animateTo(1f, tween(650, easing = Motion.EaseOut))
            launch { ball.animateTo(1f, Motion.kick()) }
            letters.animateTo(7f, tween(420))
            words.animateTo(3f, tween(650))
            delay(450)
        }
        onDone()
    }
    Column(
        Modifier.fillMaxSize().background(Color(0xFF0E0F12)).pointerInput(Unit) {},
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KickMark(size = 120.dp, draw = draw.value, ball = ball.value, stroke = Color(0xFFF7F4EE), accent = Color(0xFFFF5A1F))
        Spacer(Modifier.height(20.dp))
        Row {
            "funkick".forEachIndexed { i, ch ->
                val p = (letters.value - i).coerceIn(0f, 1f)
                Text(
                    ch.toString(), style = MaterialTheme.typography.displayLarge, color = Color(0xFFF7F4EE),
                    modifier = Modifier.graphicsLayer { alpha = p; translationY = (1f - p) * 30f },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row {
            listOf("Find people.", "Make plans.", "Go places.").forEachIndexed { i, phrase ->
                val p = (words.value - i).coerceIn(0f, 1f)
                Text(
                    "$phrase ", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFA19D95),
                    modifier = Modifier.graphicsLayer { alpha = p; translationY = (1f - p) * 20f },
                )
            }
        }
    }
}
