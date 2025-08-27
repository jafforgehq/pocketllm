package com.jafforge.pocketllm.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.jafforge.pocketllm.MainActivity
import com.jafforge.pocketllm.R
import com.jafforge.pocketllm.data.util.DownloadResult
import com.jafforge.pocketllm.data.util.ResumableDownloader
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.domain.repository.ModelRepository
import java.io.File
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ModelDownloadService : Service() {

    @Inject
    lateinit var modelRepository: ModelRepository
    
    @Inject
    lateinit var resumableDownloader: ResumableDownloader

    private val binder = DownloadBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var currentDownloadJob: Job? = null
    
    private val _downloadProgress = MutableStateFlow<DownloadProgress?>(null)
    val downloadProgress: StateFlow<DownloadProgress?> = _downloadProgress.asStateFlow()
    
    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }
    
    private val sharedPreferences by lazy {
        getSharedPreferences("download_service_prefs", Context.MODE_PRIVATE)
    }

    companion object {
        const val ACTION_START_DOWNLOAD = "com.jafforge.pocketllm.START_DOWNLOAD"
        const val ACTION_PAUSE_DOWNLOAD = "com.jafforge.pocketllm.PAUSE_DOWNLOAD"
        const val ACTION_RESUME_DOWNLOAD = "com.jafforge.pocketllm.RESUME_DOWNLOAD"
        const val ACTION_CANCEL_DOWNLOAD = "com.jafforge.pocketllm.CANCEL_DOWNLOAD"
        const val EXTRA_MODEL_TYPE = "model_type"
        const val EXTRA_AUTH_TOKEN = "auth_token"
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "model_download_channel"
        
        private const val PREF_DOWNLOADING_MODEL = "downloading_model"
        private const val PREF_AUTH_TOKEN = "auth_token"
        private const val PREF_IS_DOWNLOADING = "is_downloading"
    }

    data class DownloadProgress(
        val modelType: ModelType,
        val progress: Int,
        val isComplete: Boolean = false,
        val isPaused: Boolean = false,
        val error: String? = null
    )

    inner class DownloadBinder : Binder() {
        fun getService(): ModelDownloadService = this@ModelDownloadService
    }

    override fun onBind(intent: Intent): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        println("ModelDownloadService created, notification channel initialized")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_DOWNLOAD -> {
                val modelTypeName = intent.getStringExtra(EXTRA_MODEL_TYPE)
                val authToken = intent.getStringExtra(EXTRA_AUTH_TOKEN)
                modelTypeName?.let { name ->
                    val modelType = ModelType.values().find { it.name == name }
                    modelType?.let { 
                        saveDownloadState(it, authToken)
                        startDownload(it, authToken) 
                    }
                }
            }
            ACTION_PAUSE_DOWNLOAD -> {
                pauseDownload()
            }
            ACTION_RESUME_DOWNLOAD -> {
                resumeDownload()
            }
            ACTION_CANCEL_DOWNLOAD -> {
                cancelDownload()
                clearDownloadState()
            }
            null -> {
                // Service restarted, check for ongoing downloads
                restoreDownloadIfNeeded()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private var currentModelType: ModelType? = null
    private var currentDestinationFile: File? = null
    private var currentAuthToken: String? = null
    
    private fun startDownload(modelType: ModelType, authToken: String? = null) {
        println("ModelDownloadService.startDownload called for ${modelType.displayName}")
        
        // Cancel any existing download
        currentDownloadJob?.cancel()
        
        currentModelType = modelType
        currentAuthToken = if (modelType.requiresLicense) authToken else null
        currentDestinationFile = File(applicationContext.filesDir, "models/${modelType.fileName}")
        
        println("Download destination: ${currentDestinationFile?.absolutePath}")
        println("Auth token present: ${currentAuthToken != null}")
        
        val notification = createDownloadNotification(modelType, 0)
        try {
            startForeground(NOTIFICATION_ID, notification)
            println("Started foreground service with notification")
        } catch (e: Exception) {
            println("Failed to start foreground service: ${e.message}")
            // Recreate notification channel in case it was deleted
            createNotificationChannel()
            val retryNotification = createDownloadNotification(modelType, 0)
            startForeground(NOTIFICATION_ID, retryNotification)
        }
        
        _downloadProgress.value = DownloadProgress(modelType, 0)
        println("Initial progress set to 0%")
        
        currentDownloadJob = serviceScope.launch {
            try {
                currentDestinationFile?.let { file ->
                    file.parentFile?.mkdirs()
                    
                    resumableDownloader.downloadWithResume(
                        url = modelType.downloadUrl,
                        destinationFile = file,
                        authToken = currentAuthToken,
                        expectedSizeMB = modelType.fileSizeMB,
                        expectedSha256 = modelType.expectedSha256
                    ).collect { result ->
                        when (result) {
                            is DownloadResult.Progress -> {
                                println("Download service received progress: ${result.percentage}%")
                                _downloadProgress.value = DownloadProgress(modelType, result.percentage)
                                updateNotification(modelType, result.percentage)
                            }
                            is DownloadResult.Success -> {
                                println("Download service completed successfully")
                                _downloadProgress.value = DownloadProgress(modelType, 100, isComplete = true)
                                clearDownloadState()
                                showCompletionNotification(modelType)
                                stopForeground(STOP_FOREGROUND_REMOVE)
                                stopSelf()
                            }
                            is DownloadResult.Error -> {
                                println("Download service error: ${result.error.message}")
                                _downloadProgress.value = DownloadProgress(modelType, 0, error = result.error.message)
                                clearDownloadState()
                                showErrorNotification(modelType)
                                stopForeground(STOP_FOREGROUND_REMOVE)
                                stopSelf()
                            }
                            is DownloadResult.Paused -> {
                                _downloadProgress.value = DownloadProgress(modelType, _downloadProgress.value?.progress ?: 0, isPaused = true)
                                updateNotification(modelType, _downloadProgress.value?.progress ?: 0, isPaused = true)
                            }
                            is DownloadResult.Resumed -> {
                                // Handle resume - just continue with current progress
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _downloadProgress.value = DownloadProgress(modelType, 0, error = e.message)
                showErrorNotification(modelType)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }
    
    private fun pauseDownload() {
        currentModelType?.let { modelType ->
            currentDestinationFile?.let { file ->
                serviceScope.launch {
                    resumableDownloader.pauseDownload(modelType.downloadUrl, file)
                }
            }
        }
    }
    
    private fun resumeDownload() {
        currentModelType?.let { modelType ->
            currentDestinationFile?.let { file ->
                serviceScope.launch {
                    resumableDownloader.resumeDownload(modelType.downloadUrl, file)
                    _downloadProgress.value = _downloadProgress.value?.copy(isPaused = false)
                    updateNotification(modelType, _downloadProgress.value?.progress ?: 0, isPaused = false)
                }
            }
        }
    }

    private fun cancelDownload() {
        currentModelType?.let { modelType ->
            currentDestinationFile?.let { file ->
                serviceScope.launch {
                    resumableDownloader.cancelDownload(modelType.downloadUrl, file)
                }
            }
        }
        currentDownloadJob?.cancel()
        _downloadProgress.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Model Downloads",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Downloads for AI models - required for background downloading"
                setShowBadge(true)
                // For foreground services, these settings ensure visibility
                enableVibration(false)
                enableLights(false)
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                // Prevent user from fully disabling this channel
                setBypassDnd(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createDownloadNotification(modelType: ModelType, progress: Int, isPaused: Boolean = false): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseResumeIntent = Intent(this, ModelDownloadService::class.java).apply {
            action = if (isPaused) ACTION_RESUME_DOWNLOAD else ACTION_PAUSE_DOWNLOAD
        }
        val pauseResumePendingIntent = PendingIntent.getService(
            this, 1, pauseResumeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val cancelIntent = Intent(this, ModelDownloadService::class.java).apply {
            action = ACTION_CANCEL_DOWNLOAD
        }
        val cancelPendingIntent = PendingIntent.getService(
            this, 2, cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = when {
            isPaused -> "Paused at $progress%"
            progress > 0 -> "$progress%"
            else -> "Starting download..."
        }
        
        val pauseResumeActionText = if (isPaused) "Resume" else "Pause"
        val pauseResumeIcon = if (isPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Downloading ${modelType.displayName}")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setProgress(100, progress, progress == 0 && !isPaused)
            .setOngoing(true) // This makes it non-dismissible
            .setAutoCancel(false) // Prevent auto-cancel
            .setContentIntent(pendingIntent)
            .addAction(pauseResumeIcon, pauseResumeActionText, pauseResumePendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelPendingIntent)
            // Foreground service specific settings
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            // Ensure it shows on lock screen
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            // Make it clear this is a foreground service
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun updateNotification(modelType: ModelType, progress: Int, isPaused: Boolean = false) {
        if (progress > 0 || isPaused) {
            val notification = createDownloadNotification(modelType, progress, isPaused)
            notificationManager.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun showCompletionNotification(modelType: ModelType) {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Download Complete")
            .setContentText("${modelType.displayName} is ready to use")
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(NOTIFICATION_ID + 1, notification)
    }

    private fun showErrorNotification(modelType: ModelType) {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Download Failed")
            .setContentText("Failed to download ${modelType.displayName}")
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(NOTIFICATION_ID + 2, notification)
    }
    
    private fun saveDownloadState(modelType: ModelType, authToken: String?) {
        sharedPreferences.edit()
            .putString(PREF_DOWNLOADING_MODEL, modelType.name)
            .putString(PREF_AUTH_TOKEN, authToken)
            .putBoolean(PREF_IS_DOWNLOADING, true)
            .apply()
    }
    
    private fun clearDownloadState() {
        sharedPreferences.edit()
            .remove(PREF_DOWNLOADING_MODEL)
            .remove(PREF_AUTH_TOKEN)
            .putBoolean(PREF_IS_DOWNLOADING, false)
            .apply()
    }
    
    private fun restoreDownloadIfNeeded() {
        if (sharedPreferences.getBoolean(PREF_IS_DOWNLOADING, false)) {
            val modelName = sharedPreferences.getString(PREF_DOWNLOADING_MODEL, null)
            val authToken = sharedPreferences.getString(PREF_AUTH_TOKEN, null)
            
            modelName?.let { name ->
                val modelType = ModelType.values().find { it.name == name }
                modelType?.let { 
                    println("Restoring download for ${it.displayName}")
                    startDownload(it, authToken)
                }
            }
        }
    }
}