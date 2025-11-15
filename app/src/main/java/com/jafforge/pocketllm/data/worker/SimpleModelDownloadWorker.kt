package com.jafforge.pocketllm.data.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class SimpleModelDownloadWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val KEY_DOWNLOAD_URL = "download_url"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_AUTH_TOKEN = "auth_token"
        const val KEY_PROGRESS = "progress"
        const val KEY_ERROR_MESSAGE = "error_message"
        private const val BUFFER_SIZE = 32 * 1024
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val downloadUrl = inputData.getString(KEY_DOWNLOAD_URL)
            ?: return@withContext Result.failure(workDataOf(KEY_ERROR_MESSAGE to "Download URL not provided"))

        val fileName = inputData.getString(KEY_FILE_NAME)
            ?: return@withContext Result.failure(workDataOf(KEY_ERROR_MESSAGE to "File name not provided"))

        val authToken = inputData.getString(KEY_AUTH_TOKEN)

        val modelsDir = File(applicationContext.filesDir, "models")
        if (!modelsDir.exists()) {
            modelsDir.mkdirs()
        }

        val destinationFile = File(modelsDir, fileName)
        var connection: HttpURLConnection? = null

        return@withContext try {
            Log.d("SimpleModelDownloadWorker", "Starting download from: $downloadUrl")
            setProgress(workDataOf(KEY_PROGRESS to 0))

            val url = URL(downloadUrl)
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 30000
            connection.readTimeout = 30000

            authToken?.let {
                connection.setRequestProperty("Authorization", "Bearer $it")
            }

            connection.connect()
            Log.d("SimpleModelDownloadWorker", "Connected, response code: ${connection.responseCode}")

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR_MESSAGE to "Server returned ${connection.responseCode}")
                )
            }

            var fileSize = connection.contentLength.toLong()
            Log.d("SimpleModelDownloadWorker", "File size from server: $fileSize bytes")

            // If server doesn't provide content length, get it from input data
            if (fileSize <= 0) {
                val expectedSizeMB = inputData.getInt("expected_size_mb", 0)
                if (expectedSizeMB > 0) {
                    fileSize = expectedSizeMB * 1024L * 1024L
                    Log.d("SimpleModelDownloadWorker", "Using expected file size: $fileSize bytes")
                }
            }

            var downloadedSize = 0L
            var lastReportedProgress = 0

            connection.inputStream.use { input ->
                FileOutputStream(destinationFile).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var bytesRead: Int

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloadedSize += bytesRead

                        if (fileSize > 0) {
                            val currentProgress = ((downloadedSize * 100) / fileSize).toInt().coerceAtMost(99)
                            if (currentProgress > lastReportedProgress) {
                                lastReportedProgress = currentProgress
                                setProgress(workDataOf(KEY_PROGRESS to currentProgress))
                                Log.d("SimpleModelDownloadWorker", "Progress: $currentProgress% ($downloadedSize / $fileSize)")
                            }
                        }
                    }
                }
            }

            Log.d("SimpleModelDownloadWorker", "Download complete")

            Result.success(workDataOf(KEY_PROGRESS to 100))

        } catch (e: Exception) {
            Log.e("SimpleModelDownloadWorker", "Download failed", e)
            if (destinationFile.exists()) {
                destinationFile.delete()
            }

            Result.failure(
                workDataOf(KEY_ERROR_MESSAGE to (e.message ?: "Download failed"))
            )
        } finally {
            connection?.disconnect()
        }
    }
}
