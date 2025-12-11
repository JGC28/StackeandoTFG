package com.example.stackeandotfg.ui.scanner

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.random.Random

/**
 * Cliente mínimo de Open Food Facts sin Retrofit.
 * Usa API v2.
 */
internal object OpenFoodApi {

    private const val PRODUCT_BASE = "https://world.openfoodfacts.org/api/v2/product/"
    private const val SEARCH_BASE = "https://world.openfoodfacts.org/api/v2/search"

    private suspend fun getJson(url: String): JSONObject = withContext(Dispatchers.IO) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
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

    suspend fun fetchProduct(barcode: String): OpenFoodProductInfo {
        val code = barcode.trim()
        if (code.isBlank()) return OpenFoodProductInfo(found = false)

        val json = getJson("$PRODUCT_BASE$code.json")

        val status = json.optInt("status", 0)
        if (status != 1) {
            return OpenFoodProductInfo(found = false, barcode = code)
        }

        val product = json.optJSONObject("product")
            ?: return OpenFoodProductInfo(found = false, barcode = code)

        val name =
            product.optString("product_name").takeIf { it.isNotBlank() }
                ?: product.optString("generic_name").takeIf { it.isNotBlank() }
                ?: "Producto sin nombre"

        val brand = product.optString("brands").takeIf { it.isNotBlank() }
        val quantity = product.optString("quantity").takeIf { it.isNotBlank() }

        val image =
            product.optString("image_url").takeIf { it.isNotBlank() }
                ?: product.optString("image_front_url").takeIf { it.isNotBlank() }

        return OpenFoodProductInfo(
            found = true,
            name = name,
            brand = brand,
            quantity = quantity,
            imageUrl = image,
            barcode = code
        )
    }

    /**
     * ✅ MEJORA REAL:
     * Sugerencias por texto con FILTRO de relevancia.
     *
     * - Pedimos más resultados.
     * - Calculamos un score según coincidencia de palabras del query
     *   con product_name / generic_name / brands.
     * - Solo devolvemos imágenes de productos relevantes.
     * - "shuffle=true" mezcla SOLO los más relevantes.
     */
    suspend fun searchProductImages(
        query: String,
        limit: Int = 3,
        shuffle: Boolean = false
    ): List<String> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()

        val tokens = q
            .lowercase()
            .split(" ")
            .map { it.trim() }
            .filter { it.length >= 3 }

        if (tokens.isEmpty()) return emptyList()

        val encoded = URLEncoder.encode(q, "UTF-8")

        val url =
            "$SEARCH_BASE?search_terms=$encoded" +
                    "&page_size=50" +
                    "&fields=image_url,image_front_url,image_small_url,product_name,generic_name,brands"

        val json = getJson(url)
        val arr = json.optJSONArray("products") ?: return emptyList()

        data class Candidate(val url: String, val score: Int)

        val candidates = ArrayList<Candidate>()

        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue

            val name =
                p.optString("product_name").orEmpty() + " " +
                        p.optString("generic_name").orEmpty() + " " +
                        p.optString("brands").orEmpty()

            val haystack = name.lowercase()

            // Score básico por coincidencia de tokens
            var score = 0
            for (t in tokens) {
                if (haystack.contains(t)) score += 1
            }

            // Bonus si el nombre empieza parecido
            if (haystack.startsWith(tokens.first())) score += 1

            if (score <= 0) continue

            val img =
                p.optString("image_url").takeIf { it.isNotBlank() }
                    ?: p.optString("image_front_url").takeIf { it.isNotBlank() }
                    ?: p.optString("image_small_url").takeIf { it.isNotBlank() }

            if (!img.isNullOrBlank()) {
                candidates += Candidate(img, score)
            }
        }

        if (candidates.isEmpty()) return emptyList()

        // Deduplicar por URL quedándonos con el mejor score
        val bestByUrl = LinkedHashMap<String, Int>()
        for (c in candidates) {
            val prev = bestByUrl[c.url]
            if (prev == null || c.score > prev) {
                bestByUrl[c.url] = c.score
            }
        }

        val ranked = bestByUrl
            .map { Candidate(it.key, it.value) }
            .sortedByDescending { it.score }

        // Cogemos un pool de los más relevantes
        val pool = ranked.take(12).map { it.url }

        val finalPool = if (shuffle) {
            pool.shuffled(Random(System.currentTimeMillis()))
        } else {
            pool
        }

        return finalPool.take(limit)
    }
}
