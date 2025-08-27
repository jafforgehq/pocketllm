package com.jafforge.pocketllm.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import com.jafforge.pocketllm.domain.model.ModelType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ModelDownloadManager @Inject constructor(
    private val context: Context
) {
    private var downloadService: ModelDownloadService? = null
    private var isServiceBound = false
    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    
    private val _downloadProgress = MutableStateFlow<ModelDownloadService.DownloadProgress?>(null)
    val downloadProgress: StateFlow<ModelDownloadService.DownloadProgress?> = _downloadProgress.asStateFlow()
    
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as ModelDownloadService.DownloadBinder
            downloadService = binder.getService()
            isServiceBound = true
            
            // Start observing download progress
            downloadService?.let { serviceInstance ->
                managerScope.launch {
                    serviceInstance.downloadProgress.collect { progress ->
                        _downloadProgress.value = progress
                    }
                }
            }
        }
        
        override fun onServiceDisconnected(name: ComponentName?) {
            downloadService = null
            isServiceBound = false
        }
    }
    
    fun startDownload(modelType: ModelType, authToken: String? = null) {
        val intent = Intent(context, ModelDownloadService::class.java).apply {
            action = ModelDownloadService.ACTION_START_DOWNLOAD
            putExtra(ModelDownloadService.EXTRA_MODEL_TYPE, modelType.name)
            authToken?.let { putExtra(ModelDownloadService.EXTRA_AUTH_TOKEN, it) }
        }
        
        // Start the service
        context.startForegroundService(intent)
        
        // Bind to the service to get progress updates
        bindToService()
    }
    
    fun pauseDownload() {
        val intent = Intent(context, ModelDownloadService::class.java).apply {
            action = ModelDownloadService.ACTION_PAUSE_DOWNLOAD
        }
        
        context.startService(intent)
    }
    
    fun resumeDownload() {
        val intent = Intent(context, ModelDownloadService::class.java).apply {
            action = ModelDownloadService.ACTION_RESUME_DOWNLOAD
        }
        
        context.startService(intent)
    }
    
    fun cancelDownload() {
        val intent = Intent(context, ModelDownloadService::class.java).apply {
            action = ModelDownloadService.ACTION_CANCEL_DOWNLOAD
        }
        
        context.startService(intent)
        unbindFromService()
    }
    
    
    private fun bindToService() {
        if (!isServiceBound) {
            val intent = Intent(context, ModelDownloadService::class.java)
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }
    }
    
    private fun unbindFromService() {
        if (isServiceBound) {
            context.unbindService(serviceConnection)
            isServiceBound = false
            downloadService = null
        }
    }
    
    fun cleanup() {
        // Don't unbind service - let it continue in background
        // Only cancel our coroutines
        managerScope.cancel()
    }
    
    fun forceCleanup() {
        // Only call this when truly cleaning up (like app uninstall)
        unbindFromService()
        managerScope.cancel()
    }
    
    fun reconnectToService() {
        // Try to reconnect to existing service
        if (!isServiceBound) {
            bindToService()
        }
    }
}