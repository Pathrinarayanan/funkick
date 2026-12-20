package com.funkick.app.feature.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.ui.PlanCover
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.domain.firstName
import com.funkick.app.core.ui.EmptyState
import com.funkick.app.core.ui.PlanActionsViewModel
import com.funkick.app.core.ui.ago
import com.funkick.app.feature.entry.BottomBarSpace
import com.funkick.app.navigation.NavActions

@Composable
fun ChatsTab(nav: NavActions, vm: PlanActionsViewModel = hiltViewModel()) {
    val data by vm.data.collectAsStateWithLifecycle()
    val chats = PlanRules.visiblePlans(data).filter { data.meId in it.memberIds }
        .map { plan -> plan to data.messages.filter { it.planId == plan.id && it.senderId !in data.blockedIds }.maxByOrNull { it.at } }
        .sortedByDescending { it.second?.at }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Crew chats", Modifier.padding(20.dp), style = MaterialTheme.typography.displaySmall)
        LazyColumn(contentPadding = PaddingValues(bottom = BottomBarSpace)) {
            if (chats.isEmpty()) item { EmptyState("No crews yet", "Join a plan to get its group chat.") }
            items(chats, key = { it.first.id }) { (plan, last) ->
                val unread = PlanRules.unread(data, plan.id)
                Surface(onClick = { nav.chat(plan.id) }, color = Color.Transparent, modifier = Modifier.animateItem()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlanCover(plan, Modifier.size(56.dp).clip(MaterialTheme.shapes.small))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val who = last?.senderId?.let { if (it == data.meId) "You: " else "${data.users.getValue(it).name.firstName()}: " }.orEmpty()
                            Text(
                                if (last == null) "Say hello to your crew" else who + last.text,
                                style = MaterialTheme.typography.bodyMedium, color = if (unread > 0) FK.colors.ink else FK.colors.stone,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            if (last != null) Text(last.at.ago(), style = MaterialTheme.typography.labelSmall, color = FK.colors.stone)
                            if (unread > 0) Badge(containerColor = FK.colors.kick, contentColor = FK.colors.onKick) { Text("$unread") }
                        }
                    }
                }
            }
        }
    }
}
