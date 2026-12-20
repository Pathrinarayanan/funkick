package com.funkick.app.feature.create

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.data.SeedData
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.model.*
import com.funkick.app.core.ui.*
import com.funkick.app.feature.entry.Chips
import com.funkick.app.navigation.NavActions
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

private const val STEPS = 5

@Composable
fun CreateScreen(planId: String?, nav: NavActions, vm: CreateViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val draft = state.draft
    val published = state.publishedId
    if (published != null) {
        Celebration(vm, published, state.editingId != null, nav)
        return
    }
    val first = if (state.editingId != null) 1 else 0
    fun back() = if (draft.step > first) vm.edit { it.copy(step = it.step - 1) } else nav.back()
    BackHandler { back() }
    val progress by animateFloatAsState((draft.step + 1f) / STEPS, Motion.kick(), label = "progress")

    Column(Modifier.fillMaxSize().imePadding()) {
        FKTopBar(if (state.editingId != null) "Edit plan" else "Kick off a plan", onBack = ::back) {
            if (state.editingId == null && draft != Draft()) TextButton(vm::discard) { Text("Start over", color = FK.colors.stone) }
            IconButton(nav::back) { Icon(Icons.Rounded.Close, "Close and keep draft") }
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(6.dp),
            strokeCap = StrokeCap.Round, trackColor = FK.colors.surfaceAlt, drawStopIndicator = {},
        )
        AnimatedContent(
            draft.step, Modifier.weight(1f),
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(Motion.settle()) { it * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir } + fadeOut())
            },
            label = "step",
        ) { step ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (step) {
                    0 -> CategoryStep(draft, vm)
                    1 -> BasicsStep(draft, vm)
                    2 -> WhenWhereStep(draft, vm)
                    3 -> CrewStep(draft, state.minCapacity, vm)
                    else -> PreviewStep(draft, vm)
                }
            }
        }
        state.error?.let { Text(it, Modifier.padding(horizontal = 20.dp), color = FK.colors.danger) }
        FKButton(
            when {
                draft.step < STEPS - 1 -> "Continue"
                state.editingId != null -> "Save changes"
                else -> "Kick off"
            },
            { if (draft.step < STEPS - 1) vm.edit { it.copy(step = it.step + 1) } else vm.publish() },
            Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
            enabled = draft.stepReady(LocalDateTime.now()), loading = state.publishing,
        )
    }
}

@Composable
private fun Heading(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.displaySmall)
    Text(body, style = MaterialTheme.typography.bodyLarge, color = FK.colors.stone)
}

@Composable
private fun CategoryStep(draft: Draft, vm: CreateViewModel) {
    Heading("What's the plan?", "Pick the closest fit.")
    Category.entries.chunked(2).forEachIndexed { row, pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEachIndexed { i, category ->
                val on = draft.category == category
                val scale by animateFloatAsState(if (on) 1f else 0.96f, Motion.kick(), label = "tile")
                Box(
                    Modifier.weight(1f).height(128.dp).enter(row * 2 + i)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .kickClick { vm.edit { it.copy(category = category) } }
                        .clip(MaterialTheme.shapes.medium)
                        .border(if (on) 3.dp else 0.dp, if (on) FK.colors.kick else FK.colors.line, MaterialTheme.shapes.medium)
                        .semantics { selected = on },
                ) {
                    CategoryCover(category, Modifier.matchParentSize())
                    Tag(category.label, Modifier.align(Alignment.BottomStart).padding(10.dp), solid = true, icon = if (on) Icons.Rounded.Check else null)
                }
            }
        }
    }
}

