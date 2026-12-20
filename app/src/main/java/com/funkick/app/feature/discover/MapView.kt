package com.funkick.app.feature.discover

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.funkick.app.core.ui.PlanCover
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.model.Plan
import com.funkick.app.core.model.Venue
import com.funkick.app.core.ui.FKCard
import com.funkick.app.core.ui.Tag
import com.funkick.app.core.ui.friendly
import kotlinx.coroutines.delay

/** Stylised Chennai coast. A Google Maps view can replace this without touching callers. */
@Composable
fun MapCanvas(modifier: Modifier = Modifier) {
    val dark = FK.colors.isDark
    val land = if (dark) androidx.compose.ui.graphics.Color(0xFF1B1E24) else androidx.compose.ui.graphics.Color(0xFFECE7DC)
    val sea = FK.colors.lagoon.copy(alpha = if (dark) 0.22f else 0.20f)
    val road = if (dark) androidx.compose.ui.graphics.Color(0xFF2E323B) else androidx.compose.ui.graphics.Color.White
    val park = androidx.compose.ui.graphics.Color(0xFF2F6B4F).copy(alpha = 0.2f)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(land)
        val coast = Path().apply {
            moveTo(w * 0.78f, 0f)
            cubicTo(w * 0.96f, h * 0.3f, w * 0.78f, h * 0.6f, w * 0.90f, h)
            lineTo(w, h); lineTo(w, 0f); close()
        }
        drawPath(coast, sea)
        drawCircle(park, w * 0.11f, Offset(w * 0.40f, h * 0.58f))
        drawCircle(park, w * 0.06f, Offset(w * 0.54f, h * 0.45f))
        fun street(vararg p: Float, width: Float = 5f) {
            val path = Path().apply {
                moveTo(w * p[0], h * p[1])
                var i = 2
                while (i + 1 < p.size) { lineTo(w * p[i], h * p[i + 1]); i += 2 }
            }
            drawPath(path, road, style = Stroke(width.dp.toPx(), cap = StrokeCap.Round))
        }
        street(0f, 0.28f, 0.3f, 0.30f, 0.62f, 0.36f, 0.82f, 0.40f, width = 7f)
        street(0f, 0.62f, 0.34f, 0.56f, 0.56f, 0.46f, 0.84f, 0.46f)
        street(0.66f, 0f, 0.62f, 0.32f, 0.70f, 0.62f, 0.80f, 0.84f, 0.78f, 1f, width = 7f)
        street(0.2f, 0f, 0.3f, 0.3f, 0.46f, 0.72f, 0.40f, 1f)
        street(0f, 0.86f, 0.46f, 0.72f, 0.78f, 0.66f, width = 4f)
    }
}

@Composable
fun PlansMap(plans: List<Plan>, onOpen: (Plan) -> Unit, modifier: Modifier = Modifier) {
    val spots: List<Pair<Venue, List<Plan>>> = plans.groupBy { it.venue }.toList()
    var selected by remember { mutableStateOf<Venue?>(null) }
    BoxWithConstraints(modifier.clip(MaterialTheme.shapes.extraLarge)) {
        MapCanvas(Modifier.matchParentSize())
        spots.forEachIndexed { i, (venue, here) ->
            key(venue.name) {
                val drop = remember { Animatable(0f) }
                LaunchedEffect(Unit) { delay(60L * i); drop.animateTo(1f, Motion.kick()) }
                val on = selected == venue
                Box(
                    Modifier
                        .offset(maxWidth * venue.x - 24.dp, maxHeight * venue.y - 44.dp)
                        .graphicsLayer {
                            alpha = drop.value.coerceIn(0f, 1f)
                            translationY = (1f - drop.value) * -60.dp.toPx()
                            val s = if (on) 1.3f else 1f
                            scaleX = s; scaleY = s
                        }
                        .size(48.dp)
                        .kickClick { selected = if (on) null else venue },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.LocationOn, "${venue.name}, ${here.size} plans", Modifier.size(44.dp), tint = if (on) FK.colors.ink else here.first().category.tone.let { if (FK.colors.isDark) FK.colors.kick else it })
                }
            }
        }
        AnimatedContent(
            selected, Modifier.align(Alignment.BottomCenter).padding(12.dp),
            transitionSpec = { (slideInVertically(Motion.settle()) { it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut()) },
            label = "preview",
        ) { venue ->
            val here = plans.filter { it.venue == venue }
            if (venue == null || here.isEmpty()) Tag("Tap a pin to preview · ${plans.size} plans", solid = true)
            else LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(here, key = { it.id }) { plan ->
                    FKCard(Modifier.width(280.dp), onClick = { onOpen(plan) }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            PlanCover(plan, Modifier.size(64.dp).clip(MaterialTheme.shapes.small))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(plan.start.friendly(), style = MaterialTheme.typography.labelMedium, color = FK.colors.kick)
                                Text(plan.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                                Text(venue.name, style = MaterialTheme.typography.bodySmall, color = FK.colors.stone, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
