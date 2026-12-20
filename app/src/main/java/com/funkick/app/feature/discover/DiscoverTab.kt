package com.funkick.app.feature.discover

import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.DateFilter
import com.funkick.app.core.domain.Filters
import com.funkick.app.core.domain.SortBy
import com.funkick.app.core.model.Category
import com.funkick.app.core.model.JoinMode
import com.funkick.app.core.model.Plan
import com.funkick.app.core.ui.*
import com.funkick.app.feature.account.NotificationsViewModel
import com.funkick.app.feature.entry.BottomBarSpace
import com.funkick.app.navigation.NavActions
import com.funkick.app.navigation.sharedKick
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DiscoverTab(nav: NavActions, vm: DiscoverViewModel = hiltViewModel(), inbox: NotificationsViewModel = hiltViewModel()) {
    val notices by inbox.notices.collectAsStateWithLifecycle(emptyList())
    val state by vm.state.collectAsStateWithLifecycle()
    var filtering by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val data = state.data

    val nearEnd by remember { derivedStateOf { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index.let { it != null && it >= list.layoutInfo.totalItemsCount - 2 } } }
    LaunchedEffect(nearEnd, state.pageSize, state.load) { if (nearEnd && state.load == LoadState.READY) vm.loadMore() }

    PullToRefreshBox(
        isRefreshing = state.load == LoadState.REFRESHING,
        onRefresh = { vm.load() },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = BottomBarSpace), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item(key = "poster") {
                val ready = state.load != LoadState.LOADING && state.load != LoadState.ERROR
                if (ready && state.weekend.isNotEmpty() && !state.showMap) PosterPager(
                    state.weekend, data, data.me.area, notices.count { !it.read },
                    onOpen = { nav.plan(it.id, "hero") }, onSearch = nav::search, onNotifications = nav::notifications,
                ) else Column(Modifier.statusBarsPadding()) {
                    Header(data.me.name, data.me.area, notices.count { !it.read }, nav)
                    Spacer(Modifier.height(16.dp))
                    SearchPill(nav::search)
                }
            }
            stickyHeader(key = "chips") {
                val pinned by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
                Column(Modifier.background(FK.colors.sand.copy(alpha = 0.97f)).then(if (pinned) Modifier.statusBarsPadding() else Modifier).padding(vertical = 8.dp)) {
                    CategoryBar(state.filters.category) { vm.filter(state.filters.copy(category = it)) }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        AnimatedContent(state.plans.size, label = "count", modifier = Modifier.weight(1f)) {
                            Text(if (it == 1) "1 plan" else "$it plans", style = MaterialTheme.typography.titleMedium)
                        }
                        TextButton({ val s = SortBy.entries; vm.filter(state.filters.copy(sort = s[(state.filters.sort.ordinal + 1) % s.size])) }) {
                            Text(state.filters.sort.label, color = FK.colors.ink)
                        }
                        IconButton({ filtering = true }) {
                            BadgedBox(badge = { if (state.filters.activeCount > 0) Badge(containerColor = FK.colors.kick) { Text("${state.filters.activeCount}") } }) {
                                Icon(Icons.Rounded.Tune, "Filters")
                            }
                        }
                        IconButton(vm::toggleMap) {
                            Icon(if (state.showMap) Icons.AutoMirrored.Rounded.FormatListBulleted else Icons.Rounded.Map, if (state.showMap) "Show list" else "Show map")
                        }
                    }
                }
            }
            when {
                state.load == LoadState.LOADING -> items(3, key = { "skeleton$it" }) {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Skeleton(Modifier.fillMaxWidth().height(168.dp))
                        Skeleton(Modifier.fillMaxWidth(0.7f).height(20.dp), 8.dp)
                        Skeleton(Modifier.fillMaxWidth(0.45f).height(14.dp), 8.dp)
                    }
                }
                state.load == LoadState.ERROR -> item(key = "error") {
                    EmptyState("We couldn't load plans", "Check your connection and try again.", action = "Retry", onAction = { vm.load(LoadState.LOADING) })
                }
                state.showMap -> item(key = "map") {
                    PlansMap(state.plans, { nav.plan(it.id, "map") }, Modifier.padding(horizontal = 16.dp).fillParentMaxHeight(0.72f).fillMaxWidth())
                }
                state.plans.isEmpty() -> item(key = "empty") {
                    EmptyState(
                        "Nothing matches yet", "Loosen a filter, or be the one who kicks it off.",
                        action = "Clear filters", onAction = { vm.filter(Filters()) },
                    )
                }
                else -> {
                    itemsIndexed(state.plans.take(state.pageSize), key = { _, p -> p.id }) { i, plan ->
                        PlanCard(
                            plan, data, "feed", { nav.plan(plan.id, "feed") }, { vm.toggleSave(plan.id) },
                            Modifier.animateItem().padding(horizontal = 20.dp).enter(i % 6),
                        )
                    }
                    if (state.hasMore) item(key = "more") { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(120.dp)) }
                }
            }
        }
    }
    if (filtering) FilterSheet(state.filters, vm, onDismiss = { filtering = false })
}

