package com.funkick.app.feature.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.domain.firstName
import com.funkick.app.core.model.AppData
import com.funkick.app.core.model.Plan
import com.funkick.app.core.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The signature moment: the ticket flips in, "YOU'RE IN" is stamped on it,
 * the stub tears away and you land in the crew.
 */
@Composable
fun JoinMoment(plan: Plan, data: AppData, onChat: () -> Unit, onClose: () -> Unit) {
    val backdrop = remember { Animatable(0f) }
    val ticket = remember { Animatable(0f) }
    val stamp = remember { Animatable(0f) }
    val tear = remember { Animatable(0f) }
    val crew = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    var confetti by remember { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    BackHandler(onBack = onClose)

    LaunchedEffect(Unit) {
        launch { backdrop.animateTo(1f, tween(350)) }
        ticket.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 110f))
        delay(250)
        stamp.animateTo(1f, tween(190))
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        launch { shake.snapTo(14f); shake.animateTo(0f, spring(dampingRatio = 0.25f, stiffness = Spring.StiffnessMedium)) }
        confetti = 11
        delay(550)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        launch { tear.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 90f)) }
        delay(350)
        crew.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 180f))
    }

    val members = plan.memberIds.map { data.users.getValue(it) }
    Box(Modifier.fillMaxSize().pointerInput(Unit) {}) {
        PlanCover(plan, Modifier.fillMaxSize().blur(28.dp).graphicsLayer { alpha = backdrop.value })
        Box(Modifier.fillMaxSize().background(Color(0xFF0B0C0F).copy(alpha = 0.64f * backdrop.value)))
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.graphicsLayer {
                    translationY = (1f - ticket.value) * 900.dp.toPx()
                    translationX = shake.value
                    rotationX = (1f - ticket.value) * 55f
                    rotationZ = -3f * (1f - tear.value) * ticket.value
                    cameraDistance = 14f * density
                },
            ) {
                Box {
                    TicketBody(plan)
                    if (stamp.value > 0f) Text(
                        "YOU'RE IN",
                        Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-30).dp)
                            .graphicsLayer {
                                val s = 3.2f - 2.2f * stamp.value
                                scaleX = s; scaleY = s; alpha = stamp.value
                            }
                            .rotate(-14f).border(4.dp, TicketAccent, MaterialTheme.shapes.small).padding(horizontal = 14.dp, vertical = 6.dp),
                        color = TicketAccent, style = MaterialTheme.typography.headlineMedium, letterSpacing = 2.sp,
                    )
                }
                TicketStub(
                    Modifier.graphicsLayer {
                        translationY = tear.value * 46.dp.toPx()
                        translationX = tear.value * 10.dp.toPx()
                        rotationZ = tear.value * 7f
                    },
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("ADMIT ONE", color = TicketInk, style = MaterialTheme.typography.titleMedium, letterSpacing = 3.sp)
                        Text(data.me.name, color = TicketInk.copy(alpha = 0.6f), style = MaterialTheme.typography.bodyMedium)
                    }
                    Barcode(plan.id, Modifier.size(110.dp, 40.dp))
                }
            }
            Spacer(Modifier.height(64.dp))
            Row(horizontalArrangement = Arrangement.spacedBy((-10).dp), verticalAlignment = Alignment.CenterVertically) {
                members.filter { it.id != data.meId }.take(5).forEach { Avatar(it, 46.dp, Modifier.graphicsLayer { alpha = backdrop.value }, ring = Color(0xFF0B0C0F)) }
                // You drop into the crew from above.
                Avatar(
                    data.me, 58.dp,
                    Modifier.graphicsLayer {
                        translationY = (1f - crew.value) * -260.dp.toPx()
                        alpha = crew.value.coerceIn(0f, 1f)
                        val s = 1f + (1f - crew.value).coerceAtLeast(0f)
                        scaleX = s; scaleY = s
                    },
                    ring = Color(0xFFFF7A45),
                )
            }
            Spacer(Modifier.height(16.dp))
            val others = members.filter { it.id != data.meId }
            Column(Modifier.graphicsLayer { alpha = crew.value.coerceIn(0f, 1f) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("You're part of the crew", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(
                    "${others.take(2).joinToString(" and ") { it.name.firstName() }} can't wait to meet you",
                    style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f),
                )
                Spacer(Modifier.height(24.dp))
                FKButton("Say hello to the crew", onChat, Modifier.fillMaxWidth())
                TextButton(onClose) { Text("Back to plan", color = Color.White.copy(alpha = 0.8f)) }
            }
        }
        Confetti(confetti, Modifier.fillMaxSize())
    }
}
