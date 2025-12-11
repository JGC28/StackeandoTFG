package com.example.stackeandotfg.ui.recipes

data class MealCategory(
    val idCategory: String,
    val name: String, // nombre ORIGINAL API
    val thumb: String?,
    val description: String?
)

data class MealArea(
    val name: String // nombre ORIGINAL API
)

data class MealShort(
    val idMeal: String,
    val name: String,
    val thumb: String?,
    // ✅ nombre traducido solo para UI
    val nameEs: String? = null
)

data class MealDetail(
    val idMeal: String,
    val name: String,
    val category: String?,
    val area: String?,
    val instructions: String?,
    val thumb: String?,
    val youtube: String?,
    val ingredients: List<IngredientLine>,
    // ✅ nombre traducido solo para UI
    val nameEs: String? = null
)

data class IngredientLine(
    val ingredient: String,
    val measure: String?
)
