package com.example.stackeandotfg.ui.recipes

import com.example.stackeandotfg.data.model.RecipeDetail
import com.example.stackeandotfg.data.model.RecipeIngredient
import java.net.URLEncoder

internal fun MealDetail.toRecipeDetail(): RecipeDetail {
    return RecipeDetail(
        id = idMeal,
        title = name,
        imageUrl = thumb,
        instructions = instructions,
        ingredients = ingredients.map { it.toRecipeIngredient() }
    )
}

private fun IngredientLine.toRecipeIngredient(): RecipeIngredient {
    val parsed = parseMeasure(measure)

    val img = ingredientImageUrl(ingredient)

    return RecipeIngredient(
        name = ingredient,
        quantity = parsed.first,
        unit = parsed.second,
        imageUrl = img
    )
}

/**
 * Parseo simple de medidas tipo:
 * "1 tsp", "2 cups", "1/2 kg", "to taste"
 */
private fun parseMeasure(raw: String?): Pair<Double, String> {
    val text = raw?.trim().orEmpty()
    if (text.isBlank()) return 1.0 to "uds"

    val tokens = text.split(" ")
    val first = tokens.firstOrNull().orEmpty()

    val qty = when {
        first.contains("/") -> {
            val parts = first.split("/")
            val n = parts.getOrNull(0)?.toDoubleOrNull()
            val d = parts.getOrNull(1)?.toDoubleOrNull()
            if (n != null && d != null && d != 0.0) n / d else null
        }
        else -> first.replace(",", ".").toDoubleOrNull()
    }

    return if (qty != null) {
        val unit = tokens.drop(1).joinToString(" ").ifBlank { "uds" }
        qty to unit
    } else {
        1.0 to text
    }
}

/**
 * TheMealDB sirve imágenes de ingredientes con esta ruta.
 * Usamos la versión Small para miniaturas.
 */
private fun ingredientImageUrl(name: String): String {
    val clean = name.trim()
    if (clean.isBlank()) return ""

    val encoded = URLEncoder.encode(clean, "UTF-8")
    return "https://www.themealdb.com/images/ingredients/$encoded-Small.png"
}
