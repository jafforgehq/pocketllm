package com.jafforge.pocketllm.domain.repository

import com.jafforge.pocketllm.domain.model.DeviceCapability

interface DeviceRepository {
    suspend fun getDeviceCapability(): DeviceCapability
}