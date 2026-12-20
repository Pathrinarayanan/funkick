package com.funkick.app.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max

/** Call with the tap position (root coordinates) and the change to apply. */
val LocalThemeReveal = compositionLocalOf<(Offset, () -> Unit) -> Unit> { { _, change -> change() } }

/** Snapshots the old theme and opens a growing circle onto the new one. */
@Composable
fun ThemeReveal(content: @Composable () -> Unit) {
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var capture by remember { mutableStateOf(false) }
    var old by remember { mutableStateOf<ImageBitmap?>(null) }
    var centre by remember { mutableStateOf(Offset.Zero) }
    val radius = remember { Animatable(0f) }
    var size by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    val reveal: (Offset, () -> Unit) -> Unit = { at, change ->
        if (old == null && !capture) scope.launch {
            capture = true
            withFrameNanos { }
            withFrameNanos { }
            val shot = runCatching { layer.toImageBitmap() }.getOrNull()
            capture = false
            centre = at
            radius.snapTo(0f)
            old = shot
            change()
            val far = hypot(max(at.x, size.width - at.x), max(at.y, size.height - at.y))
            radius.animateTo(far, tween(600))
            old = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().drawWithContent {
                size = this.size
                if (capture) {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                } else drawContent()
            },
        ) { CompositionLocalProvider(LocalThemeReveal provides reveal, content = content) }
        old?.let { shot ->
            Canvas(Modifier.fillMaxSize()) {
                val hole = Path().apply { addOval(Rect(centre, radius.value)) }
                clipPath(hole, ClipOp.Difference) { drawImage(shot) }
            }
        }
    }
}
