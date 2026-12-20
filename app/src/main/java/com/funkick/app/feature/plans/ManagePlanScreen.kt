package com.funkick.app.feature.plans

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.model.*
import com.funkick.app.core.ui.*
import com.funkick.app.navigation.NavActions

@Composable
fun ManagePlanScreen(id: String, nav: NavActions, vm: PlanActionsViewModel = hiltViewModel()) {
    val data by vm.data.collectAsStateWithLifecycle()
    val plan = data.plan(id)
    if (plan == null || plan.hostId != data.meId) {
        Column { FKTopBar("Manage", nav::back); EmptyState("Not available", "Only the host can manage a plan.") }
        return
    }
    val snackbar = remember { SnackbarHostState() }
    var removing by remember { mutableStateOf<User?>(null) }
    var cancelling by remember { mutableStateOf(false) }
    var messaging by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.events.collect { if (it is UiEvent.Message) snackbar.showSnackbar(it.text) } }
    val requests = data.requests.filter { it.planId == id && it.status == RequestStatus.PENDING }
    val active = plan.status == PlanStatus.PUBLISHED

    Scaffold(
        topBar = {
            FKTopBar("Manage plan", nav::back) {
                if (active) IconButton({ nav.create(plan.id) }) { Icon(Icons.Rounded.Edit, "Edit plan") }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = FK.colors.sand,
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                FKCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(plan.title, style = MaterialTheme.typography.titleLarge)
                            Text(plan.start.friendly(), style = MaterialTheme.typography.bodyMedium, color = FK.colors.stone)
                        }
                        SpotsRing(plan.memberIds.size, plan.capacity, size = 64.dp)
                    }
                }
            }
            if (active) item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Accepting new people", style = MaterialTheme.typography.titleSmall)
                        Text("Turn off to close joining and requests", style = MaterialTheme.typography.bodySmall, color = FK.colors.stone)
                    }
                    Switch(!plan.joiningClosed, { vm.setJoiningClosed(id, !it) })
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Requests (${requests.size})", Modifier.weight(1f))
                    if (requests.size > 1) TextButton({ vm.approveAll(requests.map { it.id }) }) { Text("Approve all") }
                }
            }
            if (requests.isEmpty()) item { Text("No one is waiting right now.", color = FK.colors.stone) }
            items(requests, key = { "q" + it.id }) { request ->
                RequestCard(request, data.users.getValue(request.userId), Modifier.animateItem(), { nav.user(request.userId) }) { approve ->
                    vm.decide(request.id, approve)
                }
            }
            item { SectionTitle("Crew") }
            items(plan.memberIds, key = { "m$it" }) { userId ->
                val user = data.users.getValue(userId)
                Row(Modifier.animateItem().fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(onClick = { if (userId != data.meId) nav.user(userId) }, color = Color.Transparent, modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(user, 42.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(if (userId == data.meId) "You (host)" else user.name, style = MaterialTheme.typography.titleSmall)
                                Text("${PlanRules.reliability(user)}% show-up", style = MaterialTheme.typography.bodySmall, color = FK.colors.stone)
                            }
                        }
                    }
                    if (userId != data.meId && active) IconButton({ removing = user }) { Icon(Icons.Rounded.PersonRemove, "Remove ${user.name}", tint = FK.colors.danger) }
                }
            }
            if (active) item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FKButton("Message the crew", { messaging = true }, Modifier.fillMaxWidth(), ButtonKind.INK)
                    FKButton("Cancel plan", { cancelling = true }, Modifier.fillMaxWidth(), ButtonKind.DANGER)
                }
            }
        }
    }

    removing?.let { user ->
        ConfirmDialog("Remove ${user.name.substringBefore(' ')}?", "They lose their spot and crew chat access.", "Remove", { vm.removeMember(id, user.id); removing = null }) { removing = null }
    }
    if (messaging) FKSheet({ messaging = false }) {
        var text by remember { mutableStateOf("") }
        Text("Message the crew", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(text, { text = it.take(300) }, Modifier.fillMaxWidth(), label = { Text("Message") }, minLines = 3, shape = MaterialTheme.shapes.medium)
        FKButton("Send", { vm.messageCrew(id, text); messaging = false; nav.chat(id) }, Modifier.fillMaxWidth(), enabled = text.isNotBlank())
    }
    if (cancelling) FKSheet({ cancelling = false }) {
        var reason by remember { mutableStateOf("") }
        Text("Cancel this plan?", style = MaterialTheme.typography.headlineSmall)
        Text("Everyone in the crew is told. This can't be undone.", color = FK.colors.stone)
        OutlinedTextField(reason, { reason = it.take(120) }, Modifier.fillMaxWidth(), label = { Text("Reason *") }, shape = MaterialTheme.shapes.medium)
        FKButton("Cancel the plan", { vm.cancelPlan(id, reason); cancelling = false }, Modifier.fillMaxWidth(), ButtonKind.DANGER, enabled = reason.trim().length >= 3)
    }
}

/** Swipe right to approve, left to decline; the buttons do the same for anyone who can't swipe. */
@Composable
private fun RequestCard(request: JoinRequest, user: User, modifier: Modifier, onProfile: () -> Unit, decide: (Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val swipe = rememberSwipeToDismissBoxState()
    fun act(approve: Boolean) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        decide(approve)
    }
    LaunchedEffect(swipe.currentValue) {
        if (swipe.currentValue != SwipeToDismissBoxValue.Settled) {
            act(swipe.currentValue == SwipeToDismissBoxValue.StartToEnd)
            swipe.reset() // The row leaves the list once the decision lands; a refusal keeps it.
        }
    }
    SwipeToDismissBox(
        swipe, modifier = modifier,
        backgroundContent = {
            val approve = swipe.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val color = if (swipe.dismissDirection == SwipeToDismissBoxValue.Settled) Color.Transparent else if (approve) FK.colors.success else FK.colors.danger
            Box(Modifier.fillMaxSize().background(color, MaterialTheme.shapes.medium).padding(horizontal = 24.dp), contentAlignment = if (approve) Alignment.CenterStart else Alignment.CenterEnd) {
                Icon(if (approve) Icons.Rounded.Check else Icons.Rounded.Close, null, tint = Color.White)
            }
        },
    ) {
        FKCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(onClick = onProfile, color = Color.Transparent) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(user, 46.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(user.name, style = MaterialTheme.typography.titleMedium)
                                if (user.verified) { Spacer(Modifier.width(4.dp)); VerifiedMark() }
                            }
                            Text("${PlanRules.reliability(user)}% show-up · ${user.attended} plans", style = MaterialTheme.typography.bodySmall, color = FK.colors.stone)
                        }
                        RatingText(user.rating)
                    }
                }
                if (request.note.isNotBlank()) Text("“${request.note}”", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FKButton("Decline", { act(false) }, Modifier.weight(1f), ButtonKind.OUTLINE)
                    FKButton("Approve", { act(true) }, Modifier.weight(1f))
                }
            }
        }
    }
}
