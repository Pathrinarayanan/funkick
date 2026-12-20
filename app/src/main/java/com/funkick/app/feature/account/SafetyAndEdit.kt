package com.funkick.app.feature.account

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.funkick.app.AppViewModel
import com.funkick.app.core.designsystem.FK
import com.funkick.app.core.designsystem.enter
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.ui.*
import com.funkick.app.feature.entry.Areas
import com.funkick.app.feature.entry.BirthField
import com.funkick.app.feature.entry.Chips
import com.funkick.app.feature.entry.Interests
import com.funkick.app.feature.entry.PhotoPicker
import com.funkick.app.navigation.NavActions
import java.time.LocalDate

private val Tips = listOf(
    Triple(Icons.Rounded.Groups, "Stick with the crew", "Meet at the public meeting point and stay with the group."),
    Triple(Icons.Rounded.Share, "Share your plan", "Send the details to someone you trust before you head out."),
    Triple(Icons.Rounded.Payments, "Guard your money", "Never send advance payments or share OTPs or bank details."),
    Triple(Icons.Rounded.DirectionsBus, "Own your ride", "Arrange your own way home, especially late in the day."),
    Triple(Icons.Rounded.Flag, "Speak up", "Report anything that feels like dating, selling or pressure."),
)

@Composable
fun SafetyScreen(nav: NavActions, vm: PlanActionsViewModel = hiltViewModel()) {
    val data by vm.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        FKTopBar("Safety centre", nav::back)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Tips.forEachIndexed { i, (icon, title, body) ->
                FKCard(Modifier.fillMaxWidth().enter(i)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = FK.colors.lagoon)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleSmall)
                            Text(body, style = MaterialTheme.typography.bodySmall, color = FK.colors.stone)
                        }
                    }
                }
            }
            FKButton("Emergency: call 112", { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))) }, Modifier.fillMaxWidth(), ButtonKind.DANGER, Icons.Rounded.Call)
            SectionTitle("Blocked members", Modifier.padding(top = 12.dp))
            if (data.blockedIds.isEmpty()) Text("You haven't blocked anyone.", color = FK.colors.stone)
            data.blockedIds.forEach { id ->
                val user = data.users.getValue(id)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(user, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(user.name, Modifier.weight(1f))
                    TextButton({ vm.unblock(id) }) { Text("Unblock") }
                }
            }
        }
    }
}

@Composable
fun EditProfileScreen(nav: NavActions, app: AppViewModel) {
    val me = remember { app.me }
    var name by rememberSaveable { mutableStateOf(me.name) }
    var birth by rememberSaveable { mutableStateOf(me.birthDate.toString()) }
    var area by rememberSaveable { mutableStateOf(me.area) }
    var bio by rememberSaveable { mutableStateOf(me.bio) }
    var interests by rememberSaveable { mutableStateOf(me.interests) }
    var photo by rememberSaveable { mutableStateOf(me.photoUri) }
    val date = LocalDate.parse(birth)
    val valid = name.trim().length >= 2 && PlanRules.isAdult(date, LocalDate.now()) && bio.trim().length >= 10 && interests.size >= 3

    Column(Modifier.fillMaxSize().imePadding()) {
        FKTopBar("Edit profile", nav::back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            PhotoPicker(me.copy(name = name, photoUri = photo)) { photo = it }
            OutlinedTextField(name, { name = it.take(40) }, Modifier.fillMaxWidth(), label = { Text("Full name") }, singleLine = true, shape = MaterialTheme.shapes.medium)
            BirthField(date) { birth = it.toString() }
            if (!PlanRules.isAdult(date, LocalDate.now())) Text("You must be 18 or over.", color = FK.colors.danger)
            OutlinedTextField(bio, { bio = it.take(140) }, Modifier.fillMaxWidth(), label = { Text("Short bio") }, minLines = 3, supportingText = { Text("${bio.length}/140") }, shape = MaterialTheme.shapes.medium)
            Text("Area", style = MaterialTheme.typography.titleSmall)
            Chips(Areas, listOf(area)) { area = it }
            Text("Interests (at least 3)", style = MaterialTheme.typography.titleSmall)
            Chips(Interests, interests) { interests = if (it in interests) interests - it else interests + it }
        }
        FKButton(
            "Save",
            {
                app.saveProfile(me.copy(name = name.trim(), birthDate = date, area = area, bio = bio.trim(), interests = interests, photoUri = photo))
                nav.back()
            },
            Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), enabled = valid,
        )
    }
}
