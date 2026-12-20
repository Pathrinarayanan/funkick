package com.funkick.app.feature.entry

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.funkick.app.core.designsystem.*
import com.funkick.app.core.ui.ButtonKind
import com.funkick.app.core.ui.FKButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val DEMO_CODE = "123456"

@Composable
fun AuthScreen(onSignedIn: () -> Unit) {
    var phone by rememberSaveable { mutableStateOf("") }
    var codeStep by rememberSaveable { mutableStateOf(false) }
    BackHandler(codeStep) { codeStep = false }

    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(24.dp)) {
        Wordmark(Modifier.enter())
        AnimatedContent(
            codeStep,
            transitionSpec = {
                val dir = if (targetState) 1 else -1
                (slideInHorizontally { it * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir } + fadeOut())
            },
            label = "auth",
        ) { entering ->
            if (entering) CodeStep(phone, onBack = { codeStep = false }, onSignedIn)
            else PhoneStep(phone, { phone = it }, onSend = { codeStep = true }, onSignedIn)
        }
    }
}

@Composable
private fun PhoneStep(phone: String, onPhone: (String) -> Unit, onSend: () -> Unit, onSignedIn: () -> Unit) {
    val scope = rememberCoroutineScope()
    var sending by remember { mutableStateOf(false) }
    var google by remember { mutableStateOf(false) }
    val valid = phone.length == 10
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(48.dp))
        Text("Your weekend starts here", style = MaterialTheme.typography.displayMedium, modifier = Modifier.enter(1))
        Spacer(Modifier.height(10.dp))
        Text("Sign in with your mobile number. We never show it to anyone.", style = MaterialTheme.typography.bodyLarge, color = FK.colors.stone, modifier = Modifier.enter(2))
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(
            value = phone,
            onValueChange = { v -> onPhone(v.filter(Char::isDigit).take(10)) },
            label = { Text("Mobile number") },
            prefix = { Text("+91 ") },
            singleLine = true,
            supportingText = { Text(if (phone.isNotEmpty() && !valid) "Enter all 10 digits" else "Demo: any 10 digits work") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().enter(3),
        )
        Spacer(Modifier.height(12.dp))
        FKButton("Send code", { scope.launch { sending = true; delay(800); sending = false; onSend() } }, Modifier.fillMaxWidth().enter(4), enabled = valid, loading = sending)
        Spacer(Modifier.weight(1f))
        FKButton("Continue with Google", { scope.launch { google = true; delay(900); onSignedIn() } }, Modifier.fillMaxWidth().enter(5), kind = ButtonKind.OUTLINE, loading = google)
    }
}

@Composable
private fun CodeStep(phone: String, onBack: () -> Unit, onSignedIn: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var errors by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(30) }
    var round by remember { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(round) { seconds = 30; while (seconds > 0) { delay(1000); seconds-- } }
    LaunchedEffect(Unit) { delay(350); runCatching { focus.requestFocus() } }

    fun verify(value: String) = scope.launch {
        checking = true
        delay(600)
        checking = false
        if (value == DEMO_CODE) {
            success = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(700)
            onSignedIn()
        } else {
            wrong = true
            errors++
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(48.dp))
        Text("Enter the code", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(10.dp))
        Text("Sent to +91 $phone. Demo code: $DEMO_CODE", style = MaterialTheme.typography.bodyLarge, color = FK.colors.stone)
        TextButton(onBack) { Text("Change number") }
        Spacer(Modifier.height(16.dp))
        BasicTextField(
            value = code,
            onValueChange = { v ->
                if (checking || success) return@BasicTextField
                code = v.filter(Char::isDigit).take(6)
                wrong = false
                if (code.length == 6) verify(code)
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.focusRequester(focus).shake(errors).semantics { contentDescription = "6 digit code" },
            decorationBox = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(6) { i ->
                        val digit = code.getOrNull(i)?.toString().orEmpty()
                        val pop by animateFloatAsState(if (digit.isEmpty()) 0.94f else 1f, Motion.kick(), label = "pop")
                        val edge = when {
                            wrong -> FK.colors.danger
                            success -> FK.colors.success
                            i == code.length -> FK.colors.kick
                            else -> FK.colors.line
                        }
                        Box(
                            Modifier.weight(1f).height(60.dp).graphicsLayer { scaleX = pop; scaleY = pop }
                                .background(FK.colors.surface, RoundedCornerShape(14.dp))
                                .border(1.5.dp, edge, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) { Text(digit, style = MaterialTheme.typography.headlineMedium) }
                    }
                }
            },
        )
        Spacer(Modifier.height(16.dp))
        AnimatedVisibility(wrong) { Text("That code doesn't match. Try again.", color = FK.colors.danger) }
        AnimatedVisibility(success, enter = scaleIn(Motion.kick()) + fadeIn()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, null, tint = FK.colors.success)
                Spacer(Modifier.width(8.dp))
                Text("Verified", color = FK.colors.success, style = MaterialTheme.typography.titleSmall)
            }
        }
        if (checking) LinearProgressIndicator(Modifier.fillMaxWidth())
        TextButton(onClick = { round++; code = ""; wrong = false }, enabled = seconds == 0) {
            Text(if (seconds > 0) "Resend code in ${seconds}s" else "Resend code")
        }
    }
}
