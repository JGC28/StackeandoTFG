package com.example.stackeandotfg.data.model

/**
 * Modelo simple para ingredientes de receta
 * pensado para integrarse con ShoppingListItem.
 */
data class RecipeIngredient(
    val name: String,
    val quantity: Double = 1.0,
    val unit: String = "uds",
    val imageUrl: String? = null,
    val barcode: String? = null
)

/**
 * Modelo simple de receta para pantalla de detalle.
 */
data class RecipeDetail(
    val id: String,
    val title: String,
    val imageUrl: String? = null,
    val ingredients: List<RecipeIngredient> = emptyList(),
    val instructions: String? = null
)