@Composable
private fun BasicsStep(draft: Draft, vm: CreateViewModel) {
    Heading("Give it a name", "A clear title and a friendly description fill crews faster.")
    OutlinedTextField(
        draft.title, { v -> vm.edit { it.copy(title = v.take(60)) } }, Modifier.fillMaxWidth(), label = { Text("Title *") },
        supportingText = { Text("${draft.title.length}/60 · at least 5") }, singleLine = true, shape = MaterialTheme.shapes.medium,
    )
    OutlinedTextField(
        draft.description, { v -> vm.edit { it.copy(description = v.take(400)) } }, Modifier.fillMaxWidth(), label = { Text("What will you do? *") },
        supportingText = { Text("${draft.description.length}/400 · at least 20") }, minLines = 5, shape = MaterialTheme.shapes.medium,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WhenWhereStep(draft: Draft, vm: CreateViewModel) {
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    Heading("When and where", "Public places only. It keeps everyone comfortable.")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FKButton(draft.date.friendly(), { pickDate = true }, Modifier.weight(1f), ButtonKind.OUTLINE, Icons.Rounded.CalendarToday)
        FKButton(draft.date.atTime(draft.time).clock(), { pickTime = true }, Modifier.weight(1f), ButtonKind.OUTLINE, Icons.Rounded.Schedule)
    }
    if (!draft.date.atTime(draft.time).isAfter(LocalDateTime.now())) Text("Pick a time in the future", color = FK.colors.danger)
    Stepper("Duration", "${draft.hours} h", draft.hours > 1, draft.hours < 48) { d -> vm.edit { it.copy(hours = it.hours + d) } }
    Text("Venue *", style = MaterialTheme.typography.titleSmall)
    Chips(SeedData.venues.map { it.name }, listOf(draft.venue)) { name -> vm.edit { it.copy(venue = name) } }
    OutlinedTextField(
        draft.meetingPoint, { v -> vm.edit { it.copy(meetingPoint = v.take(80)) } }, Modifier.fillMaxWidth(),
        label = { Text("Exact meeting point *") }, supportingText = { Text("A gate, counter or landmark people can find") },
        singleLine = true, shape = MaterialTheme.shapes.medium,
    )
    if (pickDate) {
        val today = java.time.LocalDate.now()
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = draft.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isBefore(today)
            },
        )
        DatePickerDialog(
            { pickDate = false },
            confirmButton = {
                TextButton({
                    picker.selectedDateMillis?.let { ms -> vm.edit { it.copy(date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()) } }
                    pickDate = false
                }) { Text("OK") }
            },
        ) { DatePicker(picker) }
    }
    if (pickTime) {
        val picker = rememberTimePickerState(draft.time.hour, draft.time.minute, false)
        AlertDialog(
            { pickTime = false },
            confirmButton = { TextButton({ vm.edit { it.copy(time = LocalTime.of(picker.hour, picker.minute)) }; pickTime = false }) { Text("OK") } },
            dismissButton = { TextButton({ pickTime = false }) { Text("Cancel") } },
            text = { TimePicker(picker) },
        )
    }
}

@Composable
private fun CrewStep(draft: Draft, min: Int, vm: CreateViewModel) {
    Heading("Your crew", "Groups of ${PlanRules.MIN_CAPACITY} or more, always.")
    Stepper("Crew size (including you)", "${draft.capacity}", draft.capacity > min, draft.capacity < PlanRules.MAX_CAPACITY) { d -> vm.edit { it.copy(capacity = it.capacity + d) } }
    Text("Who can join?", style = MaterialTheme.typography.titleSmall)
    Choice("I approve each person", "Recommended for your first plan", Icons.Rounded.HowToReg, draft.joinMode == JoinMode.APPROVAL) { vm.edit { it.copy(joinMode = JoinMode.APPROVAL) } }
    Choice("Open to all", "People join instantly, no approval needed", Icons.Rounded.Bolt, draft.joinMode == JoinMode.OPEN) { vm.edit { it.copy(joinMode = JoinMode.OPEN) } }
    if (vm.me.gender == Gender.WOMAN) Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Women-only plan", Modifier.weight(1f))
        Switch(draft.womenOnly, { on -> vm.edit { it.copy(womenOnly = on) } })
    }
    OutlinedTextField(
        draft.cost, { v -> vm.edit { it.copy(cost = v.filter(Char::isDigit).take(5)) } }, Modifier.fillMaxWidth(),
        label = { Text("Estimated cost per person") }, prefix = { Text("₹ ") }, supportingText = { Text("Leave empty if it's free. No advance payments.") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = MaterialTheme.shapes.medium,
    )
    Text("Ground rules", style = MaterialTheme.typography.titleSmall)
    Chips(HouseRules, draft.rules) { rule -> vm.edit { it.copy(rules = if (rule in it.rules) it.rules - rule else it.rules + rule) } }
}

