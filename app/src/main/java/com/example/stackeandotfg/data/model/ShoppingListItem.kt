package com.example.stackeandotfg.data.model

import com.google.firebase.firestore.DocumentId

data class ShoppingListItem(
    @DocumentId val id: String = "",
    val listId: String = "",
    val name: String = "",
    val quantity: Double = 1.0,
    val unit: String = "uds",

    val notes: String? = null,
    val photoUrl: String? = null,
    val barcode: String? = null,

    val checked: Boolean = false
)
