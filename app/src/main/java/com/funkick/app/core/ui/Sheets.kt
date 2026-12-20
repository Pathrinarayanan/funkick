package com.funkick.app.core.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.funkick.app.core.designsystem.FK
import com.funkick.app.core.model.ReportReason

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FKSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FK.colors.surface,
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/** Reason, optional detail, and an immediate block option. */
@Composable
fun ReportSheet(subject: String, onDismiss: () -> Unit, onSubmit: (ReportReason, String, alsoBlock: Boolean) -> Unit) {
    var reason by remember { mutableStateOf<ReportReason?>(null) }
    var details by remember { mutableStateOf("") }
    var block by remember { mutableStateOf(false) }
    FKSheet(onDismiss) {
        Text("Report $subject", style = MaterialTheme.typography.headlineSmall)
        Text("Only our safety team sees this.", style = MaterialTheme.typography.bodyMedium, color = FK.colors.stone)
        ReportReason.entries.forEach { r ->
            Surface(onClick = { reason = r }, color = androidx.compose.ui.graphics.Color.Transparent) {
                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    RadioButton(reason == r, onClick = { reason = r })
                    Text(r.label)
                }
            }
        }
        OutlinedTextField(details, { details = it.take(300) }, Modifier.fillMaxWidth(), label = { Text("Details (optional)") }, shape = MaterialTheme.shapes.medium)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Checkbox(block, { block = it })
            Text("Also block this person")
        }
        FKButton("Send report", { onSubmit(reason!!, details, block) }, Modifier.fillMaxWidth(), enabled = reason != null)
    }
}

@Composable
fun ConfirmDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onConfirm) { Text(confirm, color = FK.colors.danger) } },
        dismissButton = { TextButton(onDismiss) { Text("Keep it") } },
        containerColor = FK.colors.surface,
    )
}
