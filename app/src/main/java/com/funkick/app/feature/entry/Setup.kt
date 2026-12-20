package com.funkick.app.feature.entry

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.model.Gender
import com.funkick.app.core.model.User
import com.funkick.app.core.ui.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

val Areas = listOf("Adyar", "Anna Nagar", "Besant Nagar", "Guindy", "Mylapore", "Nungambakkam", "OMR", "Porur", "T Nagar", "Tambaram", "Thiruvanmiyur", "Velachery")
val Interests = listOf("Trips", "Cafes", "Football", "Cricket", "Badminton", "Running", "Cycling", "Trekking", "Movies", "Music", "Heritage", "Art", "Books", "Food", "Photography", "Yoga", "Games", "Dance")

/** Four short steps: who you are, where you are, what you like, and the community pledge. */
@Composable
fun SetupScreen(start: User, onDone: (User) -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var birth by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf<Gender?>(null) }
    var photo by rememberSaveable { mutableStateOf<String?>(null) }
    var area by rememberSaveable { mutableStateOf("") }
    var bio by rememberSaveable { mutableStateOf("") }
    var interests by rememberSaveable { mutableStateOf(listOf<String>()) }
    BackHandler(step > 0) { step-- }

    val today = LocalDate.now()
    val date = birth.takeIf { it.isNotEmpty() }?.let(LocalDate::parse)
    val adult = date != null && PlanRules.isAdult(date, today)
    val ready = when (step) {
        0 -> name.trim().length >= 2 && adult && gender != null
        1 -> area.isNotEmpty() && bio.trim().length >= 10
        2 -> interests.size >= 3
        else -> false
    }
    val progress by animateFloatAsState((step + 1) / 4f, Motion.kick(), label = "progress")

    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp).height(6.dp),
            strokeCap = StrokeCap.Round, trackColor = FK.colors.surfaceAlt, drawStopIndicator = {},
        )
        AnimatedContent(
            step, Modifier.weight(1f),
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir } + fadeOut())
            },
            label = "setup",
        ) { current ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (current) {
                    0 -> {
                        Heading("First, the basics", "This is how your crew will know you.")
                        PhotoPicker(start.copy(name = name.ifBlank { "You" }, photoUri = photo)) { photo = it }
                        OutlinedTextField(name, { name = it.take(40) }, Modifier.fillMaxWidth(), label = { Text("Full name *") }, singleLine = true, shape = MaterialTheme.shapes.medium)
                        BirthField(date) { birth = it.toString() }
                        if (date != null && !adult) Text("FunKick is for people aged ${PlanRules.MIN_AGE} and over.", color = FK.colors.danger)
                        Text("Gender *", style = MaterialTheme.typography.titleSmall)
                        Chips(Gender.entries.map { it.label }, listOfNotNull(gender?.label)) { label -> gender = Gender.entries.first { it.label == label } }
                    }
                    1 -> {
                        Heading("Where do you hang out?", "We use this to show plans close to you.")
                        Chips(Areas, listOf(area)) { area = it }
                        OutlinedTextField(
                            bio, { bio = it.take(140) }, Modifier.fillMaxWidth(), label = { Text("Short bio *") }, minLines = 3,
                            supportingText = { Text("${bio.length}/140 · at least 10") }, shape = MaterialTheme.shapes.medium,
                        )
                    }
                    2 -> {
                        Heading("Pick your kind of weekend", "Choose at least 3. ${interests.size} selected.")
                        Chips(Interests, interests) { interests = if (it in interests) interests - it else interests + it }
                    }
                    else -> Pledge {
                        onDone(
                            start.copy(
                                name = name.trim(), birthDate = date!!, gender = gender!!, area = area,
                                bio = bio.trim(), interests = interests, photoUri = photo,
                            )
                        )
                    }
                }
            }
        }
        Row(Modifier.padding(24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 0) FKButton("Back", { step-- }, kind = ButtonKind.OUTLINE)
            if (step < 3) FKButton("Continue", { step++ }, Modifier.weight(1f), enabled = ready)
        }
    }
}

