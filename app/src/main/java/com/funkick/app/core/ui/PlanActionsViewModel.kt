package com.funkick.app.core.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.funkick.app.core.data.FunKickRepository
import com.funkick.app.core.model.ReportReason
import com.funkick.app.core.model.Review
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One-off outcomes a screen reacts to exactly once. */
sealed interface UiEvent {
    data class Message(val text: String, val undoLeave: String? = null) : UiEvent
    data class Done(val action: String) : UiEvent
}

/** Plan and people actions shared by the detail, host, review and profile screens. */
@HiltViewModel
class PlanActionsViewModel @Inject constructor(private val repo: FunKickRepository) : ViewModel() {
    val data = repo.data

    private val busyState = MutableStateFlow<String?>(null)
    /** Name of the action in flight, so only its own button shows a spinner. */
    val busy = busyState.asStateFlow()

    private val eventChannel = Channel<UiEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    private fun run(action: String, block: suspend () -> Result<Unit>, message: String? = null, undo: String? = null) {
        if (busyState.value != null) return
        busyState.value = action
        viewModelScope.launch {
            block().fold(
                onSuccess = {
                    eventChannel.send(UiEvent.Done(action))
                    if (message != null) eventChannel.send(UiEvent.Message(message, undo))
                },
                onFailure = { eventChannel.send(UiEvent.Message(it.message ?: "Something went wrong")) },
            )
            busyState.value = null
        }
    }

    fun join(id: String) = run("join", { repo.join(id) })
    fun request(id: String, note: String) = run("request", { repo.request(id, note) }, "Request sent to the host")
    fun cancelRequest(id: String) = run("cancelRequest", { repo.cancelRequest(id) }, "Request withdrawn")
    fun joinWaitlist(id: String) = run("waitlist", { repo.joinWaitlist(id) }, "You're on the waitlist")
    fun leaveWaitlist(id: String) = run("leaveWaitlist", { repo.leaveWaitlist(id) }, "Removed from the waitlist")
    fun leave(id: String) = run("leave", { repo.leave(id) }, "You left the plan", undo = id)
    fun undoLeave(id: String) = repo.undoLeave(id)
    fun checkIn(id: String) = run("checkIn", { repo.checkIn(id) })
    fun toggleSave(id: String) = repo.toggleSave(id)
    fun decide(requestId: String, approve: Boolean) = run("decide-$requestId", { repo.decide(requestId, approve) })
    fun approveAll(ids: List<String>) = run("approveAll", {
        ids.fold(Result.success(Unit)) { acc, id -> if (acc.isSuccess) repo.decide(id, true) else acc }
    })
    fun removeMember(planId: String, userId: String) = run("remove", { repo.removeMember(planId, userId) }, "Removed from the crew")
    fun setJoiningClosed(planId: String, closed: Boolean) = repo.setJoiningClosed(planId, closed)
    fun cancelPlan(planId: String, reason: String) = run("cancelPlan", { repo.cancelPlan(planId, reason) }, "Plan cancelled. The crew has been told.")
    fun messageCrew(planId: String, text: String) = repo.send(planId, text)
    fun submitReviews(reviews: List<Review>) = run("review", { repo.submitReviews(reviews) })
    fun block(userId: String) {
        repo.block(userId)
        viewModelScope.launch { eventChannel.send(UiEvent.Message("Blocked. You won't see each other.")) }
    }
    fun unblock(userId: String) = repo.unblock(userId)
    fun report(targetId: String, reason: ReportReason, details: String) =
        run("report", { repo.report(targetId, reason, details) }, "Report sent. Thank you for looking out.")
}
