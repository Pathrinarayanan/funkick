package com.funkick.app.core.domain

import com.funkick.app.core.model.*
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period

/** What the primary button on a plan should offer the current user. */
enum class CtaState { HOST, JOIN, REQUEST, PENDING, JOINED, WAITLIST, ON_WAITLIST, CLOSED, CHECK_IN, CHECKED_IN, CANCELLED, COMPLETED, NOT_ELIGIBLE }

class RuleException(message: String) : Exception(message)

/**
 * The core product rules, as pure functions over [AppData] so they can be unit tested
 * and later mirrored by a real backend.
 */
object PlanRules {
    const val MIN_CAPACITY = 3
    const val MAX_CAPACITY = 30
    const val MIN_AGE = 18
    private val CHECK_IN_WINDOW: Duration = Duration.ofHours(1)

    fun isAdult(birth: LocalDate, today: LocalDate) = Period.between(birth, today).years >= MIN_AGE

    /** Show-up rate in percent; newcomers start at 100. */
    fun reliability(user: User): Int {
        val total = user.attended + user.noShows
        return if (total == 0) 100 else Math.round(user.attended * 100f / total)
    }

    fun isLive(plan: Plan, now: LocalDateTime) =
        plan.status == PlanStatus.PUBLISHED && !now.isBefore(plan.start) && now.isBefore(plan.end)

    fun isOver(plan: Plan, now: LocalDateTime) =
        plan.status == PlanStatus.COMPLETED || (plan.status == PlanStatus.PUBLISHED && !now.isBefore(plan.end))

    fun checkInOpen(plan: Plan, now: LocalDateTime) =
        plan.status == PlanStatus.PUBLISHED && !now.isBefore(plan.start.minus(CHECK_IN_WINDOW)) && now.isBefore(plan.end)

    fun ctaState(data: AppData, plan: Plan, now: LocalDateTime): CtaState {
        val me = data.meId
        val member = me in plan.memberIds
        return when {
            plan.status == PlanStatus.CANCELLED -> CtaState.CANCELLED
            isOver(plan, now) -> CtaState.COMPLETED
            member && checkInOpen(plan, now) -> if (me in plan.checkedInIds) CtaState.CHECKED_IN else CtaState.CHECK_IN
            plan.hostId == me -> CtaState.HOST
            member -> CtaState.JOINED
            plan.womenOnly && data.me.gender != Gender.WOMAN -> CtaState.NOT_ELIGIBLE
            data.requests.any { it.planId == plan.id && it.userId == me && it.status == RequestStatus.PENDING } -> CtaState.PENDING
            me in plan.waitlistIds -> CtaState.ON_WAITLIST
            plan.joiningClosed || !now.isBefore(plan.start) -> CtaState.CLOSED
            plan.isFull -> CtaState.WAITLIST
            plan.joinMode == JoinMode.APPROVAL -> CtaState.REQUEST
            else -> CtaState.JOIN
        }
    }

    fun join(data: AppData, planId: String, now: LocalDateTime): AppData {
        val plan = data.require(planId)
        if (ctaState(data, plan, now) != CtaState.JOIN) throw RuleException("This plan can't be joined right now")
        val me = data.me
        return data.update(plan.copy(memberIds = plan.memberIds + me.id))
            .system(planId, "${me.name.firstName()} joined the crew", now)
            .notice(NoticeType.JOINED, "You're in!", "${plan.title} is on your calendar.", planId, now)
    }

    fun request(data: AppData, planId: String, note: String, now: LocalDateTime): AppData {
        val plan = data.require(planId)
        if (ctaState(data, plan, now) != CtaState.REQUEST) throw RuleException("Requests aren't open for this plan")
        val id = "r${data.nextId}"
        return data.copy(
            requests = data.requests + JoinRequest(id, planId, data.meId, note.trim(), now),
            nextId = data.nextId + 1,
        )
    }

    fun cancelRequest(data: AppData, planId: String) = data.copy(
        requests = data.requests.filterNot {
            it.planId == planId && it.userId == data.meId && it.status == RequestStatus.PENDING
        }
    )

