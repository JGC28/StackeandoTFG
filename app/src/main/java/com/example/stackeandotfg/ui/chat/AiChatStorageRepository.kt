package com.example.stackeandotfg.ui.chat

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Repositorio de conversaciones guardadas del chat IA.
 *
 * Compatible con tus reglas:
 * /users/{uid}/aiConversations/{conversationId}/messages/{messageId}
 */
class AiChatStorageRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    companion object {
        private const val COL_USERS = "users"
        private const val COL_AI_CONVERSATIONS = "aiConversations"
        private const val SUB_MESSAGES = "messages"
    }

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Usuario no autenticado")

    private fun userDoc(uid: String) =
        db.collection(COL_USERS).document(uid)

    private fun conversationsCol(uid: String) =
        userDoc(uid).collection(COL_AI_CONVERSATIONS)

    private fun messagesCol(uid: String, conversationId: String) =
        conversationsCol(uid).document(conversationId).collection(SUB_MESSAGES)

    data class SavedConversationLite(
        val id: String,
        val title: String,
        val createdAt: Timestamp,
        val updatedAt: Timestamp,
        val messageCount: Int
    )

    suspend fun listConversations(): List<SavedConversationLite> {
        val uid = requireUid()

        val snap = conversationsCol(uid)
            .orderBy("updatedAt")
            .get()
            .await()

        return snap.documents.map { d ->
            SavedConversationLite(
                id = d.id,
                title = d.getString("title") ?: "Conversación",
                createdAt = d.getTimestamp("createdAt") ?: Timestamp.now(),
                updatedAt = d.getTimestamp("updatedAt") ?: Timestamp.now(),
                messageCount = (d.getLong("messageCount") ?: 0L).toInt()
            )
        }.sortedByDescending { it.updatedAt.seconds }
    }

    suspend fun loadConversationMessages(conversationId: String): List<ChatMessage> {
        val uid = requireUid()

        val snap = messagesCol(uid, conversationId)
            .orderBy("timestamp")
            .get()
            .await()

        return snap.documents.map { d ->
            val roleStr = d.getString("role") ?: "USER"
            val role = runCatching { ChatRole.valueOf(roleStr) }.getOrDefault(ChatRole.USER)

            ChatMessage(
                id = d.id,
                role = role,
                text = d.getString("text") ?: "",
                timestamp = d.getLong("timestamp") ?: System.currentTimeMillis()
            )
        }
    }

    suspend fun saveConversation(messages: List<ChatMessage>, title: String? = null): String {
        val uid = requireUid()
        if (messages.isEmpty()) throw IllegalStateException("No hay mensajes para guardar")

        val now = Timestamp.now()

        val safeTitle = title?.takeIf { it.isNotBlank() }
            ?: autoTitle(messages)

        val convRef = conversationsCol(uid).document()

        val convData = hashMapOf(
            "title" to safeTitle,
            "createdAt" to now,
            "updatedAt" to now,
            "messageCount" to messages.size
        )

        convRef.set(convData).await()

        // Guardar mensajes en subcolección
        for (msg in messages) {
            val msgData = hashMapOf(
                "role" to msg.role.name,
                "text" to msg.text,
                "timestamp" to msg.timestamp
            )
            convRef.collection(SUB_MESSAGES).add(msgData).await()
        }

        return convRef.id
    }

    suspend fun deleteConversation(conversationId: String) {
        val uid = requireUid()

        val msgs = messagesCol(uid, conversationId).get().await()
        for (d in msgs.documents) {
            d.reference.delete().await()
        }

        conversationsCol(uid).document(conversationId).delete().await()
    }

    private fun autoTitle(messages: List<ChatMessage>): String {
        val firstUser = messages.firstOrNull { it.role == ChatRole.USER }?.text.orEmpty()
        return when {
            firstUser.isBlank() -> "Conversación ${System.currentTimeMillis()}"
            firstUser.length <= 45 -> firstUser
            else -> firstUser.take(45) + "…"
        }
    }
}

