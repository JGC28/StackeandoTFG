package com.example.stackeandotfg

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.stackeandotfg.data.ThemeMode
import com.example.stackeandotfg.data.ThemePreferences
import com.example.stackeandotfg.ui.auth.LoginScreen
import com.example.stackeandotfg.ui.auth.RegisterScreen
import com.example.stackeandotfg.ui.main.MainScreenWithBottomBar
import com.example.stackeandotfg.ui.theme.StackeandoTheme
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val auth = FirebaseAuth.getInstance()

        setContent {
            val navController = rememberNavController()
            val startDestination = if (auth.currentUser != null) "main" else "login"

            val context = this
            val scope = rememberCoroutineScope()

            // 🔄 Leemos el modo de tema guardado
            val themeModeFlow = remember { ThemePreferences.themeMode(context) }
            val themeMode by themeModeFlow.collectAsState(initial = ThemeMode.SYSTEM)

            // 🌙 Modo del sistema (oscuro / claro)
            val systemDark = isSystemInDarkTheme()

            // 🎯 Modo efectivo que se aplicará al theme
            val isDarkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }

            StackeandoTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination
                    ) {
                        composable("login") {
                            LoginScreen(
                                onGoToRegister = {
                                    navController.navigate("register")
                                },
                                onLogged = {
                                    navController.navigate("main") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                },
                                onForgotPassword = { email ->
                                    auth.sendPasswordResetEmail(email)
                                        .addOnCompleteListener { task ->
                                            Toast.makeText(
                                                this@MainActivity,
                                                if (task.isSuccessful)
                                                    "Email de recuperación enviado"
                                                else
                                                    "No se pudo enviar el email",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                }
                            )
                        }

                        composable("register") {
                            RegisterScreen(
                                onGoToLogin = {
                                    navController.popBackStack()
                                },
                                onRegistered = {
                                    navController.navigate("main") {
                                        popUpTo("register") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("main") {
                            MainScreenWithBottomBar(
                                auth = auth,
                                onLoggedOut = {
                                    navController.navigate("login") {
                                        popUpTo("main") { inclusive = true }
                                    }
                                },
                                themeMode = themeMode,
                                isDarkTheme = isDarkTheme,
                                onChangeThemeMode = { newMode ->
                                    scope.launch {
                                        ThemePreferences.setThemeMode(
                                            context,
                                            newMode
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}