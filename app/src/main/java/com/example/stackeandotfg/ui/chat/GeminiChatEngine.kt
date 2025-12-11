package com.example.stackeandotfg.ui.chat

import com.example.stackeandotfg.BuildConfig
import com.google.ai.client.generativeai.GenerativeModel

/**
 * Motor basado en Gemini.
 *
 * - Especialista en cocina, lista de la compra y despensa.
 * - Pero permite responder cualquier tema general si el usuario lo pide.
 * - Prueba varios modelos en orden por si alguno no está disponible en tu proyecto.
 */
class GeminiChatEngine {

    private val apiKey: String = BuildConfig.GEMINI_API_KEY

    /**
     * Candidatos en orden de preferencia.
     *
     * Consejo práctico:
     * - Si te da errores de "model not found", elimina o reordena los que no tengas habilitados.
     */
    private val modelCandidates = listOf(
        // Muy compatibles con el SDK Android actual
        "gemini-1.5-flash-001",
        "gemini-1.5-flash",
        "gemini-1.5-pro-001",
        "gemini-1.5-pro",

        // Si tu proyecto tiene acceso a modelos nuevos:
        "gemini-2.0-flash-001",
        "gemini-2.0-flash-lite-001",

        // Nombres más recientes que podrían estar disponibles según tu cuenta/proyecto:
        "gemini-2.5-flash",
        "gemini-2.5-flash-lite"
    )

    private fun buildModel(name: String) = GenerativeModel(
        modelName = name,
        apiKey = apiKey
    )

    private fun buildPrompt(userMessage: String): String {
        return """
            Eres "Chef IA", el asistente de esta aplicación.

            Especialidad principal:
            - Cocina doméstica
            - Conservación de alimentos
            - Planificación de compras
            - Organización de despensa
            - Ahorro y aprovechamiento de ingredientes

            Importante:
            - El usuario puede preguntarte de cualquier tema general.
            - Si la pregunta NO es de cocina/lista/despensa, responde con normalidad
              sin forzar el tema de comida.

            Estilo:
            - Responde en español.
            - Sé claro, amable y conciso.
            - Da pasos concretos para recetas o planes de compra.
            - Si hay dudas de seguridad alimentaria, sé prudente.
            - Si no tienes certeza, dilo.

            Usuario: $userMessage
        """.trimIndent()
    }

    suspend fun reply(userMessage: String): String {
        if (apiKey.isBlank()) {
            return "Falta la API Key de Gemini. Revisa local.properties y el build.gradle."
        }

        val prompt = buildPrompt(userMessage)
        var lastError: Exception? = null

        for (modelName in modelCandidates) {
            try {
                val model = buildModel(modelName)
                val response = model.generateContent(prompt)
                val text = response.text
                if (!text.isNullOrBlank()) return text
            } catch (e: Exception) {
                lastError = e
            }
        }

        val raw = lastError?.localizedMessage ?: ""

        return when {
            raw.contains("not found", ignoreCase = true) ||
                    raw.contains("NOT_FOUND", ignoreCase = true) ||
                    raw.contains("Model", ignoreCase = true) -> {
                "Modelo no disponible para esta API/proyecto. Prueba con gemini-1.5-flash-001."
            }

            raw.contains("quota", ignoreCase = true) ||
                    raw.contains("RESOURCE_EXHAUSTED", ignoreCase = true) -> {
                "Has alcanzado el límite temporal de uso de la API. Prueba más tarde."
            }

            raw.isNotBlank() -> raw
            else -> "Ahora mismo no puedo responder. Inténtalo de nuevo."
        }
    }
}
