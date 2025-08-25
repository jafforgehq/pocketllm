package com.jafforge.pocketllm.data.repository

import android.app.DownloadManager
import android.content.Context
import android.content.SharedPreferences
import android.database.Cursor
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Environment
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
        
        println("Starting download for URL: ${modelType.downloadUrl}")
        println("Internal files dir: ${context.filesDir}")
        
        // Use app's external files directory (doesn't require permissions)
        val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "downloads").also { it.mkdirs() }
        
        val tempFile = File(downloadDir, "${modelType.fileName}.tmp")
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
                    "${modelType.fileName}.tmp"
                )
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)

            // Add authentication headers for licensed models
            if (modelType.requiresLicense) {
                val token = getHuggingFaceToken()
                if (token != null) {
                    request.addRequestHeader("Authorization", "Bearer $token")
                } else {
                    println("ERROR: HuggingFace token required for licensed model but not found")
                    emit(-1)
                    return@flow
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
                                File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "${modelType.fileName}.tmp"),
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
                                println("Moving file from ${foundFile.absolutePath} to ${finalFile.absolutePath}")
                                foundFile.copyTo(finalFile, overwrite = true)
                                foundFile.delete()
                                println("File moved successfully. Final file size: ${finalFile.length()} bytes")
                                emit(100)
                            } else {
                                println("ERROR: No downloaded file found in any expected location!")
                                downloadedFiles.forEach { file ->
                                    println("  Checked: ${file.absolutePath} - exists: ${file.exists()}, size: ${if (file.exists()) file.length() else "N/A"}")
                                }
                                emit(-1)
                            }
                            isDownloading = false
                        }
                        
                        DownloadManager.STATUS_FAILED -> {
                            cursor.close()
                            val errorMsg = when (reason) {
                                DownloadManager.ERROR_HTTP_DATA_ERROR -> "HTTP data error"
                                DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> "Unhandled HTTP code" 
                                DownloadManager.ERROR_FILE_ERROR -> "File error"
                                DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Insufficient space"
                                DownloadManager.ERROR_CANNOT_RESUME -> "Cannot resume"
                                DownloadManager.ERROR_DEVICE_NOT_FOUND -> "Device not found"
                                DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Too many redirects"
                                DownloadManager.ERROR_UNKNOWN -> "Unknown error"
                                else -> "Error code $reason"
                            }
                            println("Download failed: $errorMsg")
                            emit(-1)
                            isDownloading = false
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
                    if (attempts > 5) {
                        emit(-1)
                        isDownloading = false
                    }
                }
            }
            
        } catch (e: Exception) {
            println("Download exception: ${e.message}")
            e.printStackTrace()
            emit(-1)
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
        return getModelFile(modelType).exists()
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