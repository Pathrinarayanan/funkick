package com.funkick.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("funkick")

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

data class Settings(
    val signedIn: Boolean = false,
    val setupDone: Boolean = false,
    val onboarded: Boolean = false,
    val theme: ThemeMode = ThemeMode.DARK,
    val notifyPlans: Boolean = true,
    val notifyChat: Boolean = true,
    val notifyReminders: Boolean = true,
    val hideArea: Boolean = false,
    val recentSearches: Set<String> = emptySet(),
    /** JSON of the locally edited profile, so it survives restarts. */
    val profile: String? = null,
    /** JSON of an unfinished new plan. */
    val draft: String? = null,
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val signedIn = booleanPreferencesKey("signed_in")
        val setupDone = booleanPreferencesKey("setup_done")
        val onboarded = booleanPreferencesKey("onboarded")
        val theme = stringPreferencesKey("theme")
        val notifyPlans = booleanPreferencesKey("notify_plans")
        val notifyChat = booleanPreferencesKey("notify_chat")
        val notifyReminders = booleanPreferencesKey("notify_reminders")
        val hideArea = booleanPreferencesKey("hide_area")
        val recent = stringSetPreferencesKey("recent_searches")
        val profile = stringPreferencesKey("profile")
        val draft = stringPreferencesKey("draft")
    }

    val settings: Flow<Settings> = context.store.data.map { it.toSettings() }

    private fun Preferences.toSettings() = Settings(
        signedIn = this[Keys.signedIn] ?: false,
        setupDone = this[Keys.setupDone] ?: false,
        onboarded = this[Keys.onboarded] ?: false,
        theme = ThemeMode.entries.firstOrNull { it.name == this[Keys.theme] } ?: ThemeMode.DARK,
        notifyPlans = this[Keys.notifyPlans] ?: true,
        notifyChat = this[Keys.notifyChat] ?: true,
        notifyReminders = this[Keys.notifyReminders] ?: true,
        hideArea = this[Keys.hideArea] ?: false,
        recentSearches = this[Keys.recent] ?: emptySet(),
        profile = this[Keys.profile],
        draft = this[Keys.draft],
    )

    suspend fun update(change: (Settings) -> Settings) {
        context.store.edit { p ->
            val new = change(p.toSettings())
            p[Keys.signedIn] = new.signedIn
            p[Keys.setupDone] = new.setupDone
            p[Keys.onboarded] = new.onboarded
            p[Keys.theme] = new.theme.name
            p[Keys.notifyPlans] = new.notifyPlans
            p[Keys.notifyChat] = new.notifyChat
            p[Keys.notifyReminders] = new.notifyReminders
            p[Keys.hideArea] = new.hideArea
            p[Keys.recent] = new.recentSearches
            val profile = new.profile
            if (profile == null) p.remove(Keys.profile) else p[Keys.profile] = profile
            val draft = new.draft
            if (draft == null) p.remove(Keys.draft) else p[Keys.draft] = draft
        }
    }
}