@Composable
private fun Heading(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.displaySmall)
    Text(body, style = MaterialTheme.typography.bodyLarge, color = FK.colors.stone)
}

@Composable
fun PhotoPicker(user: User, onPicked: (String) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            onPicked(uri.toString())
        }
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.clip(androidx.compose.foundation.shape.CircleShape).kickClick(label = "Choose a photo") { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            key(user.photoUri) { Avatar(user, 96.dp, Modifier.enter(0, 14)) }
            Surface(Modifier.align(Alignment.BottomEnd), shape = androidx.compose.foundation.shape.CircleShape, color = FK.colors.ink) {
                Icon(Icons.Rounded.AddAPhoto, "Choose a photo", Modifier.padding(7.dp).size(18.dp), tint = FK.colors.onInk)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthField(date: LocalDate?, onDate: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton({ open = true }, Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = MaterialTheme.shapes.medium) {
        Text(date?.format(DateTimeFormatter.ofPattern("d MMMM yyyy")) ?: "Date of birth *", color = FK.colors.ink)
    }
    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: LocalDate.now().minusYears(23)).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            yearRange = 1940..LocalDate.now().year,
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let { onDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton({ open = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(options: List<String>, selected: List<String>, onToggle: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val on = option in selected
            val scale by animateFloatAsState(if (on) 1.04f else 1f, Motion.kick(), label = "chip")
            FilterChip(
                selected = on,
                onClick = { onToggle(option) },
                label = { Text(option) },
                leadingIcon = if (on) ({ Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }) else null,
                shape = androidx.compose.foundation.shape.CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = FK.colors.ink, selectedLabelColor = FK.colors.onInk, selectedLeadingIconColor = FK.colors.onInk,
                ),
                modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
            )
        }
    }
}

@Composable
private fun Pledge(onAgree: () -> Unit) {
    Heading("The FunKick pledge", "Everyone agrees to this before joining a plan.")
    listOf(
        "Plans are for groups and good times. No dating, no selling.",
        "We meet at public places.",
        "If I join, I show up. If I can't, I say so early.",
        "I treat every member with respect, and report what isn't right.",
    ).forEachIndexed { i, line ->
        FKCard(Modifier.fillMaxWidth().enter(i)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Check, null, tint = FK.colors.lagoon)
                Spacer(Modifier.width(12.dp))
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    HoldToAgree(onAgree)
}

/** Deliberate consent: hold until the ring completes. Screen readers can activate it directly. */
@Composable
private fun HoldToAgree(onAgree: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var agreed by remember { mutableStateOf(false) }
    fun agree() {
        if (agreed) return
        agreed = true
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onAgree()
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val track = FK.colors.surfaceAlt
        val kick = FK.colors.kick
        Box(
            Modifier.size(104.dp)
                .semantics { role = Role.Button; contentDescription = "I agree to the pledge"; onClick { agree(); true } }
                .pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        val job = scope.launchHold(progress) { agree() }
                        tryAwaitRelease()
                        job.cancel()
                        if (!agreed) scope.launchReset(progress)
                    })
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(track, style = Stroke(8.dp.toPx()), radius = size.minDimension / 2 - 4.dp.toPx())
                drawArc(kick, -90f, 360f * progress.value, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = androidx.compose.ui.geometry.Offset(4.dp.toPx(), 4.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx()))
            }
            KickMark(size = 46.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text("Press and hold to agree", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

private fun CoroutineScope.launchHold(p: Animatable<Float, *>, done: () -> Unit) = launch {
    p.animateTo(1f, tween(1100, easing = LinearEasing))
    done()
}

private fun CoroutineScope.launchReset(p: Animatable<Float, *>) = launch { p.animateTo(0f, tween(250)) }