    fun joinWaitlist(data: AppData, planId: String, now: LocalDateTime): AppData {
        val plan = data.require(planId)
        if (ctaState(data, plan, now) != CtaState.WAITLIST) throw RuleException("Waitlist isn't available")
        return data.update(plan.copy(waitlistIds = plan.waitlistIds + data.meId))
    }

    fun leaveWaitlist(data: AppData, planId: String): AppData {
        val plan = data.require(planId)
        return data.update(plan.copy(waitlistIds = plan.waitlistIds - data.meId))
    }

    /** Removes [userId] (leave or host removal) and promotes the first person waiting. */
    fun removeMember(data: AppData, planId: String, userId: String, now: LocalDateTime): AppData {
        val plan = data.require(planId)
        if (userId == plan.hostId) throw RuleException("The host can't leave. Cancel the plan instead.")
        if (userId !in plan.memberIds) return data
        var members = plan.memberIds - userId
        var waitlist = plan.waitlistIds
        val promoted = waitlist.firstOrNull()?.takeIf { members.size < plan.capacity }
        if (promoted != null) {
            members = members + promoted
            waitlist = waitlist - promoted
        }
        var next = data.update(plan.copy(memberIds = members, waitlistIds = waitlist, checkedInIds = plan.checkedInIds - userId))
            .system(planId, "${data.users.getValue(userId).name.firstName()} left the crew", now)
        if (promoted != null) {
            next = next.system(planId, "${data.users.getValue(promoted).name.firstName()} moved off the waitlist", now)
            if (promoted == data.meId) {
                next = next.notice(NoticeType.PROMOTED, "A spot opened up", "You're now in ${plan.title}.", planId, now)
            }
        }
        return next
    }

    fun decide(data: AppData, requestId: String, approve: Boolean, now: LocalDateTime): AppData {
        val request = data.requests.firstOrNull { it.id == requestId && it.status == RequestStatus.PENDING }
            ?: return data
        val plan = data.require(request.planId)
        if (approve && plan.isFull) throw RuleException("The crew is full. Raise the limit first.")
        val status = if (approve) RequestStatus.APPROVED else RequestStatus.DECLINED
        var next = data.copy(requests = data.requests.map { if (it.id == requestId) it.copy(status = status) else it })
        if (approve && request.userId !in plan.memberIds) {
            next = next.update(plan.copy(memberIds = plan.memberIds + request.userId))
                .system(plan.id, "${data.users.getValue(request.userId).name.firstName()} joined the crew", now)
        }
        if (request.userId == data.meId) {
            next = if (approve) next.notice(NoticeType.APPROVED, "Request approved", "You're in ${plan.title}.", plan.id, now)
            else next.notice(NoticeType.DECLINED, "Request declined", "${plan.title} went with another crew.", plan.id, now)
        }
        return next
    }

    fun validate(plan: Plan, now: LocalDateTime): String? = when {
        plan.title.trim().length < 5 -> "Give your plan a title of at least 5 characters"
        plan.description.trim().length < 20 -> "Describe the plan in at least 20 characters"
        plan.meetingPoint.isBlank() -> "Add a public meeting point"
        !plan.start.isAfter(now) -> "Pick a time in the future"
        plan.capacity !in MIN_CAPACITY..MAX_CAPACITY -> "Crews are $MIN_CAPACITY to $MAX_CAPACITY people"
        plan.capacity < plan.memberIds.size -> "The limit can't be below the current crew"
        else -> null
    }

    /** Creates a new plan or saves edits to one the current user hosts. */
    fun publish(data: AppData, draft: Plan, now: LocalDateTime): Pair<AppData, String> {
        val existing = data.plan(draft.id)
        val candidate = if (existing == null) {
            draft.copy(id = "p${data.nextId}", hostId = data.meId, memberIds = listOf(data.meId))
        } else {
            if (existing.hostId != data.meId) throw RuleException("Only the host can edit this plan")
            draft.copy(memberIds = existing.memberIds, waitlistIds = existing.waitlistIds, hostId = existing.hostId)
        }
        validate(candidate, now)?.let { throw RuleException(it) }
        if (candidate.womenOnly && data.me.gender != Gender.WOMAN) throw RuleException("Only women can host women-only plans")
        val next = if (existing == null) {
            data.copy(
                plans = data.plans + candidate,
                users = data.users + (data.meId to data.me.copy(hosted = data.me.hosted + 1)),
                nextId = data.nextId + 1,
            ).system(candidate.id, "${data.me.name.firstName()} kicked off this plan", now)
        } else {
            data.update(candidate).system(candidate.id, "The host updated the plan details", now)
        }
        return next to candidate.id
    }

