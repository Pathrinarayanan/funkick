package com.funkick.app.feature.plans

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.model.*
import com.funkick.app.core.ui.*
import com.funkick.app.feature.entry.BottomBarSpace
import com.funkick.app.navigation.NavActions
import java.time.LocalDateTime

private enum class PlanFilter(val label: String, val empty: String) {
    UPCOMING("Upcoming", "Join a plan and it lands here."),
    HOSTING("Hosting", "Kick off your first plan with the + button."),
    REQUESTS("Requests", "Requests and waitlists you're on show up here."),
    SAVED("Saved", "Tap the bookmark on any plan to keep it."),
    PAST("Past", "Your finished plans will collect here."),
}

private fun plansFor(data: AppData, filter: PlanFilter, now: LocalDateTime): List<Plan> {
    val me = data.meId
    val visible = PlanRules.visiblePlans(data)
    fun live(p: Plan) = p.status == PlanStatus.PUBLISHED && !PlanRules.isOver(p, now)
    return when (filter) {
        PlanFilter.UPCOMING -> visible.filter { me in it.memberIds && live(it) }
        PlanFilter.HOSTING -> visible.filter { it.hostId == me && live(it) }
        PlanFilter.REQUESTS -> visible.filter { p ->
            live(p) && (me in p.waitlistIds || data.requests.any { it.planId == p.id && it.userId == me && it.status == RequestStatus.PENDING })
        }
        PlanFilter.SAVED -> visible.filter { it.id in data.savedIds }
        PlanFilter.PAST -> visible.filter { me in it.memberIds && !live(it) }
    }.sortedBy { if (filter == PlanFilter.PAST) -it.start.toEpochSecond(java.time.ZoneOffset.UTC) else it.start.toEpochSecond(java.time.ZoneOffset.UTC) }
}

@Composable
fun PlansTab(nav: NavActions, vm: PlanActionsViewModel = hiltViewModel()) {
    val data by vm.data.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(PlanFilter.UPCOMING) }
    val now = LocalDateTime.now()
    val pending = PlanRules.pendingForMe(data)

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Your plans", Modifier.padding(20.dp), style = MaterialTheme.typography.displaySmall)
        ScrollableTabRow(
            filter.ordinal, containerColor = FK.colors.sand, contentColor = FK.colors.ink, edgePadding = 12.dp, divider = {},
        ) {
            PlanFilter.entries.forEach {
                val count = plansFor(data, it, now).size
                Tab(filter == it, { filter = it }, text = { Text(if (count > 0) "${it.label} $count" else it.label) })
            }
        }
        AnimatedContent(
            filter,
            transitionSpec = {
                val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(Motion.settle()) { it * dir / 4 } + fadeIn()) togetherWith fadeOut()
            },
            label = "plans",
        ) { current ->
            val plans = plansFor(data, current, now)
            LazyColumn(
                Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, BottomBarSpace),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (plans.isEmpty()) item { EmptyState("Nothing here yet", current.empty) }
                items(plans, key = { it.id }) { plan ->
                    val asking = pending.count { it.planId == plan.id }
                    PlanRow(plan, data, current, asking, Modifier.animateItem().enter(plans.indexOf(plan)), nav)
                }
            }
        }
    }
}

@Composable
private fun PlanRow(plan: Plan, data: AppData, filter: PlanFilter, asking: Int, modifier: Modifier, nav: NavActions) {
    val now = LocalDateTime.now()
    val reviewed = plan.memberIds.filter { it != data.meId && it !in data.blockedIds }
        .all { other -> data.reviews.any { it.planId == plan.id && it.fromId == data.meId && it.toId == other } }
    FKCard(modifier.fillMaxWidth(), onClick = { nav.plan(plan.id) }) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PlanCover(plan, Modifier.size(84.dp).clip(MaterialTheme.shapes.small))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(plan.start.friendly(), style = MaterialTheme.typography.labelMedium, color = FK.colors.kick)
                Text(plan.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                when {
                    plan.status == PlanStatus.CANCELLED -> Tag("Cancelled", color = FK.colors.danger)
                    PlanRules.isLive(plan, now) -> Tag("Live now", color = FK.colors.success)
                    PlanRules.checkInOpen(plan, now) && data.meId in plan.memberIds -> Tag("Check in open", color = FK.colors.kick)
                    filter == PlanFilter.REQUESTS -> Tag(if (data.meId in plan.waitlistIds) "On waitlist" else "Waiting for host", color = FK.colors.gold)
                    else -> Text("${plan.venue.area} · ${plan.memberIds.size}/${plan.capacity} going", style = MaterialTheme.typography.bodySmall, color = FK.colors.stone)
                }
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = FK.colors.stone)
        }
        if (asking > 0 && (filter == PlanFilter.HOSTING || filter == PlanFilter.UPCOMING)) {
            FKButton("$asking waiting for approval", { nav.manage(plan.id) }, Modifier.fillMaxWidth().padding(12.dp), ButtonKind.INK)
        }
        if (filter == PlanFilter.PAST && plan.status != PlanStatus.CANCELLED) {
            FKButton(
                if (reviewed) "Reviews sent" else "Rate your crew", { nav.review(plan.id) },
                Modifier.fillMaxWidth().padding(12.dp), ButtonKind.OUTLINE, enabled = !reviewed,
            )
        }
    }
}
