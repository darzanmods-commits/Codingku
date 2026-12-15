package com.codingku.editor.ui.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.codingku.editor.ai.AiClient
import com.codingku.editor.ai.ChatMessage
import com.codingku.editor.data.prefs.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatUiMessage(
    val id: String,
    val role: String,
    val content: String,
    val isStreaming: Boolean = false,
    val error: Boolean = false
)

data class AiUiState(
    val messages: List<ChatUiMessage> = emptyList(),
    val isLoading: Boolean = false
)

class AiAssistantViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = UserPreferences(app)
    private val client = AiClient()

    private val _uiState = MutableStateFlow(AiUiState())
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    fun send(prompt: String, contextCode: String = "") {
        val trimmed = prompt.trim()
        if (trimmed.isBlank() || _uiState.value.isLoading) return

        val userMsg = ChatUiMessage("u${UUID.randomUUID()}", "user", trimmed)
        val assistantId = "a${UUID.randomUUID()}"
        val assistantMsg = ChatUiMessage(assistantId, "assistant", "", isStreaming = true)
        val history = _uiState.value.messages + userMsg

        _uiState.value = _uiState.value.copy(
            messages = history + assistantMsg,
            isLoading = true
        )

        viewModelScope.launch {
            val key = prefs.aiApiKey.first()
            val base = prefs.aiBaseUrl.first()
            val model = prefs.aiModel.first()
            if (key.isBlank() || base.isBlank() || model.isBlank()) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    messages = _uiState.value.messages.map {
                        if (it.id == assistantId) it.copy(
                            content = "AI belum dikonfigurasi. Isi API key, base URL, dan model di Settings terlebih dahulu.",
                            isStreaming = false,
                            error = true
                        ) else it
                    }
                )
                return@launch
            }

            val chatHistory = history
                .filter { it.id != assistantId }
                .map { ChatMessage(it.role, it.content) }
                .toMutableList()

            if (contextCode.isNotBlank()) {
                chatHistory.add(
                    0,
                    ChatMessage(
                        "system",
                        "The user's currently open file for context:\n```\n$contextCode\n```"
                    )
                )
            }

            val result = client.chat(key, base, model, chatHistory) { token ->
                _uiState.value = _uiState.value.copy(
                    messages = _uiState.value.messages.map {
                        if (it.id == assistantId) it.copy(content = it.content + token) else it
                    }
                )
            }

            result.onSuccess { full ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    messages = _uiState.value.messages.map {
                        if (it.id == assistantId) it.copy(content = full, isStreaming = false) else it
                    }
                )
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    messages = _uiState.value.messages.map {
                        if (it.id == assistantId)
                            it.copy(content = "Error: ${e.message}", isStreaming = false, error = true)
                        else it
                    }
                )
            }
        }
    }

    fun reset() {
        _uiState.value = AiUiState()
    }
}
