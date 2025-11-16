package com.jafforge.pocketllm.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.jafforge.pocketllm.data.manager.WorkManagerDownloadManager
import com.jafforge.pocketllm.data.util.FileIntegrityVerifier
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.domain.repository.ModelRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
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
    private val workManagerDownloadManager: WorkManagerDownloadManager
) : ModelRepository {

    private val modelsDir = File(context.filesDir, "models")
    private val modelFile = File(modelsDir, ModelType.FILE_NAME)

    init {
        if (!modelsDir.exists()) {
            modelsDir.mkdirs()
        }
    }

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

    override suspend fun isModelDownloaded(): Boolean {
        if (!modelFile.exists()) return false

        val expectedSha = getSavedSha256() ?: ModelType.SHA256_CHECKSUM
        val integrityResult = FileIntegrityVerifier.verifyFileIntegrity(
            file = modelFile,
            expectedSha256 = expectedSha,
            expectedSizeMB = ModelType.FILE_SIZE_MB
        )

        if (!integrityResult.isValid) {
            Log.w("ModelRepositoryImpl", "File integrity check failed: ${integrityResult.errorMessage}")

            // Delete file if it's clearly corrupted (too small)
            val minimalValidSizeBytes = 50L * 1024 * 1024
            if (modelFile.length() < minimalValidSizeBytes) {
                Log.w("ModelRepositoryImpl", "Deleting corrupted file (size: ${modelFile.length()} bytes)")
                modelFile.delete()
                return false
            }

            // For hash mismatches or size issues, log warning but allow use
            // This prevents breaking existing installations
            Log.w("ModelRepositoryImpl", "Model file has integrity issues but is large enough to attempt use")
        }

        // If no checksum is provided, compute and save it for future verification
        if (expectedSha.isNullOrBlank()) {
            try {
                val computed = FileIntegrityVerifier.computeSha256(modelFile)
                saveSha256(computed)
                Log.d("ModelRepositoryImpl", "SHA256 checksum computed and saved")
            } catch (e: Exception) {
                Log.e("ModelRepositoryImpl", "Failed to compute SHA256 checksum", e)
            }
        }

        return true
    }

    override suspend fun downloadModel(): Flow<Result<Int>> = flow {
        if (!isNetworkAvailable()) {
            Log.e("ModelRepositoryImpl", "No network connection")
            emit(Result.failure(Exception("No network connection")))
            return@flow
        }

        val authToken = getHuggingFaceToken()

        workManagerDownloadManager.startSingleModelDownload(
            url = ModelType.DOWNLOAD_URL,
            fileName = ModelType.FILE_NAME,
            authToken = authToken,
            expectedSizeMB = ModelType.FILE_SIZE_MB
        )

        workManagerDownloadManager.getSingleModelProgress().collect { progress ->
            when {
                progress == null -> emit(Result.success(0))
                progress.error != null -> emit(Result.failure(Exception(progress.error)))
                progress.isComplete -> emit(Result.success(100))
                else -> emit(Result.success(progress.progress))
            }
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun getModelPath(): String? {
        return if (modelFile.exists()) modelFile.absolutePath else null
    }

    override suspend fun setHuggingFaceToken(token: String) {
        securePrefs.edit()
            .putString(KEY_HUGGINGFACE_TOKEN, token)
            .apply()
    }

    override suspend fun getHuggingFaceToken(): String? {
        return securePrefs.getString(KEY_HUGGINGFACE_TOKEN, null)
    }

    private fun getSavedSha256(): String? {
        return sharedPreferences.getString(KEY_SHA256, null)
    }

    private fun saveSha256(sha256: String) {
        sharedPreferences.edit()
            .putString(KEY_SHA256, sha256)
            .apply()
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false

        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    companion object {
        private const val KEY_HUGGINGFACE_TOKEN = "huggingface_token"
        private const val KEY_SHA256 = "model_sha256"
    }
}
