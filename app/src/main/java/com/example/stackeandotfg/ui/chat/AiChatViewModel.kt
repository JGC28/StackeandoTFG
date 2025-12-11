package com.example.stackeandotfg.ui.chat

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.util.UUID

enum class ChatRole { USER, ASSISTANT }

data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class AiChatUiState(
    val input: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val isTyping: Boolean = false,

    val error: String? = null,
    val info: String? = null,

    // ✅ NUEVO: guardado de conversaciones
    val saving: Boolean = false,
    val loadingSaved: Boolean = false,
    val showSavedSheet: Boolean = false,
    val savedConversations: List<AiChatStorageRepository.SavedConversationLite> = emptyList()
)

class AiChatViewModel(
    private val engine: GeminiChatEngine = GeminiChatEngine(),
    private val storage: AiChatStorageRepository = AiChatStorageRepository()
) : ViewModel() {

    private val welcomeMessage = ChatMessage(
        id = "welcome",
        role = ChatRole.ASSISTANT,
        text = "Hola 👋 Soy tu Chef IA. Mi especialidad es cocina, compra y despensa, " +
                "pero puedes preguntarme de cualquier tema."
    )

    private val _state = mutableStateOf(
        AiChatUiState(messages = listOf(welcomeMessage))
    )

    val state: AiChatUiState
        get() = _state.value

    fun onInputChange(new: String) {
        _state.value = _state.value.copy(input = new, error = null, info = null)
    }

    fun clearChat() {
        _state.value = AiChatUiState(
            messages = listOf(
                ChatMessage(
                    id = "welcome_clean",
                    role = ChatRole.ASSISTANT,
                    text = "Chat limpio ✅ Soy Chef IA: experto en cocina y despensa, " +
                            "pero listo para cualquier tema."
                )
            )
        )
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    fun clearInfo() {
        _state.value = _state.value.copy(info = null)
    }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        if (_state.value.isTyping) return

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = ChatRole.USER,
            text = trimmed
        )

        _state.value = _state.value.copy(
            messages = _state.value.messages + userMsg,
            input = "",
            error = null,
            info = null
        )

        viewModelScope.launch {
            _state.value = _state.value.copy(isTyping = true)

            val answer = runCatching {
                engine.reply(trimmed)
            }.getOrElse {
                "Ahora mismo el modelo no está disponible. Inténtalo de nuevo en un momento."
            }

            val aiMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                role = ChatRole.ASSISTANT,
                text = answer
            )

            _state.value = _state.value.copy(
                isTyping = false,
                messages = _state.value.messages + aiMsg,
                error = if (answer.startsWith("Falta la API Key")) answer else null
            )
        }
    }

    // -------------------- ✅ NUEVO: GUARDAR CONVERSACIÓN --------------------

    fun saveCurrentConversation() {
        val msgs = _state.value.messages
        if (msgs.isEmpty() || _state.value.saving) {
            _state.value = _state.value.copy(error = "No hay conversación para guardar.")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null, info = null)

            runCatching {
                storage.saveConversation(msgs)
            }.onSuccess {
                _state.value = _state.value.copy(
                    saving = false,
                    info = "✅ Conversación guardada"
                )
                // refrescar listado si está abierto
                if (_state.value.showSavedSheet) {
                    loadSavedConversations()
                }
            }.onFailure { e ->
                _state.value = _state.value.copy(
                    saving = false,
                    error = e.message ?: "Error al guardar conversación"
                )
            }
        }
    }

    // -------------------- ✅ NUEVO: LISTAR / ABRIR GUARDADAS --------------------

    fun openSavedSheet() {
        _state.value = _state.value.copy(showSavedSheet = true, error = null, info = null)
        loadSavedConversations()
    }

    fun closeSavedSheet() {
        _state.value = _state.value.copy(showSavedSheet = false)
    }

    fun loadSavedConversations() {
        if (_state.value.loadingSaved) return

        viewModelScope.launch {
            _state.value = _state.value.copy(loadingSaved = true, error = null)

            runCatching {
                storage.listConversations()
            }.onSuccess { list ->
                _state.value = _state.value.copy(
                    loadingSaved = false,
                    savedConversations = list
                )
            }.onFailure { e ->
                _state.value = _state.value.copy(
                    loadingSaved = false,
                    error = e.message ?: "Error al cargar conversaciones guardadas"
                )
            }
        }
    }

    fun loadConversation(conv: AiChatStorageRepository.SavedConversationLite) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                loadingSaved = true,
                error = null,
                info = null
            )

            runCatching {
                storage.loadConversationMessages(conv.id)
            }.onSuccess { msgs ->
                _state.value = _state.value.copy(
                    loadingSaved = false,
                    showSavedSheet = false,
                    messages = if (msgs.isEmpty()) listOf(welcomeMessage) else msgs,
                    info = "Conversación cargada"
                )
            }.onFailure { e ->
                _state.value = _state.value.copy(
                    loadingSaved = false,
                    error = e.message ?: "Error al cargar conversación"
                )
            }
        }
    }

    fun deleteConversation(conv: AiChatStorageRepository.SavedConversationLite) {
        viewModelScope.launch {
            runCatching {
                storage.deleteConversation(conv.id)
            }.onSuccess {
                loadSavedConversations()
                _state.value = _state.value.copy(info = "Conversación eliminada")
            }.onFailure { e ->
                _state.value = _state.value.copy(
                    error = e.message ?: "Error al eliminar conversación"
                )
            }
        }
    }
}
