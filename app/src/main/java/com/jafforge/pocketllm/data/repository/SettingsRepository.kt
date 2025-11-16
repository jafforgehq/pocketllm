package com.jafforge.pocketllm.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jafforge.pocketllm.domain.model.ModelSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "model_settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val TEMPERATURE = floatPreferencesKey("temperature")
        val TOP_K = intPreferencesKey("top_k")
        val TOP_P = floatPreferencesKey("top_p")
        val MAX_TOKENS = intPreferencesKey("max_tokens")
    }

    val settings: Flow<ModelSettings> = context.dataStore.data.map { preferences ->
        ModelSettings(
            temperature = preferences[Keys.TEMPERATURE] ?: ModelSettings.DEFAULT.temperature,
            topK = preferences[Keys.TOP_K] ?: ModelSettings.DEFAULT.topK,
            topP = preferences[Keys.TOP_P] ?: ModelSettings.DEFAULT.topP,
            maxTokens = preferences[Keys.MAX_TOKENS] ?: ModelSettings.DEFAULT.maxTokens
        )
    }

    suspend fun updateSettings(settings: ModelSettings) {
        context.dataStore.edit { preferences ->
            preferences[Keys.TEMPERATURE] = settings.temperature
            preferences[Keys.TOP_K] = settings.topK
            preferences[Keys.TOP_P] = settings.topP
            preferences[Keys.MAX_TOKENS] = settings.maxTokens
        }
    }

    suspend fun resetToDefaults() {
        updateSettings(ModelSettings.DEFAULT)
    }
}
