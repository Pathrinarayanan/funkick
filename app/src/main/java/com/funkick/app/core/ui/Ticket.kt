package com.funkick.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.funkick.app.core.designsystem.Satoshi
import com.funkick.app.core.model.Plan
import java.time.format.DateTimeFormatter
import java.util.Locale

val TicketPaper = Color(0xFFF7F1E6)
val TicketInk = Color(0xFF17130F)
val TicketAccent = Color(0xFFD9430B)

private const val NOTCH = 34f

/** A rounded card with half-circles bitten out where it tears. */
private fun notched(top: Boolean, bottom: Boolean) = GenericShape { size, _ ->
    val card = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(NOTCH * 1.6f))) }
    val holes = Path().apply {
        fun hole(x: Float, y: Float) = addOval(Rect(Offset(x, y), NOTCH))
        if (top) { hole(0f, 0f); hole(size.width, 0f) }
        if (bottom) { hole(0f, size.height); hole(size.width, size.height) }
    }
    addPath(Path.combine(PathOperation.Difference, card, holes))
}

private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

/** The main body of the ticket. */
@Composable
fun TicketBody(plan: Plan, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().clip(notched(top = false, bottom = true)).background(TicketPaper).padding(22.dp)) {
        Row {
            Text("FUNKICK · CREW PASS", Modifier.weight(1f), color = TicketAccent, style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp)
            Text("#${plan.id.uppercase()}", color = TicketInk.copy(alpha = 0.5f), style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(10.dp))
        Text(plan.title, color = TicketInk, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(16.dp))
        Row {
            Field("DATE", plan.start.toLocalDate().format(dayFmt), Modifier.weight(1.2f))
            Field("TIME", plan.start.clock(), Modifier.weight(1f))
            Field("COST", if (plan.costPerHead == 0) "Free" else "₹${plan.costPerHead}", Modifier.weight(0.7f))
        }
        Spacer(Modifier.height(12.dp))
        Field("MEET AT", "${plan.meetingPoint}, ${plan.venue.area}", Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
    }
}

/** The tear-off part below the perforation. */
@Composable
fun TicketStub(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Box(modifier.fillMaxWidth().clip(notched(top = true, bottom = false)).background(TicketPaper)) {
        Canvas(Modifier.fillMaxWidth().height(1.dp).padding(horizontal = 20.dp)) {
            drawLine(TicketInk.copy(alpha = 0.3f), Offset.Zero, Offset(size.width, 0f), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f)))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

/** Decorative barcode, stable per plan. */
@Composable
fun Barcode(seed: String, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val random = kotlin.random.Random(seed.hashCode())
        var x = 0f
        while (x < size.width) {
            val bar = (1 + random.nextInt(3)) * 1.5.dp.toPx()
            drawRect(TicketInk, Offset(x, 0f), androidx.compose.ui.geometry.Size(bar.coerceAtMost(size.width - x), size.height))
            x += bar + (1 + random.nextInt(2)) * 1.5.dp.toPx()
        }
    }
}

@Composable
private fun Field(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = TicketInk.copy(alpha = 0.5f), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.5.sp)
        Text(value, color = TicketInk, fontFamily = Satoshi, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
