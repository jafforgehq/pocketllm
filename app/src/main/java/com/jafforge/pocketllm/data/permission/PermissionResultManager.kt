package com.jafforge.pocketllm.data.permission

import com.jafforge.pocketllm.domain.model.ModelType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PermissionResultManager @Inject constructor() {
    
    private val _permissionResults = MutableSharedFlow<PermissionResultEvent>()
    val permissionResults: SharedFlow<PermissionResultEvent> = _permissionResults.asSharedFlow()
    
    suspend fun emitPermissionResult(result: NotificationPermissionResult, modelType: ModelType?) {
        _permissionResults.emit(PermissionResultEvent(result, modelType))
    }
}

data class PermissionResultEvent(
    val result: NotificationPermissionResult,
    val modelType: ModelType?
)