package com.funkick.app.feature.discover

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.model.AppData
import com.funkick.app.core.model.Plan
import com.funkick.app.core.ui.*
import com.funkick.app.navigation.sharedKick
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

/** Full-bleed posters for the weekend. The photo drifts, and the page takes on its colour. */
@Composable
fun PosterPager(
    plans: List<Plan>, data: AppData, area: String, unread: Int,
    onOpen: (Plan) -> Unit, onSearch: () -> Unit, onNotifications: () -> Unit,
) {
    val pager = rememberPagerState { plans.size }
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    val current = plans[pager.currentPage.coerceIn(0, plans.lastIndex)]
    val ambient by animateColorAsState(ambientColor(current), tween(700), label = "ambient")
    LaunchedEffect(dragged, plans.size) {
        while (!dragged && plans.size > 1) {
            delay(4200)
            pager.animateScrollToPage((pager.currentPage + 1) % plans.size, animationSpec = spring(0.9f, 120f))
        }
    }
    val zoom by rememberInfiniteTransition("kenburns").animateFloat(
        1.02f, 1.14f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "zoom",
    )
    val still = reducedMotion()

    Column(Modifier.background(Brush.verticalGradient(listOf(ambient.copy(alpha = 0.75f), ambient.copy(alpha = 0.3f), FK.colors.sand)))) {
        Row(Modifier.statusBarsPadding().padding(start = 22.dp, end = 10.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Place, null, Modifier.size(14.dp), tint = Color.White.copy(alpha = 0.8f))
                    Text(" $area, Chennai", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                }
                Text("This weekend", style = MaterialTheme.typography.displayMedium, color = Color.White)
            }
            IconButton(onSearch) { Icon(Icons.Rounded.Search, "Search plans", Modifier.size(28.dp), tint = Color.White) }
            IconButton(onNotifications) {
                BadgedBox(badge = { if (unread > 0) Badge(containerColor = FK.colors.kick) { Text("$unread") } }) {
                    Icon(Icons.Rounded.NotificationsNone, "Notifications", Modifier.size(28.dp), tint = Color.White)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        HorizontalPager(pager, contentPadding = PaddingValues(horizontal = 26.dp), pageSpacing = 12.dp, pageSize = PageSize.Fill) { index ->
            val plan = plans[index]
            fun offset() = (pager.currentPage - index) + pager.currentPageOffsetFraction
            Box(
                Modifier.fillMaxWidth().height(500.dp)
                    .graphicsLayer {
                        val away = offset().absoluteValue.coerceAtMost(1f)
                        scaleX = 1f - away * 0.08f; scaleY = 1f - away * 0.08f
                        rotationY = offset().coerceIn(-1f, 1f) * 14f
                    }
                    .kickClick(label = plan.title) { onOpen(plan) }
                    .clip(MaterialTheme.shapes.extraLarge),
            ) {
                Box(Modifier.matchParentSize().sharedKick("cover-hero-${plan.id}")) {
                    PlanCover(plan, Modifier.matchParentSize().graphicsLayer {
                        val z = if (still) 1.05f else zoom
                        scaleX = z; scaleY = z
                        translationX = offset() * size.width * 0.18f
                    })
                }
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color(0x55000000), 0.3f to Color.Transparent, 1f to Color(0xF2000000))))
                Tag(plan.category.label, Modifier.padding(18.dp), solid = true)
                Column(
                    Modifier.align(Alignment.BottomStart).padding(22.dp).graphicsLayer {
                        translationX = offset() * -size.width * 0.5f
                        alpha = 1f - offset().absoluteValue.coerceAtMost(1f)
                    },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(plan.start.friendly().uppercase(), style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp, color = Color(0xFFFFB067))
                    Text(plan.title, style = MaterialTheme.typography.displayMedium, color = Color.White, maxLines = 3, modifier = Modifier.sharedKick("title-hero-${plan.id}"))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarStack(plan.memberIds.map { data.users.getValue(it) }, size = 34.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("${plan.venue.area}\n${plan.spotsLabel}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }
        Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(plans.size) { i ->
                val width by animateDpAsState(if (i == pager.currentPage) 26.dp else 7.dp, Motion.kick(), label = "dot")
                Box(Modifier.size(width.coerceAtLeast(0.dp), 7.dp).background(if (i == pager.currentPage) FK.colors.kick else FK.colors.line, CircleShape))
            }
        }
    }
}
