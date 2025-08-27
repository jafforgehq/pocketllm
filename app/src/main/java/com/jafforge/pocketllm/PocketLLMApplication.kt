package com.jafforge.pocketllm

import android.app.Application
import androidx.work.Configuration
import com.jafforge.pocketllm.data.manager.WorkManagerDownloadManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class PocketLLMApplication : Application(), Configuration.Provider {
    
    @Inject
    lateinit var workManagerDownloadManager: WorkManagerDownloadManager
    
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
    
    override fun onCreate() {
        super.onCreate()
        
        // WorkManager initialization is handled automatically via Configuration.Provider
        println("PocketLLM Application started with WorkManager support")
    }
}