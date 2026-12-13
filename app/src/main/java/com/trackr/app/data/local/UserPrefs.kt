package com.trackr.app.data.local

import android.content.Context
import com.trackr.app.domain.model.ReleaseDate
import com.trackr.app.domain.model.change
import com.trackr.app.data.repository.Showcase
import kotlinx.coroutines.flow.first
import com.trackr.app.ui.theme.Personalization
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore("trackr_prefs")

@Singleton
class UserPrefs @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val designKey = stringPreferencesKey("personalization")
    private val format = Json { ignoreUnknownKeys = true }
    val design = ctx.dataStore.data.map { prefs ->
        prefs[designKey]?.let { runCatching { format.decodeFromString<Personalization>(it) }.getOrNull() } ?: Personalization()
    }
    suspend fun setDesign(value: Personalization) = ctx.dataStore.edit { it[designKey] = format.encodeToString(value) }

    suspend fun showcase(id: String): Showcase? = ctx.dataStore.data.first()[stringPreferencesKey("showcase_$id")]?.let {
        runCatching { format.decodeFromString<Showcase>(it) }.getOrNull()
    }

    suspend fun clearPublishedShowcase(userId: String) {
        ctx.dataStore.edit { it.remove(stringPreferencesKey("showcase_$userId")) }
    }

    suspend fun saveShowcase(value: Showcase) = ctx.dataStore.edit {
        it[stringPreferencesKey("showcase_${value.userId}")] = format.encodeToString(value)
    }

    private fun parseDates(raw: String?): List<ReleaseDate> = raw?.let {
        runCatching { format.decodeFromString<List<ReleaseDate>>(it) }.getOrNull()
    }.orEmpty()

    fun dates(user: String) = ctx.dataStore.data.map { parseDates(it[stringPreferencesKey("dates_$user")]) }

    suspend fun changeDate(user: String, value: ReleaseDate, remove: Boolean) = ctx.dataStore.edit {
        val key = stringPreferencesKey("dates_$user")
        it[key] = format.encodeToString(parseDates(it[key]).change(value, remove))
    }

    /** These are personal data. Keep only device-wide display preferences after signing out. */
    suspend fun clearCompanionData() {
        ctx.dataStore.edit { data ->
            data.asMap().keys.filter { it.name.startsWith("dates_") || it.name.startsWith("showcase_") }
                .forEach { data.remove(stringPreferencesKey(it.name)) }
        }
    }

    private val recentKey = stringPreferencesKey("recent_searches")
    private val styleKey = stringPreferencesKey("app_style")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val airingKey = booleanPreferencesKey("airing_enabled")
    private val updateCheckedKey = longPreferencesKey("update_last_check")
    private val updateDismissedKey = stringPreferencesKey("update_dismissed")
    private val notificationsAskedKey = booleanPreferencesKey("notifications_asked")
    private val updateNotifiedKey = stringPreferencesKey("update_notified")
    private val socialAlertsKey = booleanPreferencesKey("social_alerts")
    private val socialSinceKey = longPreferencesKey("social_alerts_since")
    private val sep = "\u001F"

    val recentSearches: Flow<List<String>> = ctx.dataStore.data.map { p ->
        p[recentKey]?.split(sep)?.filter { it.isNotBlank() }.orEmpty()
    }

    val appStyle: Flow<AppStyle> = ctx.dataStore.data.map { prefs ->
        AppStyle.entries.firstOrNull { it.name == prefs[styleKey] } ?: AppStyle.CINEMA
    }

    suspend fun setAppStyle(style: AppStyle) = ctx.dataStore.edit { it[styleKey] = style.name }

    val themeMode: Flow<ThemeMode> = ctx.dataStore.data.map { p ->
        p[themeKey]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK
    }

    /** Master switch for new-episode alerts; on by default. */
    val airingEnabled: Flow<Boolean> = ctx.dataStore.data.map { it[airingKey] ?: true }

    suspend fun setAiringEnabled(on: Boolean) = ctx.dataStore.edit { it[airingKey] = on }

    suspend fun addRecent(query: String, max: Int = 8) {
        val q = query.trim().takeIf { it.length >= 2 } ?: return
        ctx.dataStore.edit { p ->
            val cur = p[recentKey]?.split(sep).orEmpty().filter { it.isNotBlank() && !it.equals(q, true) }
            p[recentKey] = (listOf(q) + cur).take(max).joinToString(sep)
        }
    }

    suspend fun removeRecent(query: String) {
        ctx.dataStore.edit { p ->
            p[recentKey] = p[recentKey]?.split(sep).orEmpty().filter { it != query }.joinToString(sep)
        }
    }

    suspend fun clearRecent() = ctx.dataStore.edit { it.remove(recentKey) }

    suspend fun setThemeMode(mode: ThemeMode) = ctx.dataStore.edit { it[themeKey] = mode.name }

    /** When GitHub was last asked for a newer release (epoch millis, 0 = never). */
    val lastUpdateCheck: Flow<Long> = ctx.dataStore.data.map { it[updateCheckedKey] ?: 0L }

    suspend fun setLastUpdateCheck(at: Long) = ctx.dataStore.edit { it[updateCheckedKey] = at }

    /** The release version the user chose "Later" for. */
    val dismissedUpdate: Flow<String?> = ctx.dataStore.data.map { it[updateDismissedKey] }

    suspend fun setDismissedUpdate(version: String) = ctx.dataStore.edit { it[updateDismissedKey] = version }

    /** The release version the background check last notified about, so each version notifies once. */
    val notifiedUpdate: Flow<String?> = ctx.dataStore.data.map { it[updateNotifiedKey] }

    suspend fun setNotifiedUpdate(version: String) = ctx.dataStore.edit { it[updateNotifiedKey] = version }

    /** Whether the first-launch notification prompt was shown (answered either way). */
    val notificationsAsked: Flow<Boolean> = ctx.dataStore.data.map { it[notificationsAskedKey] ?: false }

    suspend fun setNotificationsAsked() = ctx.dataStore.edit { it[notificationsAskedKey] = true }

    /** Friend activity notifications (requests, comments, reactions, recommendations). */
    val socialAlerts: Flow<Boolean> = ctx.dataStore.data.map { it[socialAlertsKey] ?: true }

    suspend fun setSocialAlerts(on: Boolean) = ctx.dataStore.edit { it[socialAlertsKey] = on }

    /** Server time of the newest friend activity already notified (epoch millis); null before the first check. */
    val socialSince: Flow<Long?> = ctx.dataStore.data.map { it[socialSinceKey] }

    suspend fun setSocialSince(at: Long) = ctx.dataStore.edit { it[socialSinceKey] = at }
}
