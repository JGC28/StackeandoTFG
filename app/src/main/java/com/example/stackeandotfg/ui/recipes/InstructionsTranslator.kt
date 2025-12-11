package com.example.stackeandotfg.ui.recipes

import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.tasks.await

/**
 * Traduce EN -> ES usando ML Kit en el dispositivo.
 * Gratis y offline una vez descargado el modelo.
 *
 * Aunque el nombre diga "Instructions", es un traductor general EN->ES.
 */
class InstructionsTranslator {

    private val options = TranslatorOptions.Builder()
        .setSourceLanguage(TranslateLanguage.ENGLISH)
        .setTargetLanguage(TranslateLanguage.SPANISH)
        .build()

    private val translator: Translator = Translation.getClient(options)

    suspend fun translateEnToEs(text: String): String {
        if (text.isBlank()) return text
        return try {
            translator.downloadModelIfNeeded().await()
            translator.translate(text).await()
        } catch (_: Exception) {
            text
        }
    }

    fun close() {
        translator.close()
    }
}
