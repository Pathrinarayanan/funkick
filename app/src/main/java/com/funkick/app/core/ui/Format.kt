package com.funkick.app.core.ui

import com.funkick.app.core.model.Plan
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

fun LocalDate.friendly(today: LocalDate = LocalDate.now()): String = when (this) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    today.minusDays(1) -> "Yesterday"
    else -> format(dayFormat)
}

fun LocalDateTime.clock(): String = format(timeFormat)

fun LocalDateTime.friendly(): String = "${toLocalDate().friendly()} · ${clock()}"

fun LocalDateTime.ago(now: LocalDateTime = LocalDateTime.now()): String {
    val d = Duration.between(this, now)
    return when {
        d.toMinutes() < 1 -> "now"
        d.toHours() < 1 -> "${d.toMinutes()}m"
        d.toDays() < 1 -> "${d.toHours()}h"
        else -> "${d.toDays()}d"
    }
}

val Plan.costLabel: String get() = if (costPerHead == 0) "Free" else "₹$costPerHead each"

val Plan.spotsLabel: String
    get() = when {
        isFull -> "Full · waitlist open"
        spotsLeft == 1 -> "1 spot left"
        else -> "$spotsLeft spots left"
    }
