package com.funkick.app.core.data

import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.domain.firstName
import com.funkick.app.core.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Single source of truth for the app. A Spring Boot backed implementation can replace
 * [MockFunKickRepository] through one Hilt binding.
 */
interface FunKickRepository {
    val data: StateFlow<AppData>
    val typing: StateFlow<Map<String, String>>
    val conditions: MutableStateFlow<NetworkConditions>

    suspend fun refresh(): Result<Unit>
    suspend fun join(planId: String): Result<Unit>
    suspend fun request(planId: String, note: String): Result<Unit>
    suspend fun cancelRequest(planId: String): Result<Unit>
    suspend fun joinWaitlist(planId: String): Result<Unit>
    suspend fun leaveWaitlist(planId: String): Result<Unit>
    suspend fun leave(planId: String): Result<Unit>
    fun undoLeave(planId: String)
    suspend fun removeMember(planId: String, userId: String): Result<Unit>
    suspend fun decide(requestId: String, approve: Boolean): Result<Unit>
    suspend fun publish(draft: Plan): Result<String>
    suspend fun cancelPlan(planId: String, reason: String): Result<Unit>
    fun setJoiningClosed(planId: String, closed: Boolean)
    suspend fun checkIn(planId: String): Result<Unit>
    suspend fun submitReviews(reviews: List<Review>): Result<Unit>
    fun send(planId: String, text: String, replyToId: String? = null)
    fun react(messageId: String, emoji: String)
    fun markRead(planId: String)
    fun toggleSave(planId: String)
    fun block(userId: String)
    fun unblock(userId: String)
    suspend fun report(targetId: String, reason: ReportReason, details: String): Result<Unit>
    fun markNoticeRead(id: String)
    fun dismissNotice(id: String)
    fun markAllNoticesRead()
    fun updateProfile(user: User)
    fun reset(newcomer: Boolean = false)
}

/** Knobs exposed in the hidden developer menu. */
data class NetworkConditions(val slow: Boolean = false, val failing: Boolean = false)

