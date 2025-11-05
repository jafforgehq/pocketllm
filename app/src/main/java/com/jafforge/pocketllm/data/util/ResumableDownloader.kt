package com.jafforge.pocketllm.data.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

class ResumableDownloader(private val context: Context) {
    
    private val downloadStates = ConcurrentHashMap<String, DownloadState>()
    private val stateMutex = Mutex()
    
    companion object {
        private const val BUFFER_SIZE = 8192
        private const val CONNECT_TIMEOUT = 30_000 // 30 seconds
        private const val READ_TIMEOUT = 0 // No read timeout for large files
        private const val MAX_REDIRECTS = 5
    }
    
    private data class DownloadState(
        val isPaused: AtomicBoolean = AtomicBoolean(false),
        val isCancelled: AtomicBoolean = AtomicBoolean(false),
        var connection: HttpURLConnection? = null
    )

    /**
     * Downloads a file with resume support, pause/resume control, and progress updates
     */
    suspend fun downloadWithResume(
        url: String,
        destinationFile: File,
        authToken: String? = null,
        expectedSizeMB: Int? = null,
        expectedSha256: String? = null
    ): Flow<DownloadResult> = flow {
        val downloadKey = "${url}_${destinationFile.absolutePath}"
        
        stateMutex.withLock {
            downloadStates[downloadKey] = DownloadState()
        }
        try {
            // Create parent directories if they don't exist
            destinationFile.parentFile?.mkdirs()
            
            // Check if file already exists and is complete
            if (destinationFile.exists() && expectedSha256 != null) {
                val integrityResult = FileIntegrityVerifier.verifyFileIntegrity(
                    file = destinationFile,
                    expectedSha256 = expectedSha256,
                    expectedSizeMB = expectedSizeMB ?: 0
                )
                if (integrityResult.isValid) {
                    emit(DownloadResult.Progress(100))
                    emit(DownloadResult.Success(destinationFile))
                    return@flow
                }
            }
            
            var redirectCount = 0
            var currentUrl = url
            
            while (redirectCount < MAX_REDIRECTS) {
                val connection = createConnection(currentUrl, authToken, destinationFile)
                
                val responseCode = connection.responseCode
                println("HTTP Response: $responseCode for URL: $currentUrl")
                
                when (responseCode) {
                    HttpURLConnection.HTTP_OK,
                    HttpURLConnection.HTTP_PARTIAL -> {
                        println("Starting download from connection, content length: ${connection.contentLengthLong}")
                        downloadFromConnection(connection, destinationFile, expectedSha256, expectedSizeMB)
                            .collect { result -> emit(result) }
                        return@flow
                    }
                    HttpURLConnection.HTTP_MOVED_PERM,
                    HttpURLConnection.HTTP_MOVED_TEMP,
                    HttpURLConnection.HTTP_SEE_OTHER,
                    307, 308 -> {
                        currentUrl = connection.getHeaderField("Location")
                            ?: throw DownloadError.NetworkError("Redirect without location header")
                        redirectCount++
                        connection.disconnect()
                    }
                    HttpURLConnection.HTTP_UNAUTHORIZED -> {
                        connection.disconnect()
                        throw DownloadError.NetworkError("Unauthorized - check authentication token")
                    }
                    HttpURLConnection.HTTP_FORBIDDEN -> {
                        connection.disconnect()
                        throw DownloadError.NetworkError("Forbidden - access denied")
                    }
                    HttpURLConnection.HTTP_NOT_FOUND -> {
                        connection.disconnect()
                        throw DownloadError.NetworkError("File not found")
                    }
                    else -> {
                        connection.disconnect()
                        throw DownloadError.ServerError(responseCode, "HTTP $responseCode")
                    }
                }
            }
            
            throw DownloadError.NetworkError("Too many redirects")
            
        } catch (e: DownloadError) {
            emit(DownloadResult.Error(e))
        } catch (e: IOException) {
            emit(DownloadResult.Error(DownloadError.NetworkError(e.message ?: "Network error")))
        } catch (e: Exception) {
            emit(DownloadResult.Error(DownloadError.UnknownError(e.message ?: "Unknown error")))
        } finally {
            stateMutex.withLock {
                downloadStates[downloadKey]?.connection?.disconnect()
                downloadStates.remove(downloadKey)
            }
        }
    }.flowOn(Dispatchers.IO)
    
    /**
     * Pauses a download
     */
    suspend fun pauseDownload(url: String, destinationFile: File) {
        val downloadKey = "${url}_${destinationFile.absolutePath}"
        stateMutex.withLock {
            downloadStates[downloadKey]?.isPaused?.set(true)
        }
    }
    
    /**
     * Resumes a paused download
     */
    suspend fun resumeDownload(url: String, destinationFile: File) {
        val downloadKey = "${url}_${destinationFile.absolutePath}"
        stateMutex.withLock {
            downloadStates[downloadKey]?.isPaused?.set(false)
        }
    }
    
    /**
     * Cancels a download
     */
    suspend fun cancelDownload(url: String, destinationFile: File) {
        val downloadKey = "${url}_${destinationFile.absolutePath}"
        stateMutex.withLock {
            downloadStates[downloadKey]?.let { state ->
                state.isCancelled.set(true)
                state.connection?.disconnect()
            }
        }
    }
    
    /**
     * Checks if a download is currently paused
     */
    suspend fun isDownloadPaused(url: String, destinationFile: File): Boolean {
        val downloadKey = "${url}_${destinationFile.absolutePath}"
        return stateMutex.withLock {
            downloadStates[downloadKey]?.isPaused?.get() ?: false
        }
    }
    
