package com.jafforge.pocketllm.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import com.jafforge.pocketllm.presentation.settings.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SettingsRepository {

    private object PreferencesKeys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val CURRENT_MODEL = stringPreferencesKey("current_model")
        val TOTAL_TOKENS = intPreferencesKey("total_tokens")
        val RESPONSE_TIMES = stringPreferencesKey("response_times")
    }

    override fun getThemeMode(): Flow<ThemeMode> {
        return context.dataStore.data.map { preferences ->
            val themeName = preferences[PreferencesKeys.THEME_MODE] ?: ThemeMode.SYSTEM.name
            ThemeMode.valueOf(themeName)
        }
    }

    override suspend fun updateThemeMode(theme: ThemeMode) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.THEME_MODE] = theme.name
        }
    }

    override fun getTemperature(): Flow<Float> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.TEMPERATURE] ?: 0.7f
        }
    }

    override suspend fun updateTemperature(temperature: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.TEMPERATURE] = temperature
        }
    }

    override fun getCurrentModel(): Flow<String> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.CURRENT_MODEL] ?: ""
        }
    }

    override suspend fun updateCurrentModel(model: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CURRENT_MODEL] = model
        }
    }

    override fun getTotalTokensUsed(): Flow<Int> {
        return context.dataStore.data.map { preferences ->
            preferences[PreferencesKeys.TOTAL_TOKENS] ?: 0
        }
    }

    override suspend fun incrementTokensUsed(tokens: Int) {
        context.dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.TOTAL_TOKENS] ?: 0
            preferences[PreferencesKeys.TOTAL_TOKENS] = current + tokens
        }
    }

    override fun getAverageResponseTime(): Flow<Int> {
        return context.dataStore.data.map { preferences ->
            val responseTimes = preferences[PreferencesKeys.RESPONSE_TIMES] ?: ""
            if (responseTimes.isBlank()) {
                0
            } else {
                val times = responseTimes.split(",").mapNotNull { it.toLongOrNull() }
                if (times.isNotEmpty()) times.average().toInt() else 0
            }
        }
    }

    override suspend fun recordResponseTime(timeMs: Long) {
        context.dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.RESPONSE_TIMES] ?: ""
            val times = if (current.isBlank()) {
                listOf(timeMs)
            } else {
                val existing = current.split(",").mapNotNull { it.toLongOrNull() }
                (existing + timeMs).takeLast(50) // Keep only last 50 response times
            }
            preferences[PreferencesKeys.RESPONSE_TIMES] = times.joinToString(",")
        }
    }
}