    fun cancelPlan(data: AppData, planId: String, reason: String, now: LocalDateTime): AppData {
        val plan = data.require(planId)
        if (plan.hostId != data.meId) throw RuleException("Only the host can cancel")
        return data.update(plan.copy(status = PlanStatus.CANCELLED, cancelReason = reason.trim()))
            .copy(requests = data.requests.filterNot { it.planId == planId && it.status == RequestStatus.PENDING })
            .system(planId, "The host cancelled this plan", now)
            .notice(NoticeType.CANCELLED, "Plan cancelled", "${plan.title}: everyone has been told.", planId, now)
    }

    fun checkIn(data: AppData, planId: String, userId: String, now: LocalDateTime): AppData {
        val plan = data.require(planId)
        if (userId !in plan.memberIds || !checkInOpen(plan, now)) throw RuleException("Check-in isn't open yet")
        if (userId in plan.checkedInIds) return data
        return data.update(plan.copy(checkedInIds = plan.checkedInIds + userId))
            .system(planId, "${data.users.getValue(userId).name.firstName()} checked in", now)
    }

    /** One review per person per plan. Updates the reviewed person's rating and show-up record. */
    fun review(data: AppData, review: Review): AppData {
        if (data.reviews.any { it.planId == review.planId && it.fromId == review.fromId && it.toId == review.toId }) return data
        val target = data.users.getValue(review.toId)
        val count = data.reviews.count { it.toId == review.toId } + target.attended
        val rating = if (review.showedUp) (target.rating * count + review.stars) / (count + 1) else target.rating
        val updated = target.copy(
            rating = rating,
            attended = target.attended + if (review.showedUp) 1 else 0,
            noShows = target.noShows + if (review.showedUp) 0 else 1,
        )
        return data.copy(reviews = data.reviews + review, users = data.users + (target.id to updated))
    }

    /** Blocking hides the person everywhere and takes them out of anything you host. */
    fun block(data: AppData, userId: String, now: LocalDateTime): AppData {
        if (userId == data.meId) return data
        var next = data.copy(blockedIds = data.blockedIds + userId)
        next.plans.filter { it.hostId == next.meId && userId in it.memberIds && !isOver(it, now) }
            .forEach { next = removeMember(next, it.id, userId, now) }
        return next.copy(requests = next.requests.filterNot { it.userId == userId && it.status == RequestStatus.PENDING })
    }

    /** Chat messages from other people that arrived since the user last opened this crew chat. */
    fun unread(data: AppData, planId: String): Int {
        val since = data.lastReadAt[planId]
        return data.messages.count {
            it.planId == planId && it.senderId != null && it.senderId != data.meId &&
                it.senderId !in data.blockedIds && (since == null || it.at.isAfter(since))
        }
    }

    /** Join requests waiting on plans the current user hosts. */
    fun pendingForMe(data: AppData): List<JoinRequest> {
        val mine = data.plans.filter { it.hostId == data.meId && it.status == PlanStatus.PUBLISHED }.map { it.id }.toSet()
        return data.requests.filter { it.status == RequestStatus.PENDING && it.planId in mine }
    }

    /** Plans the current user should be able to see: nothing hosted by someone they blocked. */
    fun visiblePlans(data: AppData) = data.plans.filterNot { it.hostId in data.blockedIds }

    private fun AppData.require(planId: String) = plan(planId) ?: throw RuleException("That plan no longer exists")

    private fun AppData.update(plan: Plan) = copy(plans = plans.map { if (it.id == plan.id) plan else it })

    private fun AppData.system(planId: String, text: String, now: LocalDateTime) =
        copy(messages = messages + Message("m$nextId", planId, null, text, now), nextId = nextId + 1)

    private fun AppData.notice(type: NoticeType, title: String, body: String, planId: String, now: LocalDateTime) =
        copy(notices = listOf(Notice("n$nextId", type, title, body, planId, now)) + notices, nextId = nextId + 1)
}

fun String.firstName(): String = substringBefore(' ')
