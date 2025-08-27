package com.jafforge.pocketllm.data.repository

import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OnboardingRepository @Inject constructor(
    private val sharedPreferences: SharedPreferences
) {
    companion object {
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_NOTIFICATION_PERMISSION_ASKED = "notification_permission_asked"
        private const val KEY_NOTIFICATION_PERMISSION_GRANTED = "notification_permission_granted"
    }
    
    fun isOnboardingCompleted(): Flow<Boolean> = flow {
        emit(sharedPreferences.getBoolean(KEY_ONBOARDING_COMPLETED, false))
    }
    
    suspend fun setOnboardingCompleted(completed: Boolean) {
        sharedPreferences.edit()
            .putBoolean(KEY_ONBOARDING_COMPLETED, completed)
            .apply()
    }
    
    fun wasNotificationPermissionAsked(): Boolean {
        return sharedPreferences.getBoolean(KEY_NOTIFICATION_PERMISSION_ASKED, false)
    }
    
    suspend fun setNotificationPermissionAsked(asked: Boolean) {
        sharedPreferences.edit()
            .putBoolean(KEY_NOTIFICATION_PERMISSION_ASKED, asked)
            .apply()
    }
    
    fun isNotificationPermissionGranted(): Boolean {
        return sharedPreferences.getBoolean(KEY_NOTIFICATION_PERMISSION_GRANTED, false)
    }
    
    suspend fun setNotificationPermissionGranted(granted: Boolean) {
        sharedPreferences.edit()
            .putBoolean(KEY_NOTIFICATION_PERMISSION_GRANTED, granted)
            .apply()
    }
}