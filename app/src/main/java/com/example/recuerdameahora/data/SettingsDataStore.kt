package com.example.recuerdameahora.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings_preferences")

class SettingsDataStore(private val context: Context) {

    companion object {
        private val IS_ALARM_ENABLED = booleanPreferencesKey("is_alarm_enabled")
        private val ALARM_MODE = stringPreferencesKey("alarm_mode")
        private val FIXED_HOUR = intPreferencesKey("fixed_hour")
        private val FIXED_MINUTE = intPreferencesKey("fixed_minute")
        private val INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
        private val UNLOCK_WORD = stringPreferencesKey("unlock_word")
        private val USE_RANDOM_WORD = booleanPreferencesKey("use_random_word")
        private val ALARM_SOUND_URI = stringPreferencesKey("alarm_sound_uri")

        const val MODE_FIXED_TIME = "FIXED_TIME"
        const val MODE_INTERVAL = "INTERVAL"
    }

    val isAlarmEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[IS_ALARM_ENABLED] ?: true
    }

    val alarmModeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[ALARM_MODE] ?: MODE_FIXED_TIME
    }

    val fixedHourFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[FIXED_HOUR] ?: 8
    }

    val fixedMinuteFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[FIXED_MINUTE] ?: 30
    }

    val intervalMinutesFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[INTERVAL_MINUTES] ?: 120
    }

    val unlockWordFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[UNLOCK_WORD] ?: "COMPROMISO"
    }

    val useRandomWordFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[USE_RANDOM_WORD] ?: false
    }

    val alarmSoundUriFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[ALARM_SOUND_URI] ?: ""
    }

    suspend fun setAlarmEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_ALARM_ENABLED] = enabled
        }
    }

    suspend fun setAlarmMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[ALARM_MODE] = mode
        }
    }

    suspend fun setFixedTime(hour: Int, minute: Int) {
        context.dataStore.edit { preferences ->
            preferences[FIXED_HOUR] = hour
            preferences[FIXED_MINUTE] = minute
        }
    }

    suspend fun setIntervalMinutes(minutes: Int) {
        context.dataStore.edit { preferences ->
            preferences[INTERVAL_MINUTES] = minutes
        }
    }

    suspend fun setUnlockWord(word: String) {
        context.dataStore.edit { preferences ->
            preferences[UNLOCK_WORD] = word
        }
    }

    suspend fun setUseRandomWord(useRandom: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[USE_RANDOM_WORD] = useRandom
        }
    }

    suspend fun setAlarmSoundUri(uri: String) {
        context.dataStore.edit { preferences ->
            preferences[ALARM_SOUND_URI] = uri
        }
    }
}