@Composable
private fun Header(name: String, area: String, unread: Int, nav: NavActions) {
    val greeting = when (LocalTime.now().hour) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp).enter(0, 12), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Place, null, Modifier.size(15.dp), tint = FK.colors.lagoon)
                Text(" $area, Chennai", style = MaterialTheme.typography.labelMedium, color = FK.colors.stone)
            }
            Text("$greeting,\n${name.substringBefore(' ')}", style = MaterialTheme.typography.displaySmall)
        }
        IconButton(nav::notifications) {
            BadgedBox(badge = { if (unread > 0) Badge(containerColor = FK.colors.kick) { Text("$unread") } }) {
                Icon(Icons.Rounded.NotificationsNone, "Notifications", Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(54.dp).kickClick(label = "Search plans", onClick = onClick)
            .background(FK.colors.surface, CircleShape).sharedKick("search").padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = FK.colors.stone)
        Spacer(Modifier.width(10.dp))
        Text("Beaches, turf, cafes...", style = MaterialTheme.typography.bodyLarge, color = FK.colors.stone)
    }
}

/** Category chips with one pill that slides between them. */
@Composable
private fun CategoryBar(selected: Category?, onSelect: (Category?) -> Unit) {
    val options = listOf<Category?>(null) + Category.entries
    val bounds = remember { mutableStateMapOf<Int, Pair<Dp, Dp>>() }
    val density = LocalDensity.current
    val index = options.indexOf(selected)
    val x by animateDpAsState(bounds[index]?.first ?: 0.dp, Motion.kick(), label = "x")
    val width by animateDpAsState(bounds[index]?.second ?: 0.dp, Motion.settle(), label = "w")
    Box(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Box(Modifier.offset(x = x).size(width.coerceAtLeast(0.dp), 40.dp).align(Alignment.CenterStart).background(FK.colors.ink, CircleShape))
        Row {
            options.forEachIndexed { i, option ->
                val on = i == index
                Box(
                    Modifier
                        .onGloballyPositioned { bounds[i] = with(density) { it.positionInParent().x.toDp() to it.size.width.toDp() } }
                        .height(48.dp).clip(CircleShape).kickClick { onSelect(option) }
                        .semantics { this.selected = on }.padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(option?.label ?: "All", style = MaterialTheme.typography.labelLarge, color = if (on) FK.colors.onInk else FK.colors.stone)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(filters: Filters, vm: DiscoverViewModel, onDismiss: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    FKSheet(onDismiss) {
        Text("Filters", style = MaterialTheme.typography.headlineSmall)
        @Composable
        fun <T> group(title: String, options: List<Pair<String, T>>, current: T, pick: (T) -> Unit) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (label, value) ->
                    FilterChip(
                        current == value, { pick(value) }, { Text(label) }, shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FK.colors.ink, selectedLabelColor = FK.colors.onInk),
                    )
                }
            }
        }
        group("When", DateFilter.entries.map { it.label to it }, filters.date) { vm.filter(filters.copy(date = it)) }
        group<Int?>("Distance", listOf("Anywhere" to null, "Within 5 km" to 5, "Within 15 km" to 15, "Within 60 km" to 60), filters.maxKm) { vm.filter(filters.copy(maxKm = it)) }
        group<JoinMode?>("Joining", listOf("Any" to null, "Open" to JoinMode.OPEN, "Host approval" to JoinMode.APPROVAL), filters.joinMode) { vm.filter(filters.copy(joinMode = it)) }
        @Composable
        fun toggle(label: String, on: Boolean, change: (Boolean) -> Unit) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f))
                Switch(on, change)
            }
        }
        toggle("Free plans only", filters.freeOnly) { vm.filter(filters.copy(freeOnly = it)) }
        toggle("Women-only plans", filters.womenOnly) { vm.filter(filters.copy(womenOnly = it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FKButton("Clear", { vm.filter(Filters(category = filters.category)) }, kind = ButtonKind.OUTLINE)
            FKButton(if (state.plans.size == 1) "Show 1 plan" else "Show ${state.plans.size} plans", onDismiss, Modifier.weight(1f))
        }
    }
}
