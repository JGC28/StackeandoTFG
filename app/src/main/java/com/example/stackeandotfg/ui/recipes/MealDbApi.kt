package com.example.stackeandotfg.ui.recipes

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * TheMealDB API simple sin Retrofit para evitar dependencias extra.
 * Usa la API key de test "1" para desarrollo.
 */
internal object MealDbApi {

    private const val API_KEY = "1"
    private const val BASE = "https://www.themealdb.com/api/json/v1/$API_KEY/"

    private suspend fun get(path: String): JSONObject = withContext(Dispatchers.IO) {
        val url = URL(BASE + path)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
        }

        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchCategories(): List<MealCategory> {
        val json = get("categories.php")
        val arr = json.optJSONArray("categories") ?: return emptyList()

        val out = ArrayList<MealCategory>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += MealCategory(
                idCategory = o.optString("idCategory"),
                name = o.optString("strCategory"),
                thumb = o.optString("strCategoryThumb").takeIf { it.isNotBlank() },
                description = o.optString("strCategoryDescription").takeIf { it.isNotBlank() }
            )
        }
        return out
    }

    /**
     * Lista de áreas (país/región)
     */
    suspend fun fetchAreas(): List<MealArea> {
        val json = get("list.php?a=list")
        val arr = json.optJSONArray("meals") ?: return emptyList()

        val out = ArrayList<MealArea>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val name = o.optString("strArea").trim()
            if (name.isNotBlank()) out += MealArea(name = name)
        }
        return out
    }

    suspend fun filterByCategory(category: String): List<MealShort> {
        val c = URLEncoder.encode(category, "UTF-8")
        val json = get("filter.php?c=$c")
        val arr = json.optJSONArray("meals") ?: return emptyList()

        val out = ArrayList<MealShort>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += MealShort(
                idMeal = o.optString("idMeal"),
                name = o.optString("strMeal"),
                thumb = o.optString("strMealThumb").takeIf { it.isNotBlank() },
                nameEs = null
            )
        }
        return out
    }

    suspend fun filterByArea(area: String): List<MealShort> {
        val a = URLEncoder.encode(area, "UTF-8")
        val json = get("filter.php?a=$a")
        val arr = json.optJSONArray("meals") ?: return emptyList()

        val out = ArrayList<MealShort>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += MealShort(
                idMeal = o.optString("idMeal"),
                name = o.optString("strMeal"),
                thumb = o.optString("strMealThumb").takeIf { it.isNotBlank() },
                nameEs = null
            )
        }
        return out
    }

    suspend fun searchByName(query: String): List<MealShort> {
        val q = URLEncoder.encode(query, "UTF-8")
        val json = get("search.php?s=$q")
        val arr = json.optJSONArray("meals") ?: return emptyList()

        val out = ArrayList<MealShort>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += MealShort(
                idMeal = o.optString("idMeal"),
                name = o.optString("strMeal"),
                thumb = o.optString("strMealThumb").takeIf { it.isNotBlank() },
                nameEs = null
            )
        }
        return out
    }

    suspend fun lookupMeal(id: String): MealDetail? {
        val i = URLEncoder.encode(id, "UTF-8")
        val json = get("lookup.php?i=$i")
        val arr = json.optJSONArray("meals") ?: return null
        if (arr.length() == 0) return null
        return parseMealDetail(arr.getJSONObject(0))
    }

    suspend fun randomMeal(): MealDetail? {
        val json = get("random.php")
        val arr = json.optJSONArray("meals") ?: return null
        if (arr.length() == 0) return null
        return parseMealDetail(arr.getJSONObject(0))
    }

    /**
     * ✅ NUEVO:
     * Helper ligero para sacar thumbs como fallback de sugerencias.
     * Se usa desde InventoryViewModel cuando OpenFoodFacts no devuelve imágenes.
     */
    suspend fun searchMealThumbs(query: String, limit: Int = 3): List<String> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()

        return searchByName(q)
            .mapNotNull { it.thumb }
            .distinct()
            .take(limit)
    }

    private fun parseMealDetail(o: JSONObject): MealDetail {
        val ingredients = mutableListOf<IngredientLine>()
        for (idx in 1..20) {
            val ing = o.optString("strIngredient$idx").trim()
            val meas = o.optString("strMeasure$idx").trim()
            if (ing.isNotBlank()) {
                ingredients += IngredientLine(
                    ingredient = ing,
                    measure = meas.takeIf { it.isNotBlank() }
                )
            }
        }

        return MealDetail(
            idMeal = o.optString("idMeal"),
            name = o.optString("strMeal"),
            category = o.optString("strCategory").takeIf { it.isNotBlank() },
            area = o.optString("strArea").takeIf { it.isNotBlank() },
            instructions = o.optString("strInstructions").takeIf { it.isNotBlank() },
            thumb = o.optString("strMealThumb").takeIf { it.isNotBlank() },
            youtube = o.optString("strYoutube").takeIf { it.isNotBlank() },
            ingredients = ingredients,
            nameEs = null
        )
    }
}
