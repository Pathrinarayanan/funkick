package com.funkick.app.feature.plan

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.CtaState
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.model.AppData
import com.funkick.app.core.model.Plan
import com.funkick.app.core.ui.*
import com.funkick.app.feature.discover.MapCanvas
import com.funkick.app.navigation.NavActions
import com.funkick.app.navigation.sharedKick
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

private enum class Dialog { NONE, BEFORE_JOIN, REQUEST, LEAVE, REPORT, BLOCK, SOS }

@Composable
fun PlanDetailScreen(id: String, from: String, nav: NavActions, vm: PlanActionsViewModel = hiltViewModel()) {
    val data by vm.data.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val plan = data.plan(id)
    if (plan == null || plan.hostId in data.blockedIds) {
        Column(Modifier.fillMaxSize().statusBarsPadding(), verticalArrangement = Arrangement.Center) {
            EmptyState("This plan isn't available", "It may have been removed, or you've blocked the host.", action = "Go back", onAction = nav::back)
        }
        return
    }
    var dialog by rememberSaveable { mutableStateOf(Dialog.NONE) }
    var celebrating by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val now = LocalDateTime.now()
    val cta = PlanRules.ctaState(data, plan, now)
    val host = data.users.getValue(plan.hostId)
    val member = data.meId in plan.memberIds
    val list = rememberLazyListState()
    val collapsed by remember { derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 420 } }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is UiEvent.Done -> if (event.action == "join") {
                    celebrating = true
                }
                is UiEvent.Message -> launch {
                    val result = snackbar.showSnackbar(event.text, actionLabel = event.undoLeave?.let { "Undo" }, duration = SnackbarDuration.Short)
                    if (result == SnackbarResult.ActionPerformed) event.undoLeave?.let(vm::undoLeave)
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = 150.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
            item {
                Box(Modifier.fillMaxWidth().height(460.dp).graphicsLayer {
                    if (list.firstVisibleItemIndex == 0) translationY = list.firstVisibleItemScrollOffset * 0.45f
                }) {
                    val drift by rememberInfiniteTransition("cover").animateFloat(1f, 1.1f, infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Reverse), label = "drift")
                    Box(Modifier.matchParentSize().sharedKick("cover-$from-${plan.id}")) {
                        PlanCover(plan, Modifier.matchParentSize().graphicsLayer { scaleX = drift; scaleY = drift })
                    }
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color(0x66000000), 0.3f to Color.Transparent, 0.65f to Color.Transparent, 1f to FK.colors.sand)))
                }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Tag(plan.category.label, color = FK.colors.ink)
                        Tag("Public place", color = FK.colors.lagoon, icon = Icons.Rounded.VerifiedUser)
                        if (plan.womenOnly) Tag("Women only", color = FK.colors.ink, icon = Icons.Rounded.Female)
                    }
                    Text(plan.title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.sharedKick("title-$from-${plan.id}"))
                    if (plan.status.name == "CANCELLED") Banner("Cancelled by the host" + plan.cancelReason?.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty(), FK.colors.danger)
                    else if (PlanRules.isLive(plan, now)) Banner("Happening now", FK.colors.success)
                    else if (PlanRules.checkInOpen(plan, now)) Banner("Starting soon", FK.colors.kick)
                    Spacer(Modifier.height(4.dp))
                    Column(Modifier.enter(1, 60)) {
                        TicketBody(plan)
                        TicketStub {
                            Column(Modifier.weight(1f)) {
                                Text(if (member) "ADMIT ONE · YOU" else plan.spotsLabel.uppercase(), color = TicketInk, style = MaterialTheme.typography.titleMedium)
                                Text("${plan.venue.name} · ${plan.venue.distanceKm} km", color = TicketInk.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                            }
                            Barcode(plan.id, Modifier.size(80.dp, 32.dp))
                        }
                    }
                }
            }
            if (cta == CtaState.CHECK_IN || cta == CtaState.CHECKED_IN) item { CheckInCard(plan, data, cta == CtaState.CHECKED_IN) }
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("The plan")
                    Text(plan.description, style = MaterialTheme.typography.bodyLarge, color = FK.colors.stone)
                }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Meeting point")
                    Box(Modifier.fillMaxWidth().height(150.dp).clip(MaterialTheme.shapes.medium)) {
                        MapCanvas(Modifier.matchParentSize())
                        BoxWithConstraints(Modifier.matchParentSize()) {
                            Icon(Icons.Rounded.LocationOn, null, Modifier.offset(maxWidth * plan.venue.x - 20.dp, maxHeight * plan.venue.y - 36.dp).size(40.dp), tint = FK.colors.kick)
                        }
                        Tag(plan.meetingPoint, Modifier.align(Alignment.BottomStart).padding(10.dp), solid = true)
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Your host")
                    FKCard(Modifier.fillMaxWidth(), onClick = { if (host.id != data.meId) nav.user(host.id) }) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Avatar(host, 52.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (host.id == data.meId) "You" else host.name, style = MaterialTheme.typography.titleMedium)
                                    if (host.verified) { Spacer(Modifier.width(4.dp)); VerifiedMark() }
                                }
                                Text("${host.hosted} plans hosted · ${PlanRules.reliability(host)}% show-up", style = MaterialTheme.typography.bodySmall, color = FK.colors.stone)
                                if (host.hosted >= 10) Tag("Trusted host", color = FK.colors.gold, icon = Icons.Rounded.WorkspacePremium)
                            }
                            RatingText(host.rating)
                        }
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionTitle("The crew", Modifier.weight(1f))
                        SpotsRing(plan.memberIds.size, plan.capacity)
                    }
                    Text(
                        plan.spotsLabel + if (plan.waitlistIds.isEmpty()) "" else " · ${plan.waitlistIds.size} waiting",
                        style = MaterialTheme.typography.bodyMedium, color = FK.colors.stone,
                    )
                    plan.memberIds.filterNot { it in data.blockedIds }.map { data.users.getValue(it) }.forEachIndexed { i, user ->
                        key(user.id) {
                            Surface(onClick = { if (user.id != data.meId) nav.user(user.id) }, color = Color.Transparent) {
                                Row(Modifier.fillMaxWidth().enter(i, 12).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Avatar(user, 40.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(if (user.id == data.meId) "You" else user.name, style = MaterialTheme.typography.titleSmall)
                                    if (user.verified) { Spacer(Modifier.width(4.dp)); VerifiedMark() }
                                    Spacer(Modifier.weight(1f))
                                    if (user.id == plan.hostId) Tag("Host", color = FK.colors.kick)
                                    else if (user.id in plan.checkedInIds) Tag("Here", color = FK.colors.success, icon = Icons.Rounded.Check)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Ground rules")
                    plan.rules.forEach {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp), tint = FK.colors.lagoon)
                            Spacer(Modifier.width(10.dp))
                            Text(it, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item {
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FKButton("Share my plan", { share(context, plan, safety = true) }, Modifier.weight(1f), ButtonKind.OUTLINE, Icons.Rounded.Shield)
                    FKButton("Calendar", { calendar(context, plan) }, Modifier.weight(1f), ButtonKind.OUTLINE, Icons.Rounded.EditCalendar)
                }
            }
        }

        DetailBar(
            plan, data, collapsed, onBack = nav::back, onShare = { share(context, plan, safety = false) },
            onSave = { vm.toggleSave(plan.id) }, onReport = { dialog = Dialog.REPORT }, onBlock = { dialog = Dialog.BLOCK },
        )

        Column(Modifier.align(Alignment.BottomCenter)) {
            SnackbarHost(snackbar)
            if (member && PlanRules.checkInOpen(plan, now)) {
                SmallFloatingActionButton({ dialog = Dialog.SOS }, Modifier.align(Alignment.End).padding(end = 16.dp, bottom = 8.dp), containerColor = FK.colors.danger, contentColor = Color.White) {
                    Text("SOS", Modifier.padding(horizontal = 10.dp), style = MaterialTheme.typography.labelLarge)
                }
            }
            Surface(Modifier.fillMaxWidth().shadow(16.dp), color = FK.colors.surface.copy(alpha = 0.97f)) {
                Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CtaBar(
                        cta, waitPosition = plan.waitlistIds.indexOf(data.meId) + 1, busy = busy,
                        onJoin = { dialog = Dialog.BEFORE_JOIN }, onRequest = { dialog = Dialog.REQUEST },
                        onCancelRequest = { vm.cancelRequest(plan.id) }, onLeave = { dialog = Dialog.LEAVE },
                        onWaitlist = { vm.joinWaitlist(plan.id) }, onLeaveWaitlist = { vm.leaveWaitlist(plan.id) },
                        onCheckIn = { vm.checkIn(plan.id) }, onChat = { nav.chat(plan.id) }, onManage = { nav.manage(plan.id) },
                        onReview = if (member) ({ nav.review(plan.id) }) else null,
                    )
                }
            }
        }
        AnimatedVisibility(celebrating, enter = EnterTransition.None, exit = fadeOut(tween(Motion.STANDARD))) {
            JoinMoment(plan, data, onChat = { celebrating = false; nav.chat(plan.id) }, onClose = { celebrating = false })
        }
    }

    val close = { dialog = Dialog.NONE }
    when (dialog) {
        Dialog.BEFORE_JOIN -> FKSheet(close) {
            Text("Before you join", style = MaterialTheme.typography.headlineSmall)
            InfoRow(Icons.Rounded.Groups, "Meet the whole group", "At the public meeting point, never somewhere private")
            InfoRow(Icons.Rounded.Shield, "Tell someone you trust", "Use Share my plan to send them the details")
            InfoRow(Icons.Rounded.Payments, "No money up front", "Never transfer money to a stranger in advance")
            InfoRow(Icons.Rounded.Schedule, "Show up", "No-shows lower your show-up score")
            FKButton("Count me in", { close(); vm.join(plan.id) }, Modifier.fillMaxWidth())
        }
        Dialog.REQUEST -> FKSheet(close) {
            var note by remember { mutableStateOf("") }
            Text("Ask to join", style = MaterialTheme.typography.headlineSmall)
            Text("${host.name.substringBefore(' ')} approves each member. A line about you helps.", color = FK.colors.stone)
            OutlinedTextField(note, { note = it.take(160) }, Modifier.fillMaxWidth(), label = { Text("Note to host (optional)") }, minLines = 3, shape = MaterialTheme.shapes.medium)
            FKButton("Send request", { close(); vm.request(plan.id, note) }, Modifier.fillMaxWidth())
        }
        Dialog.LEAVE -> ConfirmDialog("Leave this plan?", "Your spot may go to someone on the waitlist.", "Leave", { close(); vm.leave(plan.id) }, close)
        Dialog.REPORT -> ReportSheet("this plan", close) { reason, details, block ->
            close(); vm.report(plan.id, reason, details); if (block && host.id != data.meId) vm.block(host.id)
        }
        Dialog.BLOCK -> ConfirmDialog("Block ${host.name.substringBefore(' ')}?", "You won't see their plans or messages. They aren't told.", "Block", { close(); vm.block(host.id) }, close)
        Dialog.SOS -> FKSheet(close) {
            Text("Need help?", style = MaterialTheme.typography.headlineSmall)
            Text("If you're in danger, call emergency services first.", color = FK.colors.stone)
            FKButton("Call 112", { context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:112"))) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Call)
            FKButton("Send my plan to someone", { share(context, plan, safety = true) }, Modifier.fillMaxWidth(), ButtonKind.INK)
            FKButton("Report this plan", { dialog = Dialog.REPORT }, Modifier.fillMaxWidth(), ButtonKind.DANGER)
        }
        Dialog.NONE -> Unit
    }
}

@Composable
private fun DetailBar(
    plan: Plan, data: AppData, collapsed: Boolean, onBack: () -> Unit, onShare: () -> Unit, onSave: () -> Unit,
    onReport: () -> Unit, onBlock: () -> Unit,
) {
    val alpha by animateFloatAsState(if (collapsed) 1f else 0f, tween(Motion.STANDARD), label = "bar")
    var menu by remember { mutableStateOf(false) }
    @Composable
    fun round(icon: ImageVector, label: String, tint: Color = FK.colors.ink, onClick: () -> Unit) {
        IconButton(onClick, Modifier.background(FK.colors.surface.copy(alpha = 0.94f), CircleShape)) { Icon(icon, label, tint = tint) }
    }
    Row(
        Modifier.fillMaxWidth().background(FK.colors.sand.copy(alpha = alpha)).statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        round(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onClick = onBack)
        Text(plan.title, Modifier.weight(1f).graphicsLayer { this.alpha = alpha }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val saved = plan.id in data.savedIds
        round(if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (saved) "Remove from saved" else "Save plan", if (saved) FK.colors.kick else FK.colors.ink, onSave)
        round(Icons.Rounded.Share, "Share", onClick = onShare)
        if (plan.hostId != data.meId) Box {
            round(Icons.Rounded.MoreVert, "More options") { menu = true }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem({ Text("Report plan") }, { menu = false; onReport() }, leadingIcon = { Icon(Icons.Rounded.Flag, null) })
                DropdownMenuItem({ Text("Block host") }, { menu = false; onBlock() }, leadingIcon = { Icon(Icons.Rounded.Block, null) })
            }
        }
    }
}

/** The one primary action, morphing through every membership state. */
@Composable
private fun CtaBar(
    cta: CtaState, waitPosition: Int, busy: String?,
    onJoin: () -> Unit, onRequest: () -> Unit, onCancelRequest: () -> Unit, onLeave: () -> Unit,
    onWaitlist: () -> Unit, onLeaveWaitlist: () -> Unit, onCheckIn: () -> Unit, onChat: () -> Unit,
    onManage: () -> Unit, onReview: (() -> Unit)?,
) {
    AnimatedContent(cta, transitionSpec = { (scaleIn(Motion.kick(), 0.85f) + fadeIn()) togetherWith fadeOut(tween(Motion.QUICK)) }, label = "cta") { state ->
        val full = Modifier.fillMaxWidth()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (state) {
                CtaState.JOIN -> FKButton("Join the crew", onJoin, full, loading = busy == "join")
                CtaState.REQUEST -> FKButton("Request to join", onRequest, full, loading = busy == "request")
                CtaState.PENDING -> {
                    val pulse by rememberInfiniteTransition("pending").animateFloat(0.55f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
                    Text("Waiting for the host", Modifier.align(Alignment.CenterHorizontally).graphicsLayer { alpha = pulse }, style = MaterialTheme.typography.labelLarge, color = FK.colors.kick)
                    FKButton("Withdraw request", onCancelRequest, full, ButtonKind.OUTLINE, loading = busy == "cancelRequest")
                }
                CtaState.JOINED -> {
                    Text("✓ You're in", Modifier.align(Alignment.CenterHorizontally), style = MaterialTheme.typography.labelLarge, color = FK.colors.success)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FKButton("Leave", onLeave, kind = ButtonKind.DANGER, loading = busy == "leave")
                        FKButton("Crew chat", onChat, Modifier.weight(1f), ButtonKind.INK, Icons.AutoMirrored.Rounded.Chat)
                    }
                }
                CtaState.HOST -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FKButton("Chat", onChat, kind = ButtonKind.OUTLINE)
                    FKButton("Manage plan", onManage, Modifier.weight(1f), ButtonKind.INK)
                }
                CtaState.WAITLIST -> FKButton("Join the waitlist", onWaitlist, full, ButtonKind.INK, loading = busy == "waitlist")
                CtaState.ON_WAITLIST -> FKButton("Leave the waitlist · you're #$waitPosition", onLeaveWaitlist, full, ButtonKind.OUTLINE, loading = busy == "leaveWaitlist")
                CtaState.CHECK_IN -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FKButton("Chat", onChat, kind = ButtonKind.OUTLINE)
                    FKButton("I'm here", onCheckIn, Modifier.weight(1f), icon = Icons.Rounded.LocationOn, loading = busy == "checkIn")
                }
                CtaState.CHECKED_IN -> FKButton("Checked in · open crew chat", onChat, full, ButtonKind.INK, Icons.Rounded.Check)
                CtaState.CLOSED -> FKButton("Joining is closed", {}, full, enabled = false)
                CtaState.CANCELLED -> FKButton("Plan cancelled", {}, full, ButtonKind.OUTLINE, enabled = false)
                CtaState.NOT_ELIGIBLE -> FKButton("This plan is for women only", {}, full, ButtonKind.OUTLINE, enabled = false)
                CtaState.COMPLETED ->
                    if (onReview != null) FKButton("Rate your crew", onReview, full, icon = Icons.Rounded.Star)
                    else FKButton("This plan has ended", {}, full, ButtonKind.OUTLINE, enabled = false)
            }
        }
    }
}

