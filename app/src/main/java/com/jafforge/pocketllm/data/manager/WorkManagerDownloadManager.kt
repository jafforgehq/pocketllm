package com.jafforge.pocketllm.data.manager

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.jafforge.pocketllm.data.worker.SimpleModelDownloadWorker
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.service.DownloadNotificationHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notificationHelper: DownloadNotificationHelper
) {
    
    private val workManager = WorkManager.getInstance(context)
    
    data class DownloadProgress(
        val modelType: ModelType,
        val progress: Int,
        val isComplete: Boolean = false,
        val isPaused: Boolean = false,
        val error: String? = null,
        val workState: WorkInfo.State = WorkInfo.State.ENQUEUED
    )
    
    fun startDownload(modelType: ModelType, authToken: String? = null) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(false) // Allow downloads on low battery
            .setRequiresStorageNotLow(true)
            .build()
        
        val downloadRequest = OneTimeWorkRequestBuilder<SimpleModelDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(
                SimpleModelDownloadWorker.KEY_MODEL_TYPE to modelType.name,
                SimpleModelDownloadWorker.KEY_AUTH_TOKEN to authToken
            ))
            .addTag(BASE_DOWNLOAD_TAG)
            .addTag(getDownloadTag(modelType))
            .build()
        
        // Use REPLACE to ensure only one download per model at a time
        workManager.enqueueUniqueWork(
            getWorkName(modelType),
            ExistingWorkPolicy.REPLACE,
            downloadRequest
        )
    }
    
    fun cancelDownload(modelType: ModelType) {
        workManager.cancelUniqueWork(getWorkName(modelType))
    }
    
    fun pauseDownload(modelType: ModelType) {
        // WorkManager doesn't have built-in pause, but we can cancel and track state
        // The ResumableDownloader will handle the actual pause/resume logic
        workManager.cancelUniqueWork(getWorkName(modelType))
    }
    
    fun resumeDownload(modelType: ModelType, authToken: String? = null) {
        // Simply start the download again - ResumableDownloader will resume from where it left off
        startDownload(modelType, authToken)
    }
    
    fun getDownloadProgress(modelType: ModelType): Flow<DownloadProgress?> {
        return workManager.getWorkInfosForUniqueWorkFlow(getWorkName(modelType))
            .map { workInfoList ->
                val workInfo = workInfoList.firstOrNull()
                if (workInfo != null) {
                    val dataForLookup = if (workInfo.state.isFinished) workInfo.outputData else workInfo.progress
                    val modelTypeName = dataForLookup.getString(SimpleModelDownloadWorker.KEY_MODEL_TYPE)
                        ?: workInfo.modelTypeTag()
                    val resolvedModelType = modelTypeName?.let { name ->
                        ModelType.values().find { it.name == name }
                    } ?: modelType
                    val dataForProgress = if (workInfo.state.isFinished) workInfo.outputData else workInfo.progress
                    val progress = when {
                        workInfo.state == WorkInfo.State.SUCCEEDED -> dataForProgress.getInt(SimpleModelDownloadWorker.KEY_PROGRESS, 100)
                        else -> dataForProgress.getInt(SimpleModelDownloadWorker.KEY_PROGRESS, 0)
                    }
                    val isComplete = when {
                        workInfo.state == WorkInfo.State.SUCCEEDED -> true
                        else -> dataForProgress.getBoolean(SimpleModelDownloadWorker.KEY_DOWNLOAD_COMPLETE, false)
                    }
                    val errorMessage = workInfo.progress.getString(SimpleModelDownloadWorker.KEY_ERROR_MESSAGE)
                        ?: workInfo.outputData.getString(SimpleModelDownloadWorker.KEY_ERROR_MESSAGE)
                    val isPaused = progress == -1 // -1 indicates paused state
                    
                    // Handle completion notification
                    if (workInfo.state == WorkInfo.State.SUCCEEDED && isComplete) {
                        showCompletionNotification(resolvedModelType)
                    } else if (workInfo.state == WorkInfo.State.FAILED && errorMessage != null) {
                        showErrorNotification(resolvedModelType, errorMessage)
                    }
                    
                    DownloadProgress(
                        modelType = resolvedModelType,
                        progress = if (isPaused) progress else maxOf(0, progress),
                        isComplete = isComplete,
                        isPaused = isPaused,
                        error = errorMessage,
                        workState = workInfo.state
                    )
                } else {
                    null
                }
            }
    }
    
    fun getAllActiveDownloads(): Flow<List<DownloadProgress>> {
        return workManager.getWorkInfosByTagFlow(BASE_DOWNLOAD_TAG)
            .map { workInfoList ->
                workInfoList.mapNotNull { workInfo ->
                    val dataForLookup = if (workInfo.state.isFinished) workInfo.outputData else workInfo.progress
                    val modelTypeName = dataForLookup.getString(SimpleModelDownloadWorker.KEY_MODEL_TYPE)
                        ?: workInfo.modelTypeTag()
                    val modelType = modelTypeName?.let { name ->
                        ModelType.values().find { it.name == name }
                    }
                    
                    if (modelType != null) {
                        val dataForProgress = if (workInfo.state.isFinished) workInfo.outputData else workInfo.progress
                        val progress = when {
                            workInfo.state == WorkInfo.State.SUCCEEDED -> dataForProgress.getInt(SimpleModelDownloadWorker.KEY_PROGRESS, 100)
                            else -> dataForProgress.getInt(SimpleModelDownloadWorker.KEY_PROGRESS, 0)
                        }
                        val isComplete = when {
                            workInfo.state == WorkInfo.State.SUCCEEDED -> true
                            else -> dataForProgress.getBoolean(SimpleModelDownloadWorker.KEY_DOWNLOAD_COMPLETE, false)
                        }
                        val errorMessage = workInfo.progress.getString(SimpleModelDownloadWorker.KEY_ERROR_MESSAGE)
                            ?: workInfo.outputData.getString(SimpleModelDownloadWorker.KEY_ERROR_MESSAGE)
                        val isPaused = progress == -1
                        
                        DownloadProgress(
                            modelType = modelType,
                            progress = if (isPaused) progress else maxOf(0, progress),
                            isComplete = isComplete,
                            isPaused = isPaused,
                            error = errorMessage,
                            workState = workInfo.state
                        )
                    } else null
                }
            }
    }
    
    fun isDownloading(modelType: ModelType): Flow<Boolean> {
        return workManager.getWorkInfosForUniqueWorkFlow(getWorkName(modelType))
            .map { workInfoList ->
                workInfoList.any { workInfo ->
                    workInfo.state in listOf(WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING)
                }
            }
    }
    
    private fun getWorkName(modelType: ModelType): String {
        return "download_${modelType.name}"
    }
    
    private fun getDownloadTag(modelType: ModelType): String {
        return "download_${modelType.name}"
    }

    private fun WorkInfo.modelTypeTag(): String? {
        val tag = tags.firstOrNull { it.startsWith(MODEL_DOWNLOAD_TAG_PREFIX) && it != BASE_DOWNLOAD_TAG }
        return tag?.removePrefix(MODEL_DOWNLOAD_TAG_PREFIX)
    }
    
    private fun showCompletionNotification(modelType: ModelType) {
        val notification = notificationHelper.createCompletionNotification(
            modelName = modelType.displayName,
            notificationId = SimpleModelDownloadWorker.NOTIFICATION_ID + modelType.ordinal + 1
        )
        notificationHelper.showNotification(
            SimpleModelDownloadWorker.NOTIFICATION_ID + modelType.ordinal + 1, 
            notification
        )
    }
    
    private fun showErrorNotification(modelType: ModelType, errorMessage: String) {
        val notification = notificationHelper.createErrorNotification(
            modelName = modelType.displayName,
            errorMessage = errorMessage,
            notificationId = SimpleModelDownloadWorker.NOTIFICATION_ID + modelType.ordinal + 2
        )
        notificationHelper.showNotification(
            SimpleModelDownloadWorker.NOTIFICATION_ID + modelType.ordinal + 2, 
            notification
        )
    }
}

private const val BASE_DOWNLOAD_TAG = "download"
private const val MODEL_DOWNLOAD_TAG_PREFIX = "download_"
