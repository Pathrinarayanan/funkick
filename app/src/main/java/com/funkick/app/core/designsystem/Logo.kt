package com.funkick.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The FunKick mark: a "K" whose lower leg swings out like a kick, with a ball at the end of the arc.
 * [draw] 0..1 animates the strokes, [ball] 0..1 pops the ball in.
 */
@Composable
fun KickMark(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    draw: Float = 1f,
    ball: Float = 1f,
    stroke: Color = FK.colors.ink,
    accent: Color = FK.colors.kick,
) {
    Canvas(modifier.size(size).semantics { contentDescription = "FunKick" }) {
        val u = this.size.width / 100f
        val style = Stroke(13f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun part(path: Path, from: Float, to: Float, color: Color) {
            val p = ((draw - from) / (to - from)).coerceIn(0f, 1f)
            if (p <= 0f) return
            val measure = PathMeasure().apply { setPath(path, false) }
            val out = Path()
            measure.getSegment(0f, measure.length * p, out, true)
            drawPath(out, color, style = style)
        }
        val stem = Path().apply { moveTo(24f * u, 14f * u); lineTo(24f * u, 86f * u) }
        val arm = Path().apply { moveTo(66f * u, 16f * u); lineTo(28f * u, 52f * u) }
        val leg = Path().apply { moveTo(40f * u, 46f * u); quadraticTo(56f * u, 86f * u, 82f * u, 74f * u) }
        part(stem, 0f, 0.4f, stroke)
        part(arm, 0.3f, 0.65f, stroke)
        part(leg, 0.55f, 1f, accent)
        if (ball > 0f) drawCircle(accent, 9f * u * ball, Offset(84f * u, 36f * u))
    }
}

@Composable
fun Wordmark(modifier: Modifier = Modifier, color: Color = FK.colors.ink) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        KickMark(size = 28.dp, stroke = color)
        Spacer(Modifier.width(6.dp))
        Text("funkick", style = MaterialTheme.typography.headlineSmall, color = color)
    }
}
