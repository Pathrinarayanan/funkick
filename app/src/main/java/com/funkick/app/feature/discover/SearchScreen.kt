package com.funkick.app.feature.discover

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.core.designsystem.FK
import com.funkick.app.core.ui.EmptyState
import com.funkick.app.core.ui.PlanCard
import com.funkick.app.navigation.NavActions
import com.funkick.app.navigation.sharedKick
import kotlinx.coroutines.delay

private val Trending = listOf("Marina", "Football", "Coffee", "Kayaking", "Heritage", "Pondy")

@Composable
fun SearchScreen(nav: NavActions, vm: DiscoverViewModel = hiltViewModel()) {
    var query by rememberSaveable { mutableStateOf("") }
    val recent by vm.recent.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (query.isEmpty()) { delay(300); runCatching { focus.requestFocus() } } }
    val results = remember(query, state.data) { if (query.isBlank()) emptyList() else vm.search(query) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(nav::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            OutlinedTextField(
                query, { query = it }, Modifier.weight(1f).focusRequester(focus).sharedKick("search"),
                placeholder = { Text("Search plans and places") }, singleLine = true,
                shape = androidx.compose.foundation.shape.CircleShape,
                trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Rounded.Close, "Clear search") } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.remember(query) }),
            )
        }
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (query.isBlank()) {
                if (recent.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Recent", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            TextButton(vm::clearRecent) { Text("Clear") }
                        }
                    }
                    items(recent) { Suggestion(it, Icons.Rounded.History) { query = it } }
                }
                item { Text("Trending this week", style = MaterialTheme.typography.titleMedium) }
                items(Trending) { Suggestion(it, Icons.Rounded.LocalFireDepartment) { query = it; vm.remember(it) } }
            } else if (results.isEmpty()) {
                item { EmptyState("No plans for \"$query\"", "Try a place, an activity or an area.") }
            } else {
                items(results, key = { it.id }) { plan ->
                    PlanCard(plan, state.data, "search", { vm.remember(query); nav.plan(plan.id, "search") }, { vm.toggleSave(plan.id) }, Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun Suggestion(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, color = androidx.compose.ui.graphics.Color.Transparent) {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = FK.colors.stone)
            Spacer(Modifier.width(14.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
