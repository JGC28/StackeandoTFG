package com.example.stackeandotfg.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// DataStore asociado al Context
val Context.dataStore by preferencesDataStore(name = "user_prefs")

// 🎨 Modos de tema disponibles
enum class ThemeMode {
    LIGHT,   // Siempre claro
    DARK,    // Siempre oscuro
    SYSTEM   // Automático según sistema
}

object ThemePreferences {

    private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")

    // Clave antigua (solo oscuro / claro) para migrar si existe
    private val DARK_THEME_KEY = booleanPreferencesKey("dark_theme")

    // Leer el modo de tema actual
    fun themeMode(context: Context): Flow<ThemeMode> =
        context.dataStore.data.map { prefs ->
            val stored = prefs[THEME_MODE_KEY]
            if (stored != null) {
                runCatching { ThemeMode.valueOf(stored) }.getOrElse { ThemeMode.SYSTEM }
            } else {
                // Migración suave desde el booleano antiguo
                when (prefs[DARK_THEME_KEY]) {
                    true -> ThemeMode.DARK
                    false -> ThemeMode.LIGHT
                    null -> ThemeMode.SYSTEM
                }
            }
        }

    // Guardar el modo de tema
    suspend fun setThemeMode(context: Context, mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = mode.name
            // Limpieza de la preferencia antigua
            prefs.remove(DARK_THEME_KEY)
        }
    }

    // 🔁 Métodos antiguos, por si algo los sigue usando (opcionales)
    @Deprecated("Usa themeMode() en su lugar")
    fun isDarkTheme(context: Context): Flow<Boolean> =
        themeMode(context).map { it == ThemeMode.DARK }

    @Deprecated("Usa setThemeMode() en su lugar")
    suspend fun setDarkTheme(context: Context, dark: Boolean) {
        setThemeMode(context, if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
    }
}