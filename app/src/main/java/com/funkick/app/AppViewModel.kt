package com.funkick.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.funkick.app.core.data.FunKickRepository
import com.funkick.app.core.data.Settings
import com.funkick.app.core.data.SettingsStore
import com.funkick.app.core.model.Gender
import com.funkick.app.core.model.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import javax.inject.Inject

/** Session, settings and the locally persisted profile. */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: FunKickRepository,
    private val store: SettingsStore,
) : ViewModel() {

    private val state = MutableStateFlow<Settings?>(null)
    /** Null until the first read from disk. */
    val settings = state.asStateFlow()

    init {
        viewModelScope.launch {
            store.settings.first().profile?.let(::restore)
            store.settings.collect { state.value = it }
        }
    }

    val conditions get() = repository.conditions

    val me: User get() = repository.data.value.me

    fun update(change: (Settings) -> Settings) = viewModelScope.launch { store.update(change) }.let { }

    fun onboardingSeen() = update { it.copy(onboarded = true) }
    fun signIn() = update { it.copy(signedIn = true) }
    fun signOut() = update { it.copy(signedIn = false) }

    fun saveProfile(user: User, finishSetup: Boolean = false) {
        repository.updateProfile(user)
        val json = JSONObject()
            .put("name", user.name).put("birth", user.birthDate.toString()).put("gender", user.gender.name)
            .put("area", user.area).put("bio", user.bio).put("interests", JSONArray(user.interests))
            .put("photo", user.photoUri ?: "")
        update { it.copy(profile = json.toString(), setupDone = it.setupDone || finishSetup) }
    }

    fun deleteAccount() {
        repository.reset()
        update { Settings(theme = it.theme, onboarded = false) }
    }

    fun reset(newcomer: Boolean) {
        repository.reset(newcomer)
    }

    private fun restore(raw: String) = runCatching {
        val j = JSONObject(raw)
        val interests = j.getJSONArray("interests")
        repository.updateProfile(
            repository.data.value.me.copy(
                name = j.getString("name"),
                birthDate = LocalDate.parse(j.getString("birth")),
                gender = Gender.valueOf(j.getString("gender")),
                area = j.getString("area"),
                bio = j.getString("bio"),
                interests = List(interests.length()) { interests.getString(it) },
                photoUri = j.getString("photo").ifBlank { null },
            )
        )
    }.let { }
}
