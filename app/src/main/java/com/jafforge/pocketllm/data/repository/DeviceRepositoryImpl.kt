package com.jafforge.pocketllm.data.repository

import android.app.ActivityManager
import android.content.Context
import com.jafforge.pocketllm.domain.model.DeviceCapability
import com.jafforge.pocketllm.domain.repository.DeviceRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : DeviceRepository {

    override suspend fun getDeviceCapability(): DeviceCapability {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        
        val totalRamMB = memoryInfo.totalMem / (1024 * 1024)
        val availableRamMB = memoryInfo.availMem / (1024 * 1024)
        val cpuCores = Runtime.getRuntime().availableProcessors()
        
        return DeviceCapability(totalRamMB, availableRamMB, cpuCores)
    }
}