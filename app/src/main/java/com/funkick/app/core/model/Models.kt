package com.funkick.app.core.model

import java.time.LocalDate
import java.time.LocalDateTime

enum class Category(val label: String) {
    TRIPS("Trips"), CAFE("Cafe"), SPORTS("Sports"), EVENTS("Events"), MOVIES("Movies"), EXPLORE("Explore")
}

enum class Gender(val label: String) { WOMAN("Woman"), MAN("Man"), NON_BINARY("Non-binary"), UNDISCLOSED("Prefer not to say") }

enum class JoinMode { OPEN, APPROVAL }

enum class PlanStatus { PUBLISHED, CANCELLED, COMPLETED }

data class User(
    val id: String,
    val name: String,
    val birthDate: LocalDate,
    val gender: Gender,
    val area: String,
    val bio: String,
    val interests: List<String>,
    val verified: Boolean,
    val rating: Double,
    val attended: Int,
    val noShows: Int,
    val hosted: Int,
    val photoUri: String? = null,
)

data class Venue(val name: String, val area: String, val x: Float, val y: Float, val distanceKm: Double)

data class Plan(
    val id: String,
    val title: String,
    val category: Category,
    val description: String,
    val venue: Venue,
    val meetingPoint: String,
    val start: LocalDateTime,
    val durationHours: Int,
    val hostId: String,
    val capacity: Int,
    val joinMode: JoinMode,
    val womenOnly: Boolean = false,
    val costPerHead: Int = 0,
    val rules: List<String> = emptyList(),
    val status: PlanStatus = PlanStatus.PUBLISHED,
    /** Crew including the host, in join order. */
    val memberIds: List<String> = listOf(hostId),
    val waitlistIds: List<String> = emptyList(),
    val checkedInIds: Set<String> = emptySet(),
    val joiningClosed: Boolean = false,
    val cancelReason: String? = null,
) {
    val spotsLeft: Int get() = (capacity - memberIds.size).coerceAtLeast(0)
    val isFull: Boolean get() = memberIds.size >= capacity
    val end: LocalDateTime get() = start.plusHours(durationHours.toLong())
}

enum class RequestStatus { PENDING, APPROVED, DECLINED }

data class JoinRequest(
    val id: String,
    val planId: String,
    val userId: String,
    val note: String,
    val at: LocalDateTime,
    val status: RequestStatus = RequestStatus.PENDING,
)

data class Message(
    val id: String,
    val planId: String,
    /** null for system events. */
    val senderId: String?,
    val text: String,
    val at: LocalDateTime,
    val replyToId: String? = null,
    val reactions: Map<String, String> = emptyMap(),
)

data class Review(
    val id: String,
    val planId: String,
    val fromId: String,
    val toId: String,
    val stars: Int,
    val tags: List<String>,
    val comment: String,
    val showedUp: Boolean,
    val at: LocalDateTime,
)

enum class ReportReason(val label: String) {
    FAKE_PROFILE("Fake profile"), HARASSMENT("Harassment or abuse"), DATING("Treating this as dating"),
    SCAM("Scam or selling"), NO_SHOW("Didn't show up"), UNSAFE("Felt unsafe"), OTHER("Something else")
}

data class Report(val targetId: String, val reason: ReportReason, val details: String, val at: LocalDateTime)

enum class NoticeType { APPROVED, DECLINED, REQUEST, JOINED, MESSAGE, CHANGED, CANCELLED, PROMOTED, REMINDER, REVIEW }

data class Notice(
    val id: String,
    val type: NoticeType,
    val title: String,
    val body: String,
    val planId: String,
    val at: LocalDateTime,
    val read: Boolean = false,
)

/** Everything the mock "backend" knows. */
data class AppData(
    val meId: String,
    val users: Map<String, User>,
    val plans: List<Plan>,
    val requests: List<JoinRequest> = emptyList(),
    val messages: List<Message> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val reports: List<Report> = emptyList(),
    val notices: List<Notice> = emptyList(),
    val blockedIds: Set<String> = emptySet(),
    val savedIds: Set<String> = emptySet(),
    val lastReadAt: Map<String, LocalDateTime> = emptyMap(),
    val nextId: Int = 1,
) {
    val me: User get() = users.getValue(meId)
    fun plan(id: String): Plan? = plans.firstOrNull { it.id == id }
}