    /**
     * Checks if a download is currently cancelled
     */
    suspend fun isDownloadCancelled(url: String, destinationFile: File): Boolean {
        val downloadKey = "${url}_${destinationFile.absolutePath}"
        return stateMutex.withLock {
            downloadStates[downloadKey]?.isCancelled?.get() ?: false
        }
    }
    
    private suspend fun createConnection(
        url: String,
        authToken: String?,
        destinationFile: File
    ): HttpURLConnection = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        val downloadKey = "${url}_${destinationFile.absolutePath}"
        
        stateMutex.withLock {
            downloadStates[downloadKey]?.connection = connection
        }
        
        connection.apply {
            connectTimeout = CONNECT_TIMEOUT
            readTimeout = READ_TIMEOUT
            requestMethod = "GET"
            
            // Add authentication header if provided
            authToken?.let { token ->
                setRequestProperty("Authorization", "Bearer $token")
            }
            
            // Add User-Agent
            setRequestProperty("User-Agent", "PocketLLM-Android/1.0")
            
            // Support resume if partial file exists
            if (destinationFile.exists() && destinationFile.length() > 0) {
                setRequestProperty("Range", "bytes=${destinationFile.length()}-")
            }
        }
        
        connection
    }
    
    private suspend fun downloadFromConnection(
        connection: HttpURLConnection,
        destinationFile: File,
        expectedSha256: String?,
        expectedSizeMB: Int?
    ): Flow<DownloadResult> = flow {
        val downloadKey = "${connection.url}_${destinationFile.absolutePath}"
        
        try {
            val isResume = connection.responseCode == HttpURLConnection.HTTP_PARTIAL
            val resumeOffset = if (isResume) destinationFile.length() else 0
            val contentLength = connection.contentLengthLong
            val totalSize = if (isResume && contentLength > 0) {
                contentLength + resumeOffset
            } else {
                contentLength
            }
            
            connection.inputStream.use { input ->
                FileOutputStream(destinationFile, isResume).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var totalBytesRead = resumeOffset
                    var lastEmittedProgress = 0
                    
                    if (totalSize > 0) {
                        val initialProgress = ((resumeOffset * 100) / totalSize).toInt().coerceIn(0, 99)
                        if (isResume && initialProgress in 1..99) {
                            emit(DownloadResult.Progress(initialProgress))
                        } else {
                            emit(DownloadResult.Progress(0))
                        }
                        lastEmittedProgress = initialProgress
                    } else {
                        emit(DownloadResult.Progress(0))
                    }
                    
                    while (true) {
                        // Check if download is cancelled
                        val state = stateMutex.withLock { downloadStates[downloadKey] }
                        if (state?.isCancelled?.get() == true) {
                            emit(DownloadResult.Error(DownloadError.NetworkError("Download cancelled")))
                            return@flow
                        }
                        
                        // Check if download is paused
                        while (state?.isPaused?.get() == true) {
                            emit(DownloadResult.Paused)
                            kotlinx.coroutines.delay(1000) // Check every second
                            
                            // Check if cancelled while paused
                            if (state.isCancelled.get()) {
                                emit(DownloadResult.Error(DownloadError.NetworkError("Download cancelled")))
                                return@flow
                            }
                        }
                        
                        val bytesRead = input.read(buffer)
                        if (bytesRead == -1) break
                        
                        output.write(buffer, 0, bytesRead)
                        totalBytesRead += bytesRead
                        
                        // Emit progress updates (more frequently for debugging)
                        if (totalSize > 0) {
                            val progress = ((totalBytesRead * 100) / totalSize).toInt()
                            if (progress > lastEmittedProgress) {
                                println("Download progress: $progress% ($totalBytesRead / $totalSize bytes)")
                                emit(DownloadResult.Progress(progress))
                                lastEmittedProgress = progress
                            }
                        } else {
                            // For indeterminate progress, emit based on bytes downloaded
                            val progressMB = totalBytesRead / (1024 * 1024)
                            if (progressMB > lastEmittedProgress) {
                                println("Downloaded ${progressMB}MB (indeterminate size)")
                                emit(DownloadResult.Progress(0)) // 0 indicates indeterminate
                                lastEmittedProgress = progressMB.toInt()
                            }
                        }
                    }
                    
                    output.flush()
                }
            }
            
            connection.disconnect()
            
            // Verify file integrity if expected values provided
            if (expectedSha256 != null) {
                val integrityResult = FileIntegrityVerifier.verifyFileIntegrity(
                    file = destinationFile,
                    expectedSha256 = expectedSha256,
                    expectedSizeMB = expectedSizeMB ?: 0
                )
                
                if (!integrityResult.isValid) {
                    destinationFile.delete()
                    throw DownloadError.IntegrityError(integrityResult.errorMessage)
                }
            }
            
            emit(DownloadResult.Progress(100))
            emit(DownloadResult.Success(destinationFile))
            
        } catch (e: IOException) {
            connection.disconnect()
            throw DownloadError.NetworkError(e.message ?: "Network error during download")
        }
    }
}

sealed class DownloadResult {
    data class Progress(val percentage: Int) : DownloadResult()
    data class Success(val file: File) : DownloadResult()
    data class Error(val error: DownloadError) : DownloadResult()
    object Paused : DownloadResult()
    object Resumed : DownloadResult()
}
