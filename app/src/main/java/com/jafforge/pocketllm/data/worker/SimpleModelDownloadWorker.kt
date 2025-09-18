package com.jafforge.pocketllm.data.worker

import android.content.Context
import android.content.pm.ServiceInfo
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.jafforge.pocketllm.data.util.DownloadError
import com.jafforge.pocketllm.data.util.DownloadResult
import com.jafforge.pocketllm.data.util.ResumableDownloader
import com.jafforge.pocketllm.data.util.FileIntegrityVerifier
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.service.DownloadNotificationHelper
import kotlinx.coroutines.flow.collect
import java.io.File

class SimpleModelDownloadWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val KEY_MODEL_TYPE = "model_type"
        const val KEY_AUTH_TOKEN = "auth_token"
        const val KEY_PROGRESS = "progress"
        const val KEY_ERROR_MESSAGE = "error_message"
        const val KEY_DOWNLOAD_COMPLETE = "download_complete"
        
        const val NOTIFICATION_ID = 2001
    }

    override suspend fun doWork(): Result {
        val modelTypeName = inputData.getString(KEY_MODEL_TYPE)
            ?: return Result.failure(workDataOf(KEY_ERROR_MESSAGE to "Model type not provided"))
        
        val modelType = ModelType.entries.find { it.name == modelTypeName }
            ?: return Result.failure(workDataOf(KEY_ERROR_MESSAGE to "Invalid model type: $modelTypeName"))
        
        val authToken = inputData.getString(KEY_AUTH_TOKEN)
        val destinationFile = File(applicationContext.filesDir, "models/${modelType.fileName}")

        return try {
            // Set initial progress
            setProgress(
                workDataOf(
                    KEY_MODEL_TYPE to modelType.name,
                    KEY_PROGRESS to 0
                )
            )
            
            // Set foreground info for long-running task
            setForeground(createForegroundInfo(modelType, 0))
            
            val resumableDownloader = ResumableDownloader(applicationContext)
            var finalResult: Result = Result.failure()

            // Prefer stored SHA256 if available
            val prefs = applicationContext.getSharedPreferences("pocket_llm_prefs", Context.MODE_PRIVATE)
            val storedSha = prefs.getString("sha256_${modelType.name}", null)

            resumableDownloader.downloadWithResume(
                url = modelType.downloadUrl,
                destinationFile = destinationFile,
                authToken = if (modelType.requiresLicense) authToken else null,
                expectedSizeMB = modelType.fileSizeMB,
                expectedSha256 = storedSha ?: modelType.expectedSha256
            ).collect { downloadResult ->
                when (downloadResult) {
                    is DownloadResult.Progress -> {
                        // Update progress
                        val progressData = workDataOf(
                            KEY_MODEL_TYPE to modelType.name,
                            KEY_PROGRESS to downloadResult.percentage
                        )
                        setProgress(progressData)
                        
                        // Update foreground notification
                        setForeground(createForegroundInfo(modelType, downloadResult.percentage))
                    }
                    is DownloadResult.Success -> {
                        // If no SHA was known beforehand, compute and persist it now for future validations
                        if (storedSha.isNullOrBlank() && modelType.expectedSha256 == null) {
                            try {
                                val computed = FileIntegrityVerifier.computeSha256(destinationFile)
                                prefs.edit().putString("sha256_${modelType.name}", computed).apply()
                            } catch (_: Exception) { }
                        }
                        val successData = workDataOf(
                            KEY_MODEL_TYPE to modelType.name,
                            KEY_PROGRESS to 100,
                            KEY_DOWNLOAD_COMPLETE to true
                        )
                        setProgress(successData)
                        finalResult = Result.success(successData)
                    }
                    is DownloadResult.Error -> {
                        val errorData = workDataOf(
                            KEY_MODEL_TYPE to modelType.name,
                            KEY_ERROR_MESSAGE to downloadResult.error.message,
                            KEY_PROGRESS to 0
                        )
                        
                        // Determine if we should retry based on error type
                        finalResult = when (downloadResult.error) {
                            is DownloadError.NetworkError -> {
                                // Retry network errors
                                Result.retry()
                            }
                            is DownloadError.ServerError -> {
                                if (downloadResult.error.code in 500..599) {
                                    // Retry server errors
                                    Result.retry()
                                } else {
                                    // Don't retry client errors (4xx)
                                    Result.failure(errorData)
                                }
                            }
                            is DownloadError.FileSystemError -> {
                                // Don't retry file system errors
                                Result.failure(errorData)
                            }
                            is DownloadError.IntegrityError -> {
                                // Don't retry integrity errors - file is corrupted
                                Result.failure(errorData)
                            }
                            is DownloadError.UnknownError -> {
                                // Retry unknown errors once
                                if (runAttemptCount < 2) {
                                    Result.retry()
                                } else {
                                    Result.failure(errorData)
                                }
                            }
                        }
                    }
                    is DownloadResult.Paused -> {
                        // Update UI to show paused state
                        setProgress(
                            workDataOf(
                                KEY_MODEL_TYPE to modelType.name,
                                KEY_PROGRESS to -1
                            )
                        ) // -1 indicates paused
                    }
                    is DownloadResult.Resumed -> {
                        // Resume progress updates
                        // Will be handled by next Progress update
                    }
                }
            }
            
            finalResult
            
        } catch (e: Exception) {
            val errorData = workDataOf(
                KEY_MODEL_TYPE to modelType.name,
                KEY_ERROR_MESSAGE to (e.message ?: "Unknown error occurred"),
                KEY_PROGRESS to 0
            )
            Result.failure(errorData)
        }
    }
    
    override suspend fun getForegroundInfo(): ForegroundInfo {
        val modelTypeName = inputData.getString(KEY_MODEL_TYPE) ?: "Unknown Model"
        val modelType = ModelType.entries.find { it.name == modelTypeName }
        return createForegroundInfo(modelType, 0)
    }
    
    private fun createForegroundInfo(modelType: ModelType?, progress: Int): ForegroundInfo {
        val notificationHelper = DownloadNotificationHelper(applicationContext)
        val notification = notificationHelper.createDownloadNotification(
            modelName = modelType?.displayName ?: "Unknown Model",
            progress = progress,
            notificationId = NOTIFICATION_ID
        )
        
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIFICATION_ID, 
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }
}
