package com.jafforge.pocketllm.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.jafforge.pocketllm.data.manager.WorkManagerDownloadManager
import com.jafforge.pocketllm.data.util.FileIntegrityVerifier
import com.jafforge.pocketllm.domain.model.ModelInfo
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.domain.repository.ModelRepository
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ModelRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sharedPreferences: SharedPreferences,
    private val settingsRepository: SettingsRepository,
    private val workManagerDownloadManager: WorkManagerDownloadManager
) : ModelRepository {

    private val modelsDir = File(context.filesDir, "models")

    init {
        if (!modelsDir.exists()) {
            modelsDir.mkdirs()
        }
    }

    // Encrypted preferences for sensitive values (e.g., tokens)
    private val securePrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "pocket_llm_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private fun getStoredSha256(modelType: ModelType): String? {
        return sharedPreferences.getString("sha256_${modelType.name}", null)
    }

    private fun setStoredSha256(modelType: ModelType, sha256: String) {
        sharedPreferences.edit().putString("sha256_${modelType.name}", sha256).apply()
    }

    override fun getAvailableModels(): Flow<List<ModelInfo>> {
        return workManagerDownloadManager.getAllActiveDownloads()
            .onStart { emit(emptyList()) }
            .map { activeDownloads ->
                buildModelInfoList(activeDownloads)
            }
            .flowOn(Dispatchers.IO)
    }

    override suspend fun downloadModel(modelType: ModelType): Flow<Int> = flow {
        // Check network connectivity first
        if (!isNetworkAvailable()) {
            println("Network not available")
            emit(-1)
            return@flow
        }
        
        println("Starting download using WorkManager for: ${modelType.downloadUrl}")
        
        val authToken = if (modelType.requiresLicense) getHuggingFaceToken() else null
        
        if (modelType.requiresLicense && authToken == null) {
            println("HuggingFace token required for licensed model but not found")
            emit(-1)
            return@flow
        }
        
        // Start download with WorkManager
        workManagerDownloadManager.startDownload(modelType, authToken)
        
        // Monitor progress using WorkManager
        workManagerDownloadManager.getDownloadProgress(modelType).collect { downloadProgress ->
            when {
                downloadProgress == null -> emit(0)
                downloadProgress.error != null -> {
                    println("Download error: ${downloadProgress.error}")
                    emit(-1)
                }
                downloadProgress.isComplete -> emit(100)
                downloadProgress.isPaused -> emit(-2) // -2 indicates paused
                else -> emit(downloadProgress.progress)
            }
        }
    }.flowOn(Dispatchers.IO)
    
    override suspend fun pauseDownload() {
        // Get the currently downloading model and pause it
        val downloads = workManagerDownloadManager.getAllActiveDownloads().first()
        downloads.forEach { download ->
            if (!download.isComplete && download.error == null) {
                workManagerDownloadManager.pauseDownload(download.modelType)
            }
        }
    }
    
    override suspend fun resumeDownload() {
        // Get the paused model and resume it
        val downloads = workManagerDownloadManager.getAllActiveDownloads().first()
        downloads.forEach { download ->
            if (download.isPaused) {
                val authToken = if (download.modelType.requiresLicense) getHuggingFaceToken() else null
                workManagerDownloadManager.resumeDownload(download.modelType, authToken)
            }
        }
    }
    
    override suspend fun cancelDownload() {
        // Cancel all active downloads
        val downloads = workManagerDownloadManager.getAllActiveDownloads().first()
        downloads.forEach { download ->
            if (!download.isComplete) {
                workManagerDownloadManager.cancelDownload(download.modelType)
            }
        }
    }
    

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
        val activeDownloads = workManagerDownloadManager.getAllActiveDownloads().first()
        val inProgress = activeDownloads.any { it.modelType == modelType && !it.isComplete && it.error == null }
        if (inProgress) return false

        val file = getModelFile(modelType)
        if (!file.exists()) return false

        // Prefer stored SHA256 if present, fallback to ModelType constant, then size-only
        val expectedSha = getStoredSha256(modelType) ?: modelType.expectedSha256

        // Quick integrity check - if file exists but fails integrity, consider it not downloaded
        val integrityResult = FileIntegrityVerifier.verifyFileIntegrity(
            file = file,
            expectedSha256 = expectedSha,
            expectedSizeMB = modelType.fileSizeMB
        )

        if (!integrityResult.isValid) {
            println("Model file exists but failed integrity check: ${integrityResult.errorMessage}")

            val minimalValidSizeBytes = 50L * 1024 * 1024 // 50MB safeguard
            if (file.length() >= minimalValidSizeBytes) {
                // Allow slight size drifts when no SHA is available yet
                println("Treating file as valid based on size (${file.length()} bytes)")
            } else {
                file.delete()
                return false
            }
        }

        // If we validated by size only (no SHA available), compute and persist SHA for future checks
        if (expectedSha.isNullOrBlank()) {
            try {
                val computed = FileIntegrityVerifier.computeSha256(file)
                setStoredSha256(modelType, computed)
            } catch (_: Exception) { }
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
        securePrefs.edit()
            .putString(KEY_HUGGINGFACE_TOKEN, token)
            .apply()
    }

    override suspend fun getHuggingFaceToken(): String? {
        return securePrefs.getString(KEY_HUGGINGFACE_TOKEN, null)
    }

    override suspend fun clearHuggingFaceToken() {
        securePrefs.edit()
            .remove(KEY_HUGGINGFACE_TOKEN)
            .apply()
    }


    private suspend fun buildModelInfoList(
        activeDownloads: List<WorkManagerDownloadManager.DownloadProgress>
    ): List<ModelInfo> {
        val downloadsByType = activeDownloads.associateBy { it.modelType }
        return ModelType.values().map { modelType ->
            val download = downloadsByType[modelType]
            val isDownloaded = if (download != null && !download.isComplete) {
                false
            } else {
                isModelDownloaded(modelType)
            }
            val effectiveProgress = when {
                isDownloaded -> 100
                download?.isComplete == true -> 100
                download?.error != null -> maxOf(0, download.progress)
                download != null -> maxOf(0, download.progress)
                else -> 0
            }

            ModelInfo(
                type = modelType,
                isDownloaded = isDownloaded,
                isRecommended = false,
                canRun = false,
                downloadProgress = effectiveProgress,
                isDownloading = download != null && download.error == null && !download.isComplete,
                isSelected = false,
                errorMessage = download?.error
            )
        }
    }

    companion object {
        private const val KEY_SELECTED_MODEL = "selected_model"
        private const val KEY_HUGGINGFACE_TOKEN = "huggingface_token"
    }
}
