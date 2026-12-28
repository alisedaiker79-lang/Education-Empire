package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.GraphicQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "empire_global_settings")

data class GlobalSettings(
    val graphicQuality: GraphicQuality = GraphicQuality.HIGH,
    val shadowsEnabled: Boolean = true,
    val maxVisibleCharacters: Int = 36,
    val followSystemTime: Boolean = true,
    val manualHourOverride: Float = 13.5f,
    val notifyEvents: Boolean = false,
    val notifyExams: Boolean = false,
    val notifyEconomy: Boolean = false,
    val notifyIncidents: Boolean = false,
    val activeSaveId: String? = null
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val QUALITY = stringPreferencesKey("graphic_quality")
        val SHADOWS = booleanPreferencesKey("shadows_enabled")
        val MAX_CHARS = intPreferencesKey("max_visible_chars")
        val FOLLOW_TIME = booleanPreferencesKey("follow_system_time")
        val MANUAL_HOUR = intPreferencesKey("manual_hour_tenths")
        val NOTIFY_EVENTS = booleanPreferencesKey("notify_events")
        val NOTIFY_EXAMS = booleanPreferencesKey("notify_exams")
        val NOTIFY_ECONOMY = booleanPreferencesKey("notify_economy")
        val NOTIFY_INCIDENTS = booleanPreferencesKey("notify_incidents")
        val ACTIVE_SAVE_ID = stringPreferencesKey("active_save_id")
    }

    val settingsFlow: Flow<GlobalSettings> = context.settingsDataStore.data.map { prefs ->
        GlobalSettings(
            graphicQuality = runCatching {
                GraphicQuality.valueOf(prefs[Keys.QUALITY] ?: GraphicQuality.HIGH.name)
            }.getOrDefault(GraphicQuality.HIGH),
            shadowsEnabled = prefs[Keys.SHADOWS] ?: true,
            maxVisibleCharacters = prefs[Keys.MAX_CHARS] ?: 36,
            followSystemTime = prefs[Keys.FOLLOW_TIME] ?: true,
            manualHourOverride = (prefs[Keys.MANUAL_HOUR] ?: 135) / 10f,
            notifyEvents = prefs[Keys.NOTIFY_EVENTS] ?: false,
            notifyExams = prefs[Keys.NOTIFY_EXAMS] ?: false,
            notifyEconomy = prefs[Keys.NOTIFY_ECONOMY] ?: false,
            notifyIncidents = prefs[Keys.NOTIFY_INCIDENTS] ?: false,
            activeSaveId = prefs[Keys.ACTIVE_SAVE_ID]
        )
    }

    suspend fun setQuality(quality: GraphicQuality) {
        context.settingsDataStore.edit {
            it[Keys.QUALITY] = quality.name
            it[Keys.SHADOWS] = quality.shadowsEnabled
            it[Keys.MAX_CHARS] = quality.maxVisibleActors
        }
    }

    suspend fun setShadows(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHADOWS] = enabled }
    }

    suspend fun setMaxCharacters(count: Int) {
        context.settingsDataStore.edit { it[Keys.MAX_CHARS] = count }
    }

    suspend fun setDayNightOverride(followRealTime: Boolean, hourOverride: Float) {
        context.settingsDataStore.edit {
            it[Keys.FOLLOW_TIME] = followRealTime
            it[Keys.MANUAL_HOUR] = (hourOverride * 10f).toInt().coerceIn(0, 239)
        }
    }

    suspend fun setNotificationPref(keyName: String, enabled: Boolean) {
        context.settingsDataStore.edit {
            when (keyName) {
                "events" -> it[Keys.NOTIFY_EVENTS] = enabled
                "exams" -> it[Keys.NOTIFY_EXAMS] = enabled
                "economy" -> it[Keys.NOTIFY_ECONOMY] = enabled
                "incidents" -> it[Keys.NOTIFY_INCIDENTS] = enabled
            }
        }
    }

    suspend fun setActiveSaveId(saveId: String?) {
        context.settingsDataStore.edit {
            if (saveId == null) it.remove(Keys.ACTIVE_SAVE_ID) else it[Keys.ACTIVE_SAVE_ID] = saveId
        }
    }
}
