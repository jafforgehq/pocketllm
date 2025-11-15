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
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val workManager = WorkManager.getInstance(context)

    data class DownloadProgress(
        val progress: Int,
        val isComplete: Boolean = false,
        val error: String? = null
    )

    fun startSingleModelDownload(url: String, fileName: String, authToken: String?, expectedSizeMB: Int = 0) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true)
            .build()

        val downloadRequest = OneTimeWorkRequestBuilder<SimpleModelDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    SimpleModelDownloadWorker.KEY_DOWNLOAD_URL to url,
                    SimpleModelDownloadWorker.KEY_FILE_NAME to fileName,
                    SimpleModelDownloadWorker.KEY_AUTH_TOKEN to authToken,
                    "expected_size_mb" to expectedSizeMB
                )
            )
            .build()

        workManager.enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            downloadRequest
        )
    }

    fun getSingleModelProgress(): Flow<DownloadProgress?> {
        return workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME)
            .map { workInfoList ->
                val workInfo = workInfoList.firstOrNull()
                if (workInfo != null) {
                    val data = if (workInfo.state.isFinished) {
                        workInfo.outputData
                    } else {
                        workInfo.progress
                    }

                    val progress = when {
                        workInfo.state == WorkInfo.State.SUCCEEDED -> 100
                        else -> data.getInt(SimpleModelDownloadWorker.KEY_PROGRESS, 0)
                    }

                    val isComplete = workInfo.state == WorkInfo.State.SUCCEEDED

                    val errorMessage = workInfo.progress.getString(SimpleModelDownloadWorker.KEY_ERROR_MESSAGE)
                        ?: workInfo.outputData.getString(SimpleModelDownloadWorker.KEY_ERROR_MESSAGE)

                    DownloadProgress(
                        progress = maxOf(0, progress),
                        isComplete = isComplete,
                        error = errorMessage
                    )
                } else {
                    null
                }
            }
    }

    companion object {
        private const val WORK_NAME = "model_download"
    }
}