@Composable
private fun CheckInCard(plan: Plan, data: AppData, checkedIn: Boolean) {
    FKCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                if (!checkedIn) {
                    val t by rememberInfiniteTransition("radar").animateFloat(0f, 1f, infiniteRepeatable(tween(1600)), label = "t")
                    Box(Modifier.matchParentSize().graphicsLayer { scaleX = 0.4f + t * 0.6f; scaleY = scaleX; alpha = 1f - t }.background(FK.colors.kick.copy(alpha = 0.5f), CircleShape))
                }
                AnimatedContent(checkedIn, transitionSpec = { scaleIn(Motion.kick(), 1.8f) + fadeIn() togetherWith fadeOut() }, label = "stamp") {
                    Icon(if (it) Icons.Rounded.CheckCircle else Icons.Rounded.MyLocation, null, Modifier.size(34.dp), tint = if (it) FK.colors.success else FK.colors.kick)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(if (checkedIn) "You're checked in" else "Check in when you arrive", style = MaterialTheme.typography.titleMedium)
                Text("${plan.checkedInIds.size} of ${plan.memberIds.size} are here", style = MaterialTheme.typography.bodySmall, color = FK.colors.stone)
                if (plan.checkedInIds.isNotEmpty()) AvatarStack(plan.checkedInIds.map { data.users.getValue(it) }, size = 26.dp, max = 8)
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, title: String, body: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).background(FK.colors.surfaceAlt, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = FK.colors.ink)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = FK.colors.stone)
        }
    }
}

@Composable
private fun Banner(text: String, color: Color) {
    Text(text, Modifier.fillMaxWidth().background(color.copy(alpha = 0.12f), MaterialTheme.shapes.small).padding(12.dp), style = MaterialTheme.typography.titleSmall, color = color)
}

private fun share(context: Context, plan: Plan, safety: Boolean) {
    val lead = if (safety) "I'm heading to this plan. Keep an eye on me:\n" else "Come along on FunKick:\n"
    val text = "$lead${plan.title}\n${plan.start.friendly()} (${plan.durationHours}h)\n${plan.venue.name}, ${plan.venue.area}\nMeet at: ${plan.meetingPoint}\nfunkick://plan/${plan.id}"
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Share plan"))
}

private fun calendar(context: Context, plan: Plan) {
    fun LocalDateTime.millis() = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE, plan.title)
        .putExtra(CalendarContract.Events.EVENT_LOCATION, "${plan.venue.name}, ${plan.venue.area}")
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, plan.start.millis())
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, plan.end.millis())
    runCatching { context.startActivity(intent) }
}
