package com.funkick.app.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.model.AppData
import com.funkick.app.core.model.Plan
import com.funkick.app.navigation.sharedKick
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/** Bookmark that pops and throws a ring of particles when saved. */
@Composable
fun SaveButton(saved: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val scale = remember { Animatable(1f) }
    val burst = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val kick = FK.colors.kick
    Box(modifier.background(FK.colors.surface.copy(alpha = 0.94f), CircleShape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(48.dp)) {
            val p = burst.value
            if (p < 1f) repeat(8) { i ->
                val a = i * Math.PI.toFloat() / 4
                val r = size.width * (0.25f + 0.4f * p)
                drawCircle(kick.copy(alpha = 1f - p), 2.5.dp.toPx() * (1f - p), Offset(center.x + cos(a) * r, center.y + sin(a) * r))
            }
        }
        IconButton({
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (!saved) scope.launch { burst.snapTo(0f); burst.animateTo(1f, tween(500)) }
            scope.launch { scale.snapTo(0.6f); scale.animateTo(1f, Motion.kick()) }
            onToggle()
        }) {
            Icon(
                if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                if (saved) "Remove from saved" else "Save plan",
                Modifier.size((22 * scale.value).dp),
                tint = if (saved) kick else FK.colors.ink,
            )
        }
    }
}

@Composable
fun PlanCard(
    plan: Plan,
    data: AppData,
    from: String,
    onClick: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    coverHeight: Dp = 210.dp,
) {
    val host = data.users.getValue(plan.hostId)
    FKCard(modifier.fillMaxWidth(), onClick = onClick) {
        Box(Modifier.fillMaxWidth().height(coverHeight)) {
            PlanCover(plan, Modifier.matchParentSize().sharedKick("cover-$from-${plan.id}"))
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tag(plan.category.label, solid = true)
                if (plan.womenOnly) Tag("Women only", solid = true, icon = Icons.Rounded.Female)
                if (data.meId in plan.memberIds) Tag("You're in", solid = true)
            }
            SaveButton(plan.id in data.savedIds, onSave, Modifier.align(Alignment.TopEnd).padding(6.dp))
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(plan.start.friendly(), style = MaterialTheme.typography.labelMedium, color = FK.colors.kick)
            Text(plan.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.sharedKick("title-$from-${plan.id}"))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Place, null, Modifier.size(16.dp), tint = FK.colors.lagoon)
                Spacer(Modifier.width(4.dp))
                Text(
                    "${plan.venue.name} · ${plan.venue.distanceKm} km", style = MaterialTheme.typography.bodySmall,
                    color = FK.colors.stone, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarStack(plan.memberIds.map { data.users.getValue(it) }, size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (host.id == data.meId) "Hosted by you" else host.name, style = MaterialTheme.typography.labelMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false),
                        )
                        if (host.verified) { Spacer(Modifier.width(3.dp)); VerifiedMark(14.dp) }
                    }
                    Text("${plan.spotsLabel} · ${plan.costLabel}", style = MaterialTheme.typography.labelSmall, color = if (plan.spotsLeft <= 2) FK.colors.gold else FK.colors.stone)
                }
            }
        }
    }
}
