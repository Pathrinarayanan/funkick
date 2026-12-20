package com.funkick.app.feature.account

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.AppViewModel
import com.funkick.app.BuildConfig
import com.funkick.app.core.data.ThemeMode
import com.funkick.app.core.designsystem.FK
import com.funkick.app.core.ui.*
import com.funkick.app.navigation.LocalThemeReveal
import com.funkick.app.navigation.NavActions

@Composable
fun SettingsScreen(nav: NavActions, app: AppViewModel) {
    val settings by app.settings.collectAsStateWithLifecycle()
    val s = settings ?: return
    var taps by remember { mutableIntStateOf(0) }
    var dev by remember { mutableStateOf(false) }
    var deleteStep by remember { mutableIntStateOf(0) }
    var help by remember { mutableStateOf(false) }
    var credits by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        FKTopBar("Settings", nav::back)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Header("Appearance")
            val reveal = LocalThemeReveal.current
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    var centre by remember { mutableStateOf(Offset.Zero) }
                    FilterChip(
                        s.theme == mode, { reveal(centre) { app.update { it.copy(theme = mode) } } }, { Text(mode.label) },
                        modifier = Modifier.onGloballyPositioned { centre = it.boundsInRoot().center },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FK.colors.ink, selectedLabelColor = FK.colors.onInk),
                    )
                }
            }
            Header("Notifications")
            Toggle("Plan updates", "Approvals, changes and cancellations", s.notifyPlans) { on -> app.update { it.copy(notifyPlans = on) } }
            Toggle("Crew chat", "New messages", s.notifyChat) { on -> app.update { it.copy(notifyChat = on) } }
            Toggle("Reminders", "Before a plan starts", s.notifyReminders) { on -> app.update { it.copy(notifyReminders = on) } }
            Header("Privacy and safety")
            Toggle("Hide my area", "Don't show my neighbourhood on my profile", s.hideArea) { on -> app.update { it.copy(hideArea = on) } }
            Link("Safety centre and blocked members", nav::safety)
            Link("Help and community guidelines") { help = true }
            Link("Photo credits") { credits = true }
            Header("Account")
            Link("Log out") { app.signOut() }
            TextButton({ deleteStep = 1 }) { Text("Delete account", color = FK.colors.danger) }
            TextButton({
                taps++
                if (taps >= 7) { dev = true; taps = 0 }
                else if (taps >= 4) Toast.makeText(context, "${7 - taps} more for developer menu", Toast.LENGTH_SHORT).show()
            }, Modifier.align(Alignment.CenterHorizontally)) { Text("FunKick ${BuildConfig.VERSION_NAME}", color = FK.colors.stone) }
        }
    }

    if (deleteStep == 1) ConfirmDialog("Delete your account?", "Your profile, plans and chats are removed.", "Continue", { deleteStep = 2 }) { deleteStep = 0 }
    if (deleteStep == 2) ConfirmDialog("Are you absolutely sure?", "This can't be undone.", "Delete forever", { deleteStep = 0; app.deleteAccount() }) { deleteStep = 0 }
    if (help) FKSheet({ help = false }) {
        Text("How FunKick works", style = MaterialTheme.typography.headlineSmall)
        listOf(
            "Every plan is a group of three or more.",
            "Chat lives inside a plan. There are no private messages.",
            "Meet at the public meeting point. Check in when you arrive.",
            "Rate your crew afterwards. Show-up rates are visible to everyone.",
            "No dating, selling or recruiting. Report anything that feels off.",
        ).forEach { Text("• $it") }
    }
    if (credits) FKSheet({ credits = false }) {
        Text("Photo credits", style = MaterialTheme.typography.headlineSmall)
        Text("From Wikimedia Commons, resized.", color = FK.colors.stone)
        PhotoCredits.forEach {
            Text("${it.title}\n${it.author} · ${it.licence}\n${it.page}", style = MaterialTheme.typography.bodySmall)
        }
    }
    if (dev) DevMenu(app) { dev = false }
}

@Composable
private fun DevMenu(app: AppViewModel, onClose: () -> Unit) {
    val conditions by app.conditions.collectAsStateWithLifecycle()
    FKSheet(onClose) {
        Text("Developer menu", style = MaterialTheme.typography.headlineSmall)
        Toggle("Slow network", "2.5 s delay on requests", conditions.slow) { on -> app.conditions.value = conditions.copy(slow = on) }
        Toggle("Fail requests", "Every request errors", conditions.failing) { on -> app.conditions.value = conditions.copy(failing = on) }
        FKButton("Reset demo data", { app.reset(false); onClose() }, Modifier.fillMaxWidth(), ButtonKind.INK)
        FKButton("Start as a newcomer", { app.reset(true); onClose() }, Modifier.fillMaxWidth(), ButtonKind.OUTLINE)
    }
}

@Composable
private fun Header(text: String) =
    Text(text, Modifier.padding(top = 18.dp, bottom = 4.dp), style = MaterialTheme.typography.titleMedium)

@Composable
private fun Toggle(title: String, body: String, on: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(body, style = MaterialTheme.typography.bodySmall, color = FK.colors.stone)
        }
        Switch(on, change)
    }
}

@Composable
private fun Link(title: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Icon(Icons.Rounded.ChevronRight, null, tint = FK.colors.stone)
        }
    }
}
