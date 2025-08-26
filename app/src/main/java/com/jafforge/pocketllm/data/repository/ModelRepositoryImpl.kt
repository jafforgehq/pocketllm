package com.jafforge.pocketllm.data.repository

import android.app.DownloadManager
import android.content.Context
import android.content.SharedPreferences
import android.database.Cursor
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Environment
import com.jafforge.pocketllm.data.util.DownloadError
import com.jafforge.pocketllm.data.util.DownloadRetryManager
import com.jafforge.pocketllm.data.util.FileIntegrityVerifier
import com.jafforge.pocketllm.data.util.IntegrityResult
import com.jafforge.pocketllm.domain.model.ModelInfo
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.domain.repository.ModelRepository
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ModelRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sharedPreferences: SharedPreferences,
    private val settingsRepository: SettingsRepository
) : ModelRepository {

    private val modelsDir = File(context.filesDir, "models")
    private val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val retryManager = DownloadRetryManager(maxRetries = 3, baseDelayMs = 2000L)

    init {
        if (!modelsDir.exists()) {
            modelsDir.mkdirs()
        }
    }

    override fun getAvailableModels(): Flow<List<ModelInfo>> = flow {
        val modelInfos = ModelType.values().map { modelType ->
            ModelInfo(
                type = modelType,
                isDownloaded = isModelDownloaded(modelType),
                isRecommended = false, // Will be set by use case
                canRun = false // Will be set by use case
            )
        }
        emit(modelInfos)
    }.flowOn(Dispatchers.IO)

    override suspend fun downloadModel(modelType: ModelType): Flow<Int> = flow {
        // Check network connectivity first
        if (!isNetworkAvailable()) {
            println("Network not available")
            emit(-1)
            return@flow
        }
        
        println("Starting download with retry logic for URL: ${modelType.downloadUrl}")
        
        val retryResult = retryManager.executeWithRetry { attempt ->
            println("Download attempt $attempt for ${modelType.displayName}")
            downloadModelAttempt(modelType, attempt)
        }
        
        if (retryResult.isSuccess) {
            // Success - emit progress updates from the successful download
            retryResult.getOrNull()?.collect { progress ->
                emit(progress)
            }
        } else {
            println("All download attempts failed: ${retryResult.exceptionOrNull()?.message}")
            emit(-1)
        }
    }.flowOn(Dispatchers.IO)
    
    private suspend fun downloadModelAttempt(modelType: ModelType, attempt: Int): Flow<Int> = flow {
        println("Starting download attempt $attempt for URL: ${modelType.downloadUrl}")
        println("Internal files dir: ${context.filesDir}")
        
        // Use app's external files directory (doesn't require permissions)
        val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "downloads").also { it.mkdirs() }
        
        val tempFile = File(downloadDir, "${modelType.fileName}.tmp.attempt$attempt")
        val finalFile = getModelFile(modelType)
        
        println("Temp file: ${tempFile.absolutePath}")
        println("Final file: ${finalFile.absolutePath}")
        
        try {
            val request = DownloadManager.Request(Uri.parse(modelType.downloadUrl))
                .setTitle("Downloading ${modelType.displayName}")
                .setDescription("Downloading LLM model to app storage...")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                .setDestinationInExternalFilesDir(
                    context,
                    Environment.DIRECTORY_DOWNLOADS,
                    "${modelType.fileName}.tmp.attempt$attempt"
                )
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)

            // Add authentication headers for licensed models
            if (modelType.requiresLicense) {
                val token = getHuggingFaceToken()
                if (token != null) {
                    request.addRequestHeader("Authorization", "Bearer $token")
                } else {
                    throw DownloadError.NetworkError("HuggingFace token required for licensed model but not found")
                }
            }

            val downloadId = downloadManager.enqueue(request)
            println("Download enqueued with ID: $downloadId")
            emit(0)

            // Monitor progress
            var isDownloading = true
            var lastProgress = 0
            var attempts = 0
            
            while (isDownloading) {
                delay(1000)
                attempts++
                
                val query = DownloadManager.Query().setFilterById(downloadId)
                val cursor = downloadManager.query(query)

                if (cursor.moveToFirst()) {
                    val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val reason = if (cursor.getColumnIndex(DownloadManager.COLUMN_REASON) >= 0) {
                        cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                    } else 0
                    
                    val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    
                    println("Attempt $attempts - Status: $status, Reason: $reason, Downloaded: $downloaded, Total: $total")
                    
                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            cursor.close()
                            println("Download completed successfully - checking file...")
                            
                            // Wait a moment for file system to sync
                            delay(500)
                            
                            // Check the actual downloaded file location
                            val downloadedFiles = listOf(
                                tempFile,
                                File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "${modelType.fileName}.tmp.attempt$attempt"),
                                File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), modelType.fileName)
                            )
                            
                            var foundFile: File? = null
                            for (file in downloadedFiles) {
                                if (file.exists() && file.length() > 0) {
                                    foundFile = file
                                    println("Found downloaded file: ${file.absolutePath} (${file.length()} bytes)")
                                    break
                                }
                            }
                            
                            if (foundFile != null) {
                                println("Verifying file integrity...")
                                
                                // Verify file integrity before moving
                                val integrityResult = FileIntegrityVerifier.verifyFileIntegrity(
                                    file = foundFile,
                                    expectedSha256 = modelType.expectedSha256,
                                    expectedSizeMB = modelType.fileSizeMB
                                )
                                
                                if (integrityResult.isValid) {
                                    println("File integrity verified successfully")
                                    println("Moving file from ${foundFile.absolutePath} to ${finalFile.absolutePath}")
                                    foundFile.copyTo(finalFile, overwrite = true)
                                    foundFile.delete()
                                    println("File moved successfully. Final file size: ${finalFile.length()} bytes")
                                    emit(100)
                                } else {
                                    println("ERROR: File integrity verification failed: ${integrityResult.errorMessage}")
                                    foundFile.delete() // Delete corrupted file
                                    throw DownloadError.IntegrityError(integrityResult.errorMessage)
                                }
                            } else {
                                println("ERROR: No downloaded file found in any expected location!")
                                downloadedFiles.forEach { file ->
                                    println("  Checked: ${file.absolutePath} - exists: ${file.exists()}, size: ${if (file.exists()) file.length() else "N/A"}")
                                }
                                throw DownloadError.FileSystemError("No downloaded file found in any expected location")
                            }
                            isDownloading = false
                        }
                        
                        DownloadManager.STATUS_FAILED -> {
                            cursor.close()
                            println("Download failed with reason: $reason")
                            isDownloading = false
                            throw DownloadError.fromDownloadManagerReason(reason)
                        }
                        
                        DownloadManager.STATUS_RUNNING -> {
                            val progress = if (total > 0) ((downloaded * 100) / total).toInt() else 0
                            
                            if (progress != lastProgress && progress > 0) {
                                println("Download progress: $progress% ($downloaded/$total bytes)")
                                emit(progress)
                                lastProgress = progress
                            }
                        }
                        
                        DownloadManager.STATUS_PENDING -> {
                            println("Download pending...")
                            if (lastProgress == 0) emit(0)
                        }
                        
                        DownloadManager.STATUS_PAUSED -> {
                            println("Download paused...")
                        }
                    }
                    cursor.close()
                } else {
                    println("Download not found in DownloadManager (attempt $attempts)")
                    // Don't immediately fail - sometimes it takes a moment to appear
                    if (attempts > 10) {
                        throw DownloadError.UnknownError("Download not found in DownloadManager after $attempts attempts")
                    }
                }
                
                // Timeout protection - if download takes too long, fail this attempt
                if (attempts > 300) { // 5 minutes timeout
                    throw DownloadError.UnknownError("Download timeout after 5 minutes")
                }
            }
            
        } catch (e: DownloadError) {
            // Re-throw download errors for retry logic
            throw e
        } catch (e: Exception) {
            println("Unexpected download exception: ${e.message}")
            e.printStackTrace()
            throw DownloadError.UnknownError("Unexpected error: ${e.message}")
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun selectModel(modelType: ModelType) {
        sharedPreferences.edit()
            .putString(KEY_SELECTED_MODEL, modelType.name)
            .apply()
        
        // Also update the settings repository so it shows in statistics
        settingsRepository.updateCurrentModel(modelType.displayName)
    }

    override suspend fun getSelectedModel(): ModelType? {
        val modelName = sharedPreferences.getString(KEY_SELECTED_MODEL, null)
        return modelName?.let { name ->
            ModelType.values().find { it.name == name }
        }
    }

    override suspend fun isModelDownloaded(modelType: ModelType): Boolean {
        val file = getModelFile(modelType)
        if (!file.exists()) return false
        
        // Quick integrity check - if file exists but fails integrity, consider it not downloaded
        val integrityResult = FileIntegrityVerifier.verifyFileIntegrity(
            file = file,
            expectedSha256 = modelType.expectedSha256,
            expectedSizeMB = modelType.fileSizeMB
        )
        
        if (!integrityResult.isValid) {
            println("Model file exists but failed integrity check: ${integrityResult.errorMessage}")
            // Optionally delete corrupted file
            file.delete()
            return false
        }
        
        return true
    }

    override suspend fun deleteModel(modelType: ModelType): Boolean {
        val file = getModelFile(modelType)
        return if (file.exists()) file.delete() else true
    }

    override suspend fun getModelPath(modelType: ModelType): String? {
        val file = getModelFile(modelType)
        return if (file.exists()) file.absolutePath else null
    }

    private fun getModelFile(modelType: ModelType): File {
        return File(modelsDir, modelType.fileName)
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val networkCapabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        
        return networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    override suspend fun isLicenseAccepted(modelType: ModelType): Boolean {
        return sharedPreferences.getBoolean("license_accepted_${modelType.name}", false)
    }

    override suspend fun acceptLicense(modelType: ModelType) {
        sharedPreferences.edit()
            .putBoolean("license_accepted_${modelType.name}", true)
            .apply()
    }

    override suspend fun setHuggingFaceToken(token: String) {
        sharedPreferences.edit()
            .putString(KEY_HUGGINGFACE_TOKEN, token)
            .apply()
    }

    override suspend fun getHuggingFaceToken(): String? {
        return sharedPreferences.getString(KEY_HUGGINGFACE_TOKEN, null)
    }

    override suspend fun clearHuggingFaceToken() {
        sharedPreferences.edit()
            .remove(KEY_HUGGINGFACE_TOKEN)
            .apply()
    }

    companion object {
        private const val KEY_SELECTED_MODEL = "selected_model"
        private const val KEY_HUGGINGFACE_TOKEN = "huggingface_token"
    }
}