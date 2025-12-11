package com.example.stackeandotfg.ui.recipes

/**
 * Capa de localización visual (ES) para valores de TheMealDB.
 * IMPORTANTE:
 * - Se muestran en español
 * - Pero para filtrar en API se usa el nombre original (name).
 */
internal object MealDbSpanish {

    private val categoryMap = mapOf(
        "Beef" to "Ternera",
        "Chicken" to "Pollo",
        "Dessert" to "Postres",
        "Lamb" to "Cordero",
        "Miscellaneous" to "Miscelánea",
        "Pasta" to "Pasta",
        "Pork" to "Cerdo",
        "Seafood" to "Marisco",
        "Side" to "Guarniciones",
        "Starter" to "Entrantes",
        "Vegan" to "Vegano",
        "Vegetarian" to "Vegetariano",
        "Breakfast" to "Desayuno",
        "Goat" to "Cabrito"
    )

    // TheMealDB usa "Area" como región/país culinario.
    private val areaMap = mapOf(
        "Algerian" to "Argelia",
        "American" to "Estados Unidos",
        "Argentinian" to "Argentina",
        "Australian" to "Australia",
        "Austrian" to "Austria",
        "Belgian" to "Bélgica",
        "Brazilian" to "Brasil",
        "British" to "Reino Unido",
        "Canadian" to "Canadá",
        "Chinese" to "China",
        "Croatian" to "Croacia",
        "Czech" to "Chequia",
        "Dutch" to "Países Bajos",
        "Egyptian" to "Egipto",
        "Filipino" to "Filipinas",
        "French" to "Francia",
        "German" to "Alemania",
        "Greek" to "Grecia",
        "Hungarian" to "Hungría",
        "Indian" to "India",
        "Irish" to "Irlanda",
        "Italian" to "Italia",
        "Jamaican" to "Jamaica",
        "Japanese" to "Japón",
        "Kenyan" to "Kenia",
        "Korean" to "Corea",
        "Malaysian" to "Malasia",
        "Mexican" to "México",
        "Moroccan" to "Marruecos",
        "Norwegian" to "Noruega",
        "Polish" to "Polonia",
        "Portuguese" to "Portugal",
        "Russian" to "Rusia",
        "Saudi Arabian" to "Arabia Saudí",
        "Spanish" to "España",
        "Swedish" to "Suecia",
        "Swiss" to "Suiza",
        "Thai" to "Tailandia",
        "Tunisian" to "Túnez",
        "Turkish" to "Turquía",
        "Ukrainian" to "Ucrania",
        "Uruguayan" to "Uruguay",
        "Venezuelan" to "Venezuela",
        "Vietnamese" to "Vietnam",
        "Syrian" to "Siria",
        "Unknown" to "Desconocido"
    )

    fun categoryEs(raw: String): String =
        categoryMap[raw] ?: raw

    fun areaEs(raw: String): String =
        areaMap[raw] ?: raw
}

// Helpers de UI
internal fun MealCategory.displayNameEs(): String =
    MealDbSpanish.categoryEs(name)

internal fun MealArea.displayNameEs(): String =
    MealDbSpanish.areaEs(name)

internal fun MealDetail.categoryEs(): String? =
    category?.let { MealDbSpanish.categoryEs(it) }

internal fun MealDetail.areaEs(): String? =
    area?.let { MealDbSpanish.areaEs(it) }

// ✅ Nombre mostrado siempre usando el traducido si existe
internal fun MealShort.displayNameEs(): String =
    nameEs ?: name

internal fun MealDetail.displayNameEs(): String =
    nameEs ?: name