class MockFunKickRepository(
    private val scope: CoroutineScope,
    private val clock: () -> LocalDateTime = LocalDateTime::now,
    private val latency: LongRange = 300L..700L,
) : FunKickRepository {

    private val state = MutableStateFlow(SeedData.data(clock()))
    override val data: StateFlow<AppData> = state.asStateFlow()

    private val typingState = MutableStateFlow<Map<String, String>>(emptyMap())
    override val typing = typingState.asStateFlow()

    override val conditions = MutableStateFlow(NetworkConditions())

    private var beforeLeave: Plan? = null

    private suspend fun network() {
        val c = conditions.value
        if (latency.last > 0) delay(if (c.slow) 2500L else latency.random())
        if (c.failing) throw IllegalStateException("No connection. Check your network and try again.")
    }

    /** Runs a mutation after the fake round trip; rule violations surface as a failed Result. */
    private suspend fun mutate(change: (AppData) -> AppData): Result<Unit> = runCatching {
        network()
        state.update(change)
    }

    override suspend fun refresh() = runCatching { network() }

    override suspend fun join(planId: String) = mutate { PlanRules.join(it, planId, clock()) }

    override suspend fun request(planId: String, note: String): Result<Unit> {
        val result = mutate { PlanRules.request(it, planId, note, clock()) }
        if (result.isSuccess) simulateHostApproval(planId)
        return result
    }

    /** Demo behaviour: the other host approves a few seconds later. */
    private fun simulateHostApproval(planId: String) {
        scope.launch {
            delay(9000)
            val mine = state.value.requests.firstOrNull {
                it.planId == planId && it.userId == state.value.meId && it.status == RequestStatus.PENDING
            } ?: return@launch
            state.update { runCatching { PlanRules.decide(it, mine.id, true, clock()) }.getOrDefault(it) }
        }
    }

    override suspend fun cancelRequest(planId: String) = mutate { PlanRules.cancelRequest(it, planId) }
    override suspend fun joinWaitlist(planId: String) = mutate { PlanRules.joinWaitlist(it, planId, clock()) }
    override suspend fun leaveWaitlist(planId: String) = mutate { PlanRules.leaveWaitlist(it, planId) }

    override suspend fun leave(planId: String): Result<Unit> {
        beforeLeave = state.value.plan(planId)
        return mutate { PlanRules.removeMember(it, planId, it.meId, clock()) }
    }

    override fun undoLeave(planId: String) {
        val old = beforeLeave?.takeIf { it.id == planId } ?: return
        beforeLeave = null
        state.update { d -> d.copy(plans = d.plans.map { if (it.id == planId) old else it }) }
    }

    override suspend fun removeMember(planId: String, userId: String) =
        mutate { PlanRules.removeMember(it, planId, userId, clock()) }

    override suspend fun decide(requestId: String, approve: Boolean) =
        mutate { PlanRules.decide(it, requestId, approve, clock()) }

    override suspend fun publish(draft: Plan): Result<String> = runCatching {
        network()
        val (next, id) = PlanRules.publish(state.value, draft, clock())
        state.value = next
        id
    }

    override suspend fun cancelPlan(planId: String, reason: String) =
        mutate { PlanRules.cancelPlan(it, planId, reason, clock()) }

    override fun setJoiningClosed(planId: String, closed: Boolean) = state.update { d ->
        d.copy(plans = d.plans.map { if (it.id == planId) it.copy(joiningClosed = closed) else it })
    }

    override suspend fun checkIn(planId: String): Result<Unit> {
        val result = mutate { PlanRules.checkIn(it, planId, it.meId, clock()) }
        if (result.isSuccess) scope.launch {
            state.value.plan(planId)?.memberIds?.filter { it != state.value.meId }?.forEach { id ->
                delay(1600)
                state.update { runCatching { PlanRules.checkIn(it, planId, id, clock()) }.getOrDefault(it) }
            }
        }
        return result
    }

    override suspend fun submitReviews(reviews: List<Review>) = mutate { start ->
        reviews.fold(start) { d, r -> PlanRules.review(d, r) }
    }

    override fun send(planId: String, text: String, replyToId: String?) {
        if (text.isBlank()) return
        state.update {
            it.copy(
                messages = it.messages + Message("m${it.nextId}", planId, it.meId, text.trim(), clock(), replyToId),
                nextId = it.nextId + 1,
                lastReadAt = it.lastReadAt + (planId to clock()),
            )
        }
        simulateReply(planId)
    }

    private val replies = listOf(
        "Sounds good!", "I'm in. See you there.", "Works for me.", "Noted, thanks for the heads up.",
        "Can't wait for this one.", "I'll reach ten minutes early.", "Great idea.",
    )

    private fun simulateReply(planId: String) {
        val snapshot = state.value
        val others = snapshot.plan(planId)?.memberIds.orEmpty().filter { it != snapshot.meId && it !in snapshot.blockedIds }
        val who = others.randomOrNull() ?: return
        scope.launch {
            delay(900)
            typingState.update { it + (planId to snapshot.users.getValue(who).name.firstName()) }
            delay(1800)
            typingState.update { it - planId }
            state.update {
                if (who in it.blockedIds) return@update it
                val text = replies.random()
                val notice = Notice(
                    "n${it.nextId}", NoticeType.MESSAGE, "${it.users.getValue(who).name.firstName()} in ${it.plan(planId)?.title}",
                    text, planId, clock(),
                )
                it.copy(
                    messages = it.messages + Message("m${it.nextId}", planId, who, text, clock()),
                    // One inbox row per crew chat, always the latest.
                    notices = listOf(notice) + it.notices.filterNot { n -> n.type == NoticeType.MESSAGE && n.planId == planId },
                    nextId = it.nextId + 1,
                )
            }
        }
    }

    override fun react(messageId: String, emoji: String) = state.update { d ->
        d.copy(messages = d.messages.map {
            if (it.id != messageId) it
            else if (it.reactions[d.meId] == emoji) it.copy(reactions = it.reactions - d.meId)
            else it.copy(reactions = it.reactions + (d.meId to emoji))
        })
    }

    override fun markRead(planId: String) = state.update { d ->
        d.copy(
            lastReadAt = d.lastReadAt + (planId to clock()),
            notices = d.notices.map { if (it.type == NoticeType.MESSAGE && it.planId == planId) it.copy(read = true) else it },
        )
    }

    override fun toggleSave(planId: String) = state.update {
        it.copy(savedIds = if (planId in it.savedIds) it.savedIds - planId else it.savedIds + planId)
    }

    override fun block(userId: String) = state.update { PlanRules.block(it, userId, clock()) }
    override fun unblock(userId: String) = state.update { it.copy(blockedIds = it.blockedIds - userId) }

    override suspend fun report(targetId: String, reason: ReportReason, details: String) =
        mutate { it.copy(reports = it.reports + Report(targetId, reason, details, clock())) }

    override fun markNoticeRead(id: String) =
        state.update { d -> d.copy(notices = d.notices.map { if (it.id == id) it.copy(read = true) else it }) }

    override fun dismissNotice(id: String) = state.update { d -> d.copy(notices = d.notices.filterNot { it.id == id }) }
    override fun markAllNoticesRead() = state.update { d -> d.copy(notices = d.notices.map { it.copy(read = true) }) }

    override fun updateProfile(user: User) = state.update { it.copy(users = it.users + (it.meId to user.copy(id = it.meId))) }

    override fun reset(newcomer: Boolean) {
        val fresh = SeedData.data(clock())
        state.value = if (!newcomer) fresh else fresh.copy(
            users = fresh.users + (fresh.meId to fresh.me.copy(attended = 0, noShows = 0, hosted = 0, verified = false)),
            plans = fresh.plans.filterNot { it.hostId == fresh.meId }.map { it.copy(memberIds = it.memberIds - fresh.meId) },
            requests = emptyList(), notices = emptyList(), reviews = fresh.reviews.filterNot { it.toId == fresh.meId },
            savedIds = emptySet(),
        )
    }
}

