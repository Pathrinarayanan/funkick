package com.funkick.app.feature.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.funkick.app.core.data.FunKickRepository
import com.funkick.app.core.data.SettingsStore
import com.funkick.app.core.domain.Discovery
import com.funkick.app.core.domain.Filters
import com.funkick.app.core.model.AppData
import com.funkick.app.core.model.Plan
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

enum class LoadState { LOADING, REFRESHING, READY, ERROR }

data class DiscoverUiState(
    val data: AppData,
    val filters: Filters = Filters(),
    val load: LoadState = LoadState.LOADING,
    val plans: List<Plan> = emptyList(),
    val weekend: List<Plan> = emptyList(),
    val pageSize: Int = PAGE,
    val showMap: Boolean = false,
) {
    val hasMore get() = plans.size > pageSize
}

private const val PAGE = 6

@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val repo: FunKickRepository,
    private val store: SettingsStore,
) : ViewModel() {

    private data class Local(
        val filters: Filters = Filters(),
        val load: LoadState = LoadState.LOADING,
        val pageSize: Int = PAGE,
        val showMap: Boolean = false,
    )

    private val local = MutableStateFlow(Local())

    private fun build(data: AppData, l: Local): DiscoverUiState {
        val now = LocalDateTime.now()
        return DiscoverUiState(
            data, l.filters, l.load,
            plans = Discovery.apply(data, l.filters, now),
            weekend = Discovery.upcoming(data, now).filter { it.start.isBefore(now.plusDays(8)) && !it.isFull }.sortedBy { it.start }.distinctBy { it.venue.name }.take(6),
            pageSize = l.pageSize, showMap = l.showMap,
        )
    }

    val state: StateFlow<DiscoverUiState> = combine(repo.data, local, ::build)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), build(repo.data.value, local.value))

    val recent = store.settings.map { it.recentSearches.toList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init { load(LoadState.LOADING) }

    fun load(kind: LoadState = LoadState.REFRESHING) {
        local.update { it.copy(load = kind) }
        viewModelScope.launch {
            val ok = repo.refresh().isSuccess
            local.update { it.copy(load = if (ok) LoadState.READY else LoadState.ERROR) }
        }
    }

    fun filter(filters: Filters) = local.update { it.copy(filters = filters, pageSize = PAGE) }
    fun toggleMap() = local.update { it.copy(showMap = !it.showMap) }
    fun toggleSave(id: String) = repo.toggleSave(id)

    private var paging = false
    fun loadMore() {
        if (paging || !state.value.hasMore) return
        paging = true
        viewModelScope.launch {
            delay(600)
            local.update { it.copy(pageSize = it.pageSize + PAGE) }
            paging = false
        }
    }

    fun search(query: String) = Discovery.apply(repo.data.value, Filters(), LocalDateTime.now(), query)

    fun remember(query: String) = viewModelScope.launch {
        if (query.isNotBlank()) store.update { s -> s.copy(recentSearches = (listOf(query.trim()) + s.recentSearches).distinct().take(6).toSet()) }
    }.let { }

    fun clearRecent() = viewModelScope.launch { store.update { it.copy(recentSearches = emptySet()) } }.let { }
}
