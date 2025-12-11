package com.example.stackeandotfg.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

data class ShoppingList(
    @DocumentId val id: String = "",
    val name: String = "",
    val createdAt: Timestamp = Timestamp.now(),
    val isFavorite: Boolean = false,

    val isClosed: Boolean = false,
    val totalPrice: Double? = null,

    // ✅ Foto de perfil de la lista
    val photoUrl: String? = null
)
