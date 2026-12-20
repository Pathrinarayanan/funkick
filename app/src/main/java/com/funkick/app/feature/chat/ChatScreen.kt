package com.funkick.app.feature.chat

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.data.FunKickRepository
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.firstName
import com.funkick.app.core.model.AppData
import com.funkick.app.core.model.Message
import com.funkick.app.core.model.ReportReason
import com.funkick.app.core.ui.*
import com.funkick.app.navigation.NavActions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.lifecycle.viewModelScope

@HiltViewModel
class ChatViewModel @Inject constructor(private val repo: FunKickRepository) : ViewModel() {
    val data = repo.data
    val typing = repo.typing
    fun send(planId: String, text: String, replyTo: String?) = repo.send(planId, text, replyTo)
    fun react(id: String, emoji: String) = repo.react(id, emoji)
    fun markRead(planId: String) = repo.markRead(planId)
    fun report(senderId: String, text: String) =
        viewModelScope.launch { repo.report(senderId, ReportReason.HARASSMENT, "Message: $text") }.let { }
}

private val Reactions = listOf("👍", "❤️", "😂", "🔥", "🙌")

@Composable
fun ChatScreen(planId: String, nav: NavActions, vm: ChatViewModel = hiltViewModel()) {
    val data by vm.data.collectAsStateWithLifecycle()
    val typing by vm.typing.collectAsStateWithLifecycle()
    val plan = data.plan(planId)
    if (plan == null || data.meId !in plan.memberIds) {
        Column { FKTopBar("Chat", nav::back); EmptyState("Chat unavailable", "Only the crew of a plan can read its chat.") }
        return
    }
    var text by rememberSaveable { mutableStateOf("") }
    var replyTo by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Message?>(null) }
    val messages = data.messages.filter { it.planId == planId && it.senderId !in data.blockedIds }.sortedBy { it.at }
    val list = rememberLazyListState()
    val who = typing[planId]
    var initial by remember { mutableStateOf(true) }

    LaunchedEffect(messages.size, who) {
        val last = messages.size + (if (who != null) 1 else 0)
        if (last > 0) if (initial) list.scrollToItem(last - 1) else list.animateScrollToItem(last - 1)
        initial = false
        vm.markRead(planId)
    }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().imePadding()) {
        FKTopBar(plan.title, nav::back) {
            IconButton({ nav.plan(planId) }) { Icon(Icons.Rounded.Info, "Plan details") }
        }
        FKCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), onClick = { nav.plan(planId) }) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Place, null, tint = FK.colors.lagoon)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(plan.meetingPoint, style = MaterialTheme.typography.titleSmall)
                    Text("${plan.start.friendly()} · ${plan.venue.name}", style = MaterialTheme.typography.bodySmall, color = FK.colors.stone, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AvatarStack(plan.memberIds.map { data.users.getValue(it) }, size = 26.dp, max = 3)
            }
        }
        LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(messages, key = { _, m -> m.id }) { i, message ->
                val previous = messages.getOrNull(i - 1)
                Column(Modifier.animateItem().fillMaxWidth()) {
                    if (previous == null || previous.at.toLocalDate() != message.at.toLocalDate()) {
                        Text(message.at.toLocalDate().friendly(), Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp), style = MaterialTheme.typography.labelSmall, color = FK.colors.stone)
                    }
                    if (message.senderId == null) {
                        Text(message.text, Modifier.align(Alignment.CenterHorizontally).background(FK.colors.surfaceAlt, CircleShape).padding(horizontal = 12.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, color = FK.colors.stone)
                    } else {
                        Bubble(
                            message, data, showName = previous?.senderId != message.senderId,
                            onLongPress = { selected = message }, onReactionTap = { vm.react(message.id, it) },
                        )
                    }
                }
            }
            if (who != null) item(key = "typing") { TypingDots(who) }
        }
        SnackbarHost(snackbar)
        val replying = messages.firstOrNull { it.id == replyTo }
        AnimatedVisibility(replying != null) {
            Row(Modifier.fillMaxWidth().background(FK.colors.surfaceAlt).padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Replying to: ${replying?.text.orEmpty()}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton({ replyTo = null }) { Icon(Icons.Rounded.Close, "Cancel reply") }
            }
        }
        Row(Modifier.navigationBarsPadding().padding(12.dp), verticalAlignment = Alignment.Bottom) {
            OutlinedTextField(
                text, { text = it.take(500) }, Modifier.weight(1f), placeholder = { Text("Message the crew") },
                shape = RoundedCornerShape(26.dp), maxLines = 4,
            )
            Spacer(Modifier.width(8.dp))
            val ready = text.isNotBlank()
            val scale by animateFloatAsState(if (ready) 1f else 0.85f, Motion.kick(), label = "send")
            FilledIconButton(
                { vm.send(planId, text, replyTo); text = ""; replyTo = null }, enabled = ready,
                modifier = Modifier.size(56.dp).graphicsLayer { scaleX = scale; scaleY = scale },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = FK.colors.kick, contentColor = FK.colors.onKick),
            ) { Icon(Icons.AutoMirrored.Rounded.Send, "Send") }
        }
    }

    selected?.let { message ->
        FKSheet({ selected = null }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Reactions.forEachIndexed { i, emoji ->
                    TextButton({ vm.react(message.id, emoji); selected = null }, Modifier.enter(i)) { Text(emoji, style = MaterialTheme.typography.headlineMedium) }
                }
            }
            FKButton("Reply", { replyTo = message.id; selected = null }, Modifier.fillMaxWidth(), ButtonKind.OUTLINE, Icons.Rounded.Reply)
            if (message.senderId != data.meId) FKButton("Report message", {
                vm.report(message.senderId!!, message.text)
                selected = null
                scope.launch { snackbar.showSnackbar("Reported. Our safety team will take a look.") }
            }, Modifier.fillMaxWidth(), ButtonKind.DANGER, Icons.Rounded.Flag)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(message: Message, data: AppData, showName: Boolean, onLongPress: () -> Unit, onReactionTap: (String) -> Unit) {
    val mine = message.senderId == data.meId
    val sender = data.users.getValue(message.senderId!!)
    val haptics = LocalHapticFeedback.current
    val quoted = message.replyToId?.let { id -> data.messages.firstOrNull { it.id == id } }
    // New messages spring up; history stays put.
    val fresh = remember { java.time.Duration.between(message.at, java.time.LocalDateTime.now()).seconds < 2 }
    val rise = remember { Animatable(if (fresh) 0f else 1f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, Motion.kick()) }
    Row(
        Modifier.fillMaxWidth().graphicsLayer { translationY = (1f - rise.value) * 60f; alpha = rise.value.coerceIn(0f, 1f) },
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom,
    ) {
        if (!mine) {
            if (showName) Avatar(sender, 30.dp) else Spacer(Modifier.width(30.dp))
            Spacer(Modifier.width(8.dp))
        }
        Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start, modifier = Modifier.widthIn(max = 280.dp)) {
            if (!mine && showName) Text(sender.name.firstName(), style = MaterialTheme.typography.labelSmall, color = FK.colors.stone)
            Column(
                Modifier
                    .background(
                        if (mine) FK.colors.ink else FK.colors.surface,
                        RoundedCornerShape(18.dp, 18.dp, if (mine) 4.dp else 18.dp, if (mine) 18.dp else 4.dp),
                    )
                    .combinedClickable(onClickLabel = "Message actions", onClick = {}, onLongClickLabel = "React or reply", onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress); onLongPress()
                    })
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                val fg = if (mine) FK.colors.onInk else FK.colors.ink
                if (quoted != null) Text("↪ ${quoted.text}", style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(message.text, style = MaterialTheme.typography.bodyMedium, color = fg)
                Text(message.at.clock() + if (mine) " · Sent" else "", Modifier.align(Alignment.End), style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.55f))
            }
            if (message.reactions.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                message.reactions.values.groupingBy { it }.eachCount().forEach { (emoji, n) ->
                    key(emoji) {
                        Surface(onClick = { onReactionTap(emoji) }, shape = CircleShape, color = FK.colors.surfaceAlt, modifier = Modifier.enter(0, 8)) {
                            Text("$emoji $n", Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingDots(name: String) {
    val t = rememberInfiniteTransition("typing")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$name is typing", style = MaterialTheme.typography.labelSmall, color = FK.colors.stone)
        Spacer(Modifier.width(6.dp))
        repeat(3) { i ->
            val y by t.animateFloat(0f, 0f, infiniteRepeatable(keyframes { durationMillis = 900; 0f at i * 150; -6f at i * 150 + 200; 0f at i * 150 + 400 }), label = "dot$i")
            Box(Modifier.padding(horizontal = 2.dp).graphicsLayer { translationY = y.dp.toPx() }.size(6.dp).background(FK.colors.stone, CircleShape))
        }
    }
}
