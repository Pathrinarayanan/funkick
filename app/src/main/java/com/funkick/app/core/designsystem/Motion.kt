package com.funkick.app.core.designsystem

import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** One rhythm for the whole app. */
object Motion {
    const val QUICK = 150
    const val STANDARD = 280
    const val EMPHASIZED = 450
    val EaseOut = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

    /** "The Kick": quick start, small overshoot, settle. */
    fun <T> kick(): SpringSpec<T> = spring(dampingRatio = 0.62f, stiffness = 420f)
    fun <T> settle(): SpringSpec<T> = spring(dampingRatio = 0.85f, stiffness = 380f)
}

/** True when the user has turned system animations off. */
@Composable
fun reducedMotion(): Boolean {
    val context = LocalContext.current
    return remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** Click with the brand press feedback: scale to 0.97 on the Kick spring plus a light haptic. */
fun Modifier.kickClick(enabled: Boolean = true, label: String? = null, haptic: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, Motion.kick(), label = "press")
    val feedback = LocalHapticFeedback.current
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(source, indication = androidx.compose.material3.ripple(), enabled = enabled, onClickLabel = label, role = Role.Button) {
            if (haptic) feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/** Staggered fade-and-rise entrance. Plays once per composition key. */
fun Modifier.enter(index: Int = 0, distance: Int = 24): Modifier = composed {
    var shown by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!shown) {
            delay(index.coerceAtMost(8) * 55L)
            progress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 260f))
            shown = true
        }
    }
    graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * distance.dp.toPx()
    }
}

fun Modifier.shimmer(base: Color, highlight: Color): Modifier = composed {
    val t by rememberInfiniteTransition("shimmer").animateFloat(
        -1f, 2f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "sweep",
    )
    drawWithContent {
        drawRect(base)
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, highlight, Color.Transparent),
                start = Offset(size.width * (t - 0.6f), 0f), end = Offset(size.width * t, size.height),
            )
        )
    }
}

/** Horizontal shake, used for wrong input. Increment [trigger] to play. */
fun Modifier.shake(trigger: Int): Modifier = composed {
    val x = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            x.animateTo(0f, keyframes { durationMillis = 420; -18f at 60; 16f at 140; -10f at 220; 6f at 300 })
        }
    }
    offset { IntOffset(x.value.dp.roundToPx(), 0) }
}

/** Gentle up-and-down float for illustrations. */
fun Modifier.floating(): Modifier = composed {
    if (reducedMotion()) return@composed this
    val y by rememberInfiniteTransition("float").animateFloat(
        -6f, 6f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y",
    )
    graphicsLayer { translationY = y.dp.toPx() }
}
