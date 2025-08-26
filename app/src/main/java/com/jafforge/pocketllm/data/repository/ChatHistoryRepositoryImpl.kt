package com.jafforge.pocketllm.data.repository

import android.content.Context
import com.jafforge.pocketllm.domain.model.ChatSession
import com.jafforge.pocketllm.domain.repository.ChatHistoryRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatHistoryRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : ChatHistoryRepository {

    private val historyDir = File(context.filesDir, "chat_history")
    private val json = Json { 
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    
    private val _chatSessions = MutableStateFlow<List<ChatSession>>(emptyList())
    
    init {
        if (!historyDir.exists()) {
            historyDir.mkdirs()
        }
        // Load existing sessions on init
        try {
            val sessions = loadAllSessions()
            _chatSessions.value = sessions.sortedByDescending { it.updatedAt }
        } catch (e: Exception) {
            println("Error loading chat history: ${e.message}")
            _chatSessions.value = emptyList()
        }
    }

    override suspend fun saveChatSession(session: ChatSession) {
        withContext(Dispatchers.IO) {
            try {
                val file = File(historyDir, "${session.id}.json")
                val jsonString = json.encodeToString(session)
                file.writeText(jsonString)
                
                // Update in-memory list
                val currentSessions = _chatSessions.value.toMutableList()
                val existingIndex = currentSessions.indexOfFirst { it.id == session.id }
                if (existingIndex != -1) {
                    currentSessions[existingIndex] = session
                } else {
                    currentSessions.add(session)
                }
                _chatSessions.value = currentSessions.sortedByDescending { it.updatedAt }
            } catch (e: Exception) {
                println("Error saving chat session: ${e.message}")
            }
        }
    }

    override suspend fun updateChatSession(session: ChatSession) {
        saveChatSession(session.copy(updatedAt = System.currentTimeMillis()))
    }

    override suspend fun deleteChatSession(sessionId: String) {
        withContext(Dispatchers.IO) {
            try {
                // First, update in-memory list
                val currentSessions = _chatSessions.value.toMutableList()
                val sessionToRemove = currentSessions.find { it.id == sessionId }
                if (sessionToRemove != null) {
                    currentSessions.remove(sessionToRemove)
                    _chatSessions.value = currentSessions.sortedByDescending { it.updatedAt }
                    
                    // Then delete the file
                    val file = File(historyDir, "$sessionId.json")
                    if (file.exists()) {
                        file.delete()
                        println("Deleted session file: $sessionId")
                    }
                } else {
                    println("Session $sessionId not found in memory, trying to delete file anyway")
                    val file = File(historyDir, "$sessionId.json")
                    if (file.exists()) {
                        file.delete()
                    }
                }
            } catch (e: Exception) {
                println("Error deleting chat session $sessionId: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    override suspend fun getChatSession(sessionId: String): ChatSession? {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(historyDir, "$sessionId.json")
                if (file.exists()) {
                    val jsonString = file.readText()
                    if (jsonString.isNotBlank()) {
                        val session = json.decodeFromString<ChatSession>(jsonString)
                        println("Successfully loaded session: ${session.title}")
                        session
                    } else {
                        println("Session file $sessionId is empty")
                        null
                    }
                } else {
                    println("Session file $sessionId does not exist")
                    null
                }
            } catch (e: Exception) {
                println("Error loading chat session $sessionId: ${e.message}")
                e.printStackTrace()
                null
            }
        }
    }

    override fun getAllChatSessions(): Flow<List<ChatSession>> {
        return _chatSessions.asStateFlow()
    }

    override suspend fun clearAllHistory() {
        withContext(Dispatchers.IO) {
            try {
                if (historyDir.exists()) {
                    historyDir.listFiles()?.forEach { it.delete() }
                }
                _chatSessions.value = emptyList()
            } catch (e: Exception) {
                println("Error clearing chat history: ${e.message}")
            }
        }
    }

    private fun loadAllSessions(): List<ChatSession> {
        return try {
            historyDir.listFiles { _, name -> name.endsWith(".json") }
                ?.mapNotNull { file ->
                    try {
                        val jsonString = file.readText()
                        json.decodeFromString<ChatSession>(jsonString)
                    } catch (e: Exception) {
                        println("Error loading session file ${file.name}: ${e.message}")
                        null
                    }
                } ?: emptyList()
        } catch (e: Exception) {
            println("Error loading all sessions: ${e.message}")
            emptyList()
        }
    }
}