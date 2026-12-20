package com.funkick.app.feature.plans

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.model.Review
import com.funkick.app.core.model.User
import com.funkick.app.core.ui.*
import com.funkick.app.feature.entry.Chips
import com.funkick.app.navigation.NavActions
import kotlinx.coroutines.delay
import java.time.LocalDateTime

private val ReviewTags = listOf("Punctual", "Friendly", "Great host", "Great energy")

private data class Rating(val showedUp: Boolean = true, val stars: Int = 0, val tags: List<String> = emptyList(), val comment: String = "") {
    val done get() = !showedUp || stars > 0
}

@Composable
fun ReviewScreen(planId: String, nav: NavActions, vm: PlanActionsViewModel = hiltViewModel()) {
    val data by vm.data.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val plan = data.plan(planId)
    var sent by remember { mutableStateOf(false) }
    val ratings = remember { mutableStateMapOf<String, Rating>() }
    LaunchedEffect(Unit) { vm.events.collect { if (it is UiEvent.Done && it.action == "review") sent = true } }

    val allowed = plan != null && data.meId in plan.memberIds && PlanRules.isOver(plan, LocalDateTime.now())
    val already = data.reviews.filter { it.planId == planId && it.fromId == data.meId }.map { it.toId }.toSet()
    val people = if (allowed) plan!!.memberIds.filter { it != data.meId && it !in already && it !in data.blockedIds }.map { data.users.getValue(it) } else emptyList()

    AnimatedContent(sent, transitionSpec = { (scaleIn(Motion.kick(), 0.8f) + fadeIn()) togetherWith fadeOut() }, label = "review") { thanks ->
        if (thanks) Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                KickMark(size = 110.dp)
                Spacer(Modifier.height(16.dp))
                Text("Thanks!", style = MaterialTheme.typography.displayMedium)
                Text("Honest ratings keep every crew safe.", color = FK.colors.stone)
                Spacer(Modifier.height(24.dp))
                FKButton("Done", nav::back)
            }
            Confetti(3, Modifier.fillMaxSize())
        } else Column(Modifier.fillMaxSize().imePadding()) {
            FKTopBar("Rate your crew", nav::back)
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (!allowed) item { EmptyState("Not yet", "You can rate a crew after the plan has finished.") }
                else if (people.isEmpty()) item { EmptyState("All done", "You've already rated this crew.") }
                items(people, key = { it.id }) { user ->
                    RatingCard(user, user.id == plan!!.hostId, ratings[user.id] ?: Rating()) { ratings[user.id] = it }
                }
            }
            val ready = ratings.filterValues { it.done && (it.stars > 0 || !it.showedUp) }
            if (people.isNotEmpty()) FKButton(
                if (ready.isEmpty()) "Rate at least one person" else "Submit ${ready.size} of ${people.size}",
                {
                    vm.submitReviews(ready.map { (id, r) ->
                        Review("v-$planId-$id", planId, data.meId, id, r.stars.coerceAtLeast(1), r.tags, r.comment.trim(), r.showedUp, LocalDateTime.now())
                    })
                },
                Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), enabled = ready.isNotEmpty(), loading = busy == "review",
            )
        }
    }
}

@Composable
private fun RatingCard(user: User, isHost: Boolean, rating: Rating, change: (Rating) -> Unit) {
    FKCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(user, 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(user.name, style = MaterialTheme.typography.titleMedium)
                    if (isHost) Text("Host", style = MaterialTheme.typography.labelMedium, color = FK.colors.kick)
                }
                Text("Showed up", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(8.dp))
                Switch(rating.showedUp, { change(rating.copy(showedUp = it)) })
            }
            AnimatedVisibility(rating.showedUp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stars(rating.stars) { change(rating.copy(stars = it)) }
                    AnimatedVisibility(rating.stars > 0) {
                        Column {
                            Chips(ReviewTags, rating.tags) { t -> change(rating.copy(tags = if (t in rating.tags) rating.tags - t else rating.tags + t)) }
                            OutlinedTextField(rating.comment, { change(rating.copy(comment = it.take(200))) }, Modifier.fillMaxWidth(), label = { Text("Comment (optional)") }, shape = MaterialTheme.shapes.medium)
                        }
                    }
                }
            }
        }
    }
}

/** Stars fill one after another with a small overshoot. */
@Composable
private fun Stars(value: Int, pick: (Int) -> Unit) {
    Row {
        for (i in 1..5) {
            var lit by remember { mutableStateOf(false) }
            LaunchedEffect(value) { if (i <= value) { delay(i * 60L); lit = true } else lit = false }
            val scale by animateFloatAsState(if (lit) 1.15f else 1f, Motion.kick(), label = "star")
            IconButton({ pick(i) }) {
                Icon(
                    if (lit) Icons.Rounded.Star else Icons.Rounded.StarOutline, "$i stars",
                    Modifier.size(32.dp).graphicsLayer { scaleX = scale; scaleY = scale }, tint = if (lit) FK.colors.gold else FK.colors.stone,
                )
            }
        }
    }
}
