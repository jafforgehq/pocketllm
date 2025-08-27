package com.jafforge.pocketllm.di

import android.content.Context
import android.content.SharedPreferences
import com.jafforge.pocketllm.data.repository.ChatHistoryRepositoryImpl
import com.jafforge.pocketllm.data.repository.ChatRepositoryImpl
import com.jafforge.pocketllm.data.repository.DeviceRepositoryImpl
import com.jafforge.pocketllm.data.repository.ModelRepositoryImpl
import com.jafforge.pocketllm.data.repository.OnboardingRepository
import com.jafforge.pocketllm.data.repository.SessionNavigationRepository
import com.jafforge.pocketllm.data.repository.SettingsRepositoryImpl
import com.jafforge.pocketllm.domain.repository.ChatHistoryRepository
import com.jafforge.pocketllm.domain.repository.ChatRepository
import com.jafforge.pocketllm.domain.repository.DeviceRepository
import com.jafforge.pocketllm.domain.repository.ModelRepository
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import com.jafforge.pocketllm.data.util.ResumableDownloader
import com.jafforge.pocketllm.data.manager.WorkManagerDownloadManager
import com.jafforge.pocketllm.service.DownloadNotificationHelper
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    
    @Provides
    @Singleton
    fun provideSharedPreferences(
        @ApplicationContext context: Context
    ): SharedPreferences {
        return context.getSharedPreferences("pocket_llm_prefs", Context.MODE_PRIVATE)
    }
    
    @Provides
    @Singleton
    fun provideWorkManagerDownloadManager(
        @ApplicationContext context: Context,
        notificationHelper: DownloadNotificationHelper
    ): WorkManagerDownloadManager {
        return WorkManagerDownloadManager(context, notificationHelper)
    }
    
    @Provides
    @Singleton
    fun provideDownloadNotificationHelper(
        @ApplicationContext context: Context
    ): DownloadNotificationHelper {
        return DownloadNotificationHelper(context)
    }
    
    @Provides
    @Singleton
    fun provideResumableDownloader(
        @ApplicationContext context: Context
    ): ResumableDownloader {
        return ResumableDownloader(context)
    }
    
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    @Binds
    @Singleton
    abstract fun bindModelRepository(
        modelRepositoryImpl: ModelRepositoryImpl
    ): ModelRepository
    
    @Binds
    @Singleton
    abstract fun bindChatRepository(
        chatRepositoryImpl: ChatRepositoryImpl
    ): ChatRepository
    
    @Binds
    @Singleton
    abstract fun bindDeviceRepository(
        deviceRepositoryImpl: DeviceRepositoryImpl
    ): DeviceRepository
    
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        settingsRepositoryImpl: SettingsRepositoryImpl
    ): SettingsRepository
    
    @Binds
    @Singleton
    abstract fun bindChatHistoryRepository(
        chatHistoryRepositoryImpl: ChatHistoryRepositoryImpl
    ): ChatHistoryRepository
    
}