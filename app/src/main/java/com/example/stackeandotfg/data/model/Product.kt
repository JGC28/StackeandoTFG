package com.example.stackeandotfg.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val quantity: Double = 0.0,
    val unit: String = "uds",
    val category: String? = null,
    val barcode: String? = null,
    val isPinned: Boolean = false,
    val nextSuggested: Timestamp? = null,
    val timesBought: Int = 0,
    val price: Double? = null,
    val purchaseDate: Timestamp? = null,
    val expiryDate: Timestamp? = null,
    val photoUrl: String? = null
)
