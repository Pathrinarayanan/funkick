package com.funkick.app.core.domain

import com.funkick.app.core.model.*
import java.time.DayOfWeek
import java.time.LocalDateTime

enum class DateFilter(val label: String) { ANY("Any time"), TODAY("Today"), SATURDAY("Saturday"), SUNDAY("Sunday") }

enum class SortBy(val label: String) { SOONEST("Soonest"), NEARBY("Nearby"), POPULAR("Popular") }

data class Filters(
    val category: Category? = null,
    val date: DateFilter = DateFilter.ANY,
    val maxKm: Int? = null,
    val joinMode: JoinMode? = null,
    val womenOnly: Boolean = false,
    val freeOnly: Boolean = false,
    val sort: SortBy = SortBy.SOONEST,
) {
    /** Number of choices made inside the filter sheet. */
    val activeCount: Int
        get() = listOf(date != DateFilter.ANY, maxKm != null, joinMode != null, womenOnly, freeOnly).count { it }
}

object Discovery {
    fun upcoming(data: AppData, now: LocalDateTime) =
        PlanRules.visiblePlans(data).filter { it.status == PlanStatus.PUBLISHED && it.end.isAfter(now) }

    fun apply(data: AppData, filters: Filters, now: LocalDateTime, query: String = ""): List<Plan> {
        val words = query.trim().lowercase().split(' ').filter { it.isNotBlank() }
        val matches = upcoming(data, now).filter { p ->
            val text = "${p.title} ${p.category.label} ${p.venue.name} ${p.venue.area} ${p.description}".lowercase()
            (filters.category == null || p.category == filters.category) &&
                when (filters.date) {
                    DateFilter.ANY -> true
                    DateFilter.TODAY -> p.start.toLocalDate() == now.toLocalDate()
                    DateFilter.SATURDAY -> p.start.dayOfWeek == DayOfWeek.SATURDAY
                    DateFilter.SUNDAY -> p.start.dayOfWeek == DayOfWeek.SUNDAY
                } &&
                (filters.maxKm == null || p.venue.distanceKm <= filters.maxKm) &&
                (filters.joinMode == null || p.joinMode == filters.joinMode) &&
                (!filters.womenOnly || p.womenOnly) &&
                (!filters.freeOnly || p.costPerHead == 0) &&
                words.all { it in text }
        }
        return when (filters.sort) {
            SortBy.SOONEST -> matches.sortedBy { it.start }
            SortBy.NEARBY -> matches.sortedBy { it.venue.distanceKm }
            SortBy.POPULAR -> matches.sortedByDescending { it.memberIds.size + it.waitlistIds.size }
        }
    }
}
