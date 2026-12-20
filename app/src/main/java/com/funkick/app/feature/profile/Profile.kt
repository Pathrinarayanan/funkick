package com.funkick.app.feature.profile

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.funkick.app.core.data.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.domain.firstName
import com.funkick.app.core.model.AppData
import com.funkick.app.core.model.PlanStatus
import com.funkick.app.core.model.User
import com.funkick.app.core.ui.*
import com.funkick.app.feature.entry.BottomBarSpace
import com.funkick.app.navigation.NavActions
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period

@HiltViewModel
class SettingsViewModel @Inject constructor(store: SettingsStore) : ViewModel() {
    val hideArea = store.settings.map { it.hideArea }
}

@Composable
fun ProfileTab(nav: NavActions, vm: PlanActionsViewModel = hiltViewModel(), settings: SettingsViewModel = hiltViewModel()) {
    val hideArea by settings.hideArea.collectAsStateWithLifecycle(false)
    val data by vm.data.collectAsStateWithLifecycle()
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, BottomBarSpace),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Profile", Modifier.weight(1f), style = MaterialTheme.typography.displaySmall)
                IconButton(nav::settings) { Icon(Icons.Rounded.Settings, "Settings") }
            }
        }
        profileBody(data.me, data, hideArea)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FKButton("Edit profile", nav::editProfile, Modifier.fillMaxWidth(), ButtonKind.INK, Icons.Rounded.Edit)
                FKButton("Safety centre", nav::safety, Modifier.fillMaxWidth(), ButtonKind.OUTLINE, Icons.Rounded.Shield)
            }
        }
    }
}

@Composable
fun UserProfileScreen(id: String, nav: NavActions, vm: PlanActionsViewModel = hiltViewModel()) {
    val data by vm.data.collectAsStateWithLifecycle()
    val user = data.users[id]
    val snackbar = remember { SnackbarHostState() }
    var reporting by remember { mutableStateOf(false) }
    var blocking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.events.collect { if (it is UiEvent.Message) snackbar.showSnackbar(it.text) } }
    Scaffold(
        topBar = { FKTopBar(user?.name?.firstName() ?: "Profile", nav::back) },
        snackbarHost = { SnackbarHost(snackbar) }, containerColor = FK.colors.sand,
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (user == null) item { EmptyState("Member not found", "This account no longer exists.") }
            else if (id in data.blockedIds) item {
                EmptyState("You've blocked ${user.name.firstName()}", "You won't see each other's plans or messages.", action = "Unblock", onAction = { vm.unblock(id) })
            } else {
                profileBody(user, data)
                if (id != data.meId) item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FKButton("Report", { reporting = true }, Modifier.weight(1f), ButtonKind.DANGER, Icons.Rounded.Flag)
                        FKButton("Block", { blocking = true }, Modifier.weight(1f), ButtonKind.DANGER, Icons.Rounded.Block)
                    }
                }
            }
        }
    }
    if (user != null && reporting) ReportSheet(user.name.firstName(), { reporting = false }) { reason, details, block ->
        reporting = false
        vm.report(id, reason, details)
        if (block) vm.block(id)
    }
    if (user != null && blocking) ConfirmDialog("Block ${user.name.firstName()}?", "You won't see each other. They aren't told.", "Block", { blocking = false; vm.block(id) }) { blocking = false }
}

/** Trust first: verification, show-up rate and history lead; the photo stays small. */
private fun androidx.compose.foundation.lazy.LazyListScope.profileBody(user: User, data: AppData, hideArea: Boolean = false) {
    val now = LocalDateTime.now()
    val reviews = data.reviews.filter { it.toId == user.id && it.fromId !in data.blockedIds }.sortedByDescending { it.at }
    item("who") {
        Row(Modifier.enter(0), verticalAlignment = Alignment.CenterVertically) {
            Avatar(user, 76.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(user.name, style = MaterialTheme.typography.headlineSmall)
                    if (user.verified) { Spacer(Modifier.width(6.dp)); VerifiedMark(20.dp) }
                }
                val age = Period.between(user.birthDate, LocalDate.now()).years
                Text(if (hideArea) "$age" else "$age · ${user.area}", color = FK.colors.stone)
                Tag(
                    if (user.verified) "Verified member" else "Not verified yet",
                    color = if (user.verified) FK.colors.lagoon else FK.colors.stone, icon = Icons.Rounded.VerifiedUser,
                )
            }
        }
    }
    item("stats") {
        FKCard(Modifier.fillMaxWidth().enter(1)) {
            Row(Modifier.padding(vertical = 18.dp)) {
                Stat(PlanRules.reliability(user), "%", "Show-up rate", Modifier.weight(1f))
                Stat(user.hosted, "", "Hosted", Modifier.weight(1f))
                Stat(user.attended, "", "Attended", Modifier.weight(1f))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("%.1f".format(user.rating), style = MaterialTheme.typography.headlineSmall, color = FK.colors.gold)
                    Text("Rating", style = MaterialTheme.typography.labelSmall, color = FK.colors.stone)
                }
            }
        }
    }
    if (user.hosted >= 10) item("tier") { Tag("Trusted host", color = FK.colors.gold, icon = Icons.Rounded.WorkspacePremium) }
    item("bio") {
        Column(Modifier.enter(2), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(user.bio, style = MaterialTheme.typography.bodyLarge)
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                user.interests.forEach { Tag(it, color = FK.colors.ink) }
            }
        }
    }
    val upcoming = data.plans.filter { it.hostId == user.id && it.status == PlanStatus.PUBLISHED && it.end.isAfter(now) }
    if (upcoming.isNotEmpty()) item("hosting") { Text("Hosting ${upcoming.size} upcoming ${if (upcoming.size == 1) "plan" else "plans"}", style = MaterialTheme.typography.titleSmall, color = FK.colors.lagoon) }
    item("reviewTitle") { SectionTitle("Reviews") }
    if (reviews.isEmpty()) item("noReviews") { Text("No reviews yet. They arrive after a plan.", color = FK.colors.stone) }
    items(reviews, key = { it.id }) { review ->
        val from = data.users.getValue(review.fromId)
        FKCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(from, 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(from.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    RatingText(review.stars.toDouble())
                }
                if (review.comment.isNotBlank()) Text(review.comment, style = MaterialTheme.typography.bodyMedium)
                if (review.tags.isNotEmpty()) Text(review.tags.joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = FK.colors.lagoon)
            }
        }
    }
}

@Composable
private fun Stat(value: Int, suffix: String, label: String, modifier: Modifier) {
    var target by remember { mutableIntStateOf(0) }
    LaunchedEffect(value) { target = value }
    val shown by animateFloatAsState(target.toFloat(), tween(800, easing = Motion.EaseOut), label = label)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${shown.toInt()}$suffix", style = MaterialTheme.typography.headlineSmall)
        Text(label, style = MaterialTheme.typography.labelSmall, color = FK.colors.stone, textAlign = TextAlign.Center)
    }
}
