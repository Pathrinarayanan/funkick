package com.funkick.app.feature.entry

import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.ui.PlanActionsViewModel
import com.funkick.app.feature.chat.ChatsTab
import com.funkick.app.feature.discover.DiscoverTab
import com.funkick.app.feature.plans.PlansTab
import com.funkick.app.feature.profile.ProfileTab
import com.funkick.app.navigation.NavActions

private enum class HomeTab(val label: String, val on: ImageVector, val off: ImageVector) {
    DISCOVER("Discover", Icons.Rounded.Explore, Icons.Outlined.Explore),
    PLANS("Plans", Icons.Rounded.Event, Icons.Outlined.Event),
    CHATS("Chats", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline),
}

/** Height the tab content must leave clear for the floating bar. */
val BottomBarSpace = 110.dp

@Composable
fun HomeScreen(nav: NavActions, actions: PlanActionsViewModel = hiltViewModel()) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.DISCOVER) }
    val data by actions.data.collectAsStateWithLifecycle()
    val holder = rememberSaveableStateHolder()
    val pending = PlanRules.pendingForMe(data).size
    val unread = data.plans.filter { data.meId in it.memberIds }.sumOf { PlanRules.unread(data, it.id) }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(tab, transitionSpec = { (fadeIn(tween(Motion.STANDARD)) + scaleIn(initialScale = 0.98f)) togetherWith fadeOut(tween(Motion.QUICK)) }, label = "tab") { current ->
            holder.SaveableStateProvider(current) {
                when (current) {
                    HomeTab.DISCOVER -> DiscoverTab(nav)
                    HomeTab.PLANS -> PlansTab(nav)
                    HomeTab.CHATS -> ChatsTab(nav)
                    HomeTab.PROFILE -> ProfileTab(nav)
                }
            }
        }
        BottomBar(
            tab, { tab = it }, onCreate = { nav.create() },
            badges = mapOf(HomeTab.PLANS to pending, HomeTab.CHATS to unread),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** Floating translucent bar; the pill slides to the selected tab and "+" sits in the middle. */
@Composable
private fun BottomBar(selected: HomeTab, onSelect: (HomeTab) -> Unit, onCreate: () -> Unit, badges: Map<HomeTab, Int>, modifier: Modifier) {
    val c = FK.colors
    Surface(
        modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp).shadow(18.dp, CircleShape, spotColor = Color(0x33000000)),
        shape = CircleShape, color = c.surface.copy(alpha = 0.96f),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(72.dp)) {
            val slot = maxWidth / 5
            val index = if (selected.ordinal < 2) selected.ordinal else selected.ordinal + 1
            val x by animateDpAsState(slot * index, Motion.kick(), label = "pill")
            Box(Modifier.offset(x = x).width(slot).height(72.dp), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.padding(top = 9.dp).size(52.dp, 32.dp).background(c.surfaceAlt, CircleShape))
            }
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                HomeTab.entries.forEachIndexed { i, tab ->
                    if (i == 2) Box(Modifier.width(slot), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(54.dp).kickClick(label = "Kick off a plan", onClick = onCreate).background(c.kick, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Add, "Kick off a plan", Modifier.size(30.dp), tint = c.onKick) }
                    }
                    val on = tab == selected
                    Column(
                        Modifier.width(slot).fillMaxHeight().selectable(on, role = Role.Tab) { onSelect(tab) }.padding(top = 13.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val count = badges[tab] ?: 0
                        BadgedBox(badge = {
                            androidx.compose.animation.AnimatedVisibility(count > 0, enter = scaleIn(Motion.kick()), exit = scaleOut()) {
                                Badge(containerColor = c.kick, contentColor = c.onKick) { Text("$count") }
                            }
                        }) {
                            Crossfade(on, label = "icon") { filled ->
                                Icon(if (filled) tab.on else tab.off, null, Modifier.size(23.dp), tint = if (filled) c.ink else c.stone)
                            }
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(tab.label, style = MaterialTheme.typography.labelSmall, color = if (on) c.ink else c.stone, maxLines = 1)
                    }
                }
            }
        }
    }
}
