package com.funkick.app.feature.create

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.funkick.app.core.data.FunKickRepository
import com.funkick.app.core.data.SeedData
import com.funkick.app.core.data.SettingsStore
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

val HouseRules = listOf("Meet at the public meeting point", "Split costs fairly", "Tell the host if you can't make it", "Be on time", "Beginners welcome", "Bring your own water")

data class Draft(
    val step: Int = 0,
    val category: Category? = null,
    val title: String = "",
    val description: String = "",
    val date: LocalDate = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.SATURDAY)),
    val time: LocalTime = LocalTime.of(10, 0),
    val hours: Int = 2,
    val venue: String = "",
    val meetingPoint: String = "",
    val capacity: Int = 6,
    val joinMode: JoinMode = JoinMode.APPROVAL,
    val womenOnly: Boolean = false,
    val cost: String = "",
    val rules: List<String> = HouseRules.take(3),
) {
    fun toPlan(id: String, hostId: String) = Plan(
        id = id, title = title.trim(), category = category ?: Category.EXPLORE, description = description.trim(),
        venue = SeedData.venues.firstOrNull { it.name == venue } ?: SeedData.venues.first(),
        meetingPoint = meetingPoint.trim(), start = LocalDateTime.of(date, time), durationHours = hours,
        hostId = hostId, capacity = capacity, joinMode = joinMode, womenOnly = womenOnly,
        costPerHead = cost.toIntOrNull() ?: 0, rules = rules,
    )

    /** Whether the current step has what it needs to move on. */
    fun stepReady(now: LocalDateTime) = when (step) {
        0 -> category != null
        1 -> title.trim().length >= 5 && description.trim().length >= 20
        2 -> venue.isNotEmpty() && meetingPoint.isNotBlank() && LocalDateTime.of(date, time).isAfter(now)
        else -> true
    }
}

data class CreateUiState(
    val draft: Draft = Draft(),
    val editingId: String? = null,
    val publishing: Boolean = false,
    val publishedId: String? = null,
    val error: String? = null,
    val minCapacity: Int = PlanRules.MIN_CAPACITY,
)

@HiltViewModel
class CreateViewModel @Inject constructor(
    private val repo: FunKickRepository,
    private val store: SettingsStore,
    handle: SavedStateHandle,
) : ViewModel() {
    private val editingId: String? = handle["planId"]
    private val editing = editingId?.let { repo.data.value.plan(it) }
    val me: User get() = repo.data.value.me

    private val mutable = MutableStateFlow(
        CreateUiState(
            draft = editing?.let {
                Draft(
                    1, it.category, it.title, it.description, it.start.toLocalDate(), it.start.toLocalTime(), it.durationHours,
                    it.venue.name, it.meetingPoint, it.capacity, it.joinMode, it.womenOnly,
                    if (it.costPerHead == 0) "" else it.costPerHead.toString(), it.rules,
                )
            } ?: Draft(),
            editingId = editing?.id,
            minCapacity = maxOf(PlanRules.MIN_CAPACITY, editing?.memberIds?.size ?: 0),
        )
    )
    val state = mutable.asStateFlow()

    init {
        if (editing == null) viewModelScope.launch {
            store.settings.first().draft?.let(::decode)?.let { saved -> mutable.update { it.copy(draft = saved) } }
        }
    }

    fun edit(change: (Draft) -> Draft) {
        mutable.update { it.copy(draft = change(it.draft), error = null) }
        if (editing == null) viewModelScope.launch {
            val json = encode(mutable.value.draft)
            store.update { it.copy(draft = json) }
        }
    }

    fun discard() = edit { Draft() }

    fun publish() {
        if (mutable.value.publishing) return
        mutable.update { it.copy(publishing = true, error = null) }
        viewModelScope.launch {
            val plan = mutable.value.draft.toPlan(editing?.id.orEmpty(), repo.data.value.meId)
            repo.publish(plan).fold(
                onSuccess = { id ->
                    if (editing == null) store.update { it.copy(draft = null) }
                    mutable.update { it.copy(publishing = false, publishedId = id) }
                },
                onFailure = { e -> mutable.update { it.copy(publishing = false, error = e.message) } },
            )
        }
    }

    private fun encode(d: Draft) = JSONObject()
        .put("step", d.step).put("category", d.category?.name ?: "").put("title", d.title).put("description", d.description)
        .put("date", d.date.toString()).put("time", d.time.toString()).put("hours", d.hours).put("venue", d.venue)
        .put("meet", d.meetingPoint).put("capacity", d.capacity).put("mode", d.joinMode.name).put("women", d.womenOnly)
        .put("cost", d.cost).put("rules", d.rules.joinToString("|")).toString()

    private fun decode(raw: String): Draft? = runCatching {
        val j = JSONObject(raw)
        val date = LocalDate.parse(j.getString("date"))
        Draft(
            j.getInt("step"), Category.entries.firstOrNull { it.name == j.getString("category") }, j.getString("title"),
            j.getString("description"), if (date.isBefore(LocalDate.now())) Draft().date else date,
            LocalTime.parse(j.getString("time")), j.getInt("hours"), j.getString("venue"), j.getString("meet"),
            j.getInt("capacity"), JoinMode.valueOf(j.getString("mode")), j.getBoolean("women"), j.getString("cost"),
            j.getString("rules").split("|").filter { it.isNotBlank() },
        )
    }.getOrNull()
}