@Composable
private fun PreviewStep(draft: Draft, vm: CreateViewModel) {
    Heading("Looks good?", "This is what people will see.")
    val plan = draft.toPlan("preview", vm.me.id)
    val data = AppData(vm.me.id, mapOf(vm.me.id to vm.me), listOf(plan))
    PlanCard(plan, data, "preview", {}, {}, Modifier.enter(0, 40))
    Text("Meet at ${draft.meetingPoint}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.enter(1))
    Text(draft.description, color = FK.colors.stone, modifier = Modifier.enter(2))
    draft.rules.forEachIndexed { i, rule -> Text("• $rule", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.enter(3 + i)) }
}

@Composable
private fun Stepper(label: String, value: String, canDown: Boolean, canUp: Boolean, change: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        FilledTonalIconButton({ change(-1) }, enabled = canDown) { Icon(Icons.Rounded.Remove, "Decrease $label") }
        AnimatedContent(value, transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut()) }, label = "value") {
            Text(it, Modifier.widthIn(min = 56.dp), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        }
        FilledTonalIconButton({ change(1) }, enabled = canUp) { Icon(Icons.Rounded.Add, "Increase $label") }
    }
}

@Composable
private fun Choice(title: String, body: String, icon: androidx.compose.ui.graphics.vector.ImageVector, on: Boolean, pick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().kickClick(onClick = pick).background(FK.colors.surface, MaterialTheme.shapes.medium)
            .border(2.dp, if (on) FK.colors.kick else FK.colors.line, MaterialTheme.shapes.medium)
            .semantics { selected = on }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (on) FK.colors.kick else FK.colors.stone)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = FK.colors.stone)
        }
        RadioButton(on, null)
    }
}

/** The mark kicks, confetti rings out, and the new plan lands. */
@Composable
private fun Celebration(vm: CreateViewModel, planId: String, edited: Boolean, nav: NavActions) {
    val state by vm.state.collectAsStateWithLifecycle()
    val draw = remember { Animatable(0f) }
    val ball = remember { Animatable(0f) }
    val card = remember { Animatable(0f) }
    var confetti by remember { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    BackHandler { nav.published(planId) }
    LaunchedEffect(Unit) {
        draw.animateTo(1f, tween(600))
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        confetti = 7
        ball.animateTo(1f, Motion.kick())
        delay(100)
        card.animateTo(1f, Motion.kick())
    }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).systemBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            KickMark(size = 110.dp, draw = draw.value, ball = ball.value)
            Text(if (edited) "Updated" else "Kicked off!", style = MaterialTheme.typography.displayMedium)
            Text(if (edited) "Your crew has been told." else "Your plan is live. Now fill the crew.", color = FK.colors.stone)
            val plan = state.draft.toPlan(planId, vm.me.id)
            PlanCard(
                plan, AppData(vm.me.id, mapOf(vm.me.id to vm.me), listOf(plan)), "done", { nav.published(planId) }, {},
                Modifier.graphicsLayer { translationY = (1f - card.value) * 400.dp.toPx(); alpha = card.value.coerceIn(0f, 1f) },
            )
            FKButton("View plan", { nav.published(planId) }, Modifier.fillMaxWidth())
        }
        Confetti(confetti, Modifier.fillMaxSize())
    }
}
