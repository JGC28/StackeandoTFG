package com.example.stackeandotfg.ui.scanner

/**
 * Modelo simple de producto obtenido de Open Food Facts
 * para el flujo de escáner.
 */
data class OpenFoodProductInfo(
    val found: Boolean,
    val name: String? = null,
    val brand: String? = null,
    val quantity: String? = null,   // texto tipo "125g"
    val imageUrl: String? = null,
    val barcode: String? = null
)

/**
 * Modelo ligero SOLO para mostrar selector de listas en escáner.
 */
data class ShoppingListLite(
    val id: String,
    val name: String
)
