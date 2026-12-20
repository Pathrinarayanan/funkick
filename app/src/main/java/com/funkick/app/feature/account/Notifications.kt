package com.funkick.app.feature.account

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.data.FunKickRepository
import com.funkick.app.core.data.SettingsStore
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.model.NoticeType
import com.funkick.app.core.ui.*
import com.funkick.app.navigation.NavActions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(private val repo: FunKickRepository, store: SettingsStore) : ViewModel() {
    /** The inbox, honouring the user's notification preferences. */
    val notices = combine(repo.data, store.settings) { data, s ->
        data.notices.filter {
            when (it.type) {
                NoticeType.MESSAGE -> s.notifyChat
                NoticeType.REMINDER, NoticeType.REVIEW -> s.notifyReminders
                else -> s.notifyPlans
            }
        }
    }
    fun read(id: String) = repo.markNoticeRead(id)
    fun readAll() = repo.markAllNoticesRead()
    fun dismiss(id: String) = repo.dismissNotice(id)
}

@Composable
fun NotificationsScreen(nav: NavActions, vm: NotificationsViewModel = hiltViewModel()) {
    val notices by vm.notices.collectAsStateWithLifecycle(emptyList())
    Column(Modifier.fillMaxSize()) {
        FKTopBar("Notifications", nav::back) {
            if (notices.any { !it.read }) TextButton(vm::readAll) { Text("Mark all read") }
        }
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (notices.isEmpty()) item { EmptyState("You're all caught up", "Updates about your plans show up here.") }
            items(notices, key = { it.id }) { notice ->
                val state = rememberSwipeToDismissBoxState()
                LaunchedEffect(state.currentValue) { if (state.currentValue != SwipeToDismissBoxValue.Settled) vm.dismiss(notice.id) }
                SwipeToDismissBox(state, backgroundContent = {}, modifier = Modifier.animateItem().enter(notices.indexOf(notice))) {
                    FKCard(Modifier.fillMaxWidth(), onClick = {
                        vm.read(notice.id)
                        when (notice.type) {
                            NoticeType.REQUEST -> nav.manage(notice.planId)
                            NoticeType.MESSAGE -> nav.chat(notice.planId)
                            NoticeType.REVIEW -> nav.review(notice.planId)
                            else -> nav.plan(notice.planId)
                        }
                    }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            val icon = when (notice.type) {
                                NoticeType.APPROVED, NoticeType.JOINED, NoticeType.PROMOTED -> Icons.Rounded.CheckCircle
                                NoticeType.DECLINED, NoticeType.CANCELLED -> Icons.Rounded.Cancel
                                NoticeType.REQUEST -> Icons.Rounded.PersonAdd
                                NoticeType.REVIEW -> Icons.Rounded.Star
                                NoticeType.MESSAGE -> Icons.Rounded.Forum
                                NoticeType.CHANGED -> Icons.Rounded.EditCalendar
                                NoticeType.REMINDER -> Icons.Rounded.Alarm
                            }
                            Box(Modifier.size(42.dp).background(FK.colors.surfaceAlt, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = FK.colors.lagoon) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(notice.title, style = MaterialTheme.typography.titleSmall)
                                Text(notice.body, style = MaterialTheme.typography.bodySmall, color = FK.colors.stone)
                                Text(notice.at.ago(), style = MaterialTheme.typography.labelSmall, color = FK.colors.stone)
                            }
                            val dot by animateColorAsState(if (notice.read) Color.Transparent else FK.colors.kick, label = "dot")
                            Box(Modifier.size(9.dp).background(dot, CircleShape))
                        }
                    }
                }
            }
        }
    }
}
