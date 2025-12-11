@file:Suppress("DEPRECATION")

package com.example.stackeandotfg.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.stackeandotfg.data.ThemeMode
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    auth: FirebaseAuth,
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onLoggedOut: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val handleBack: () -> Unit = onBack ?: { backDispatcher?.onBackPressed() }

    val context = LocalContext.current
    val user = auth.currentUser
    val storage = FirebaseStorage.getInstance()
    val scope = rememberCoroutineScope()

    var showLogoutDialog by remember { mutableStateOf(false) }

    // -------- EMAIL --------
    var oldEmail by remember { mutableStateOf("") }
    var passwordForEmail by remember { mutableStateOf("") }
    var newEmail by remember { mutableStateOf("") }
    var showPasswordForEmail by remember { mutableStateOf(false) }

    // -------- CAMBIO NOMBRE --------
    var newDisplayName by remember { mutableStateOf("") }
    var passwordName1 by remember { mutableStateOf("") }
    var passwordName2 by remember { mutableStateOf("") }
    var showPasswordName1 by remember { mutableStateOf(false) }
    var showPasswordName2 by remember { mutableStateOf(false) }

    // -------- PASSWORD --------
    var oldPassword by remember { mutableStateOf("") }
    var newPassword1 by remember { mutableStateOf("") }
    var newPassword2 by remember { mutableStateOf("") }
    var showOldPassword by remember { mutableStateOf(false) }
    var showNewPassword1 by remember { mutableStateOf(false) }
    var showNewPassword2 by remember { mutableStateOf(false) }

    // Foto de perfil
    var profilePhotoUrl by remember { mutableStateOf(user?.photoUrl?.toString()) }
    var uploadingPhoto by remember { mutableStateOf(false) }

    // Mensajes visuales locales
    var localInfo by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    // Selector de imagen de galería
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            if (user == null) return@rememberLauncherForActivityResult

            scope.launch {
                uploadingPhoto = true
                localError = null
                localInfo = null

                val ref = storage.reference.child("profile/${user.uid}/profile.jpg")

                try {
                    ref.putFile(uri).await()
                    val url = ref.downloadUrl.await().toString()
                    user.updateProfile(
                        com.google.firebase.auth.UserProfileChangeRequest.Builder()
                            .setPhotoUri(Uri.parse(url))
                            .build()
                    )
                    profilePhotoUrl = url
                    localInfo = "Foto actualizada correctamente"
                } catch (_: Exception) {
                    localError = "Error subiendo foto"
                } finally {
                    uploadingPhoto = false
                }
            }
        }
    }

    // Permiso cámara
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestCameraPermission() {
        val permission = Manifest.permission.CAMERA
        if (ContextCompat.checkSelfPermission(context, permission)
            != PackageManager.PERMISSION_GRANTED
        ) {
            cameraPermissionLauncher.launch(permission)
        }
    }

    val gradient = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
            MaterialTheme.colorScheme.background
        )
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Settings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Ajustes", fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
    ) { padding ->

        val scroll = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scroll)
                .background(gradient)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // -------- BANNERS --------
            AnimatedVisibility(visible = localError != null) {
                localError?.let {
                    SettingsBanner(
                        text = it,
                        isError = true,
                        onDismiss = { localError = null }
                    )
                }
            }
            AnimatedVisibility(visible = localInfo != null) {
                localInfo?.let {
                    SettingsBanner(
                        text = it,
                        isError = false,
                        onDismiss = { localInfo = null }
                    )
                }
            }

            // -------- PROFILE HEADER --------
            ProfileHeaderCard(
                profilePhotoUrl = profilePhotoUrl,
                displayName = user?.displayName,
                email = user?.email,
                uploading = uploadingPhoto,
                onPickGallery = { galleryLauncher.launch("image/*") },
                onCameraClick = {
                    requestCameraPermission()
                    Toast.makeText(context, "Función de cámara próximamente", Toast.LENGTH_SHORT).show()
                }
            )

            // -------- CAMBIAR NOMBRE --------
            SectionCard(
                title = "Nombre de la cuenta",
                subtitle = "Cambia cómo se muestra tu nombre en la app",
                icon = Icons.Filled.Person
            ) {
                OutlinedTextField(
                    value = newDisplayName,
                    onValueChange = { newDisplayName = it },
                    label = { Text("Nuevo nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = passwordName1,
                    onValueChange = { passwordName1 = it },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    visualTransformation = if (showPasswordName1)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPasswordName1 = !showPasswordName1 }) {
                            Icon(
                                imageVector = if (showPasswordName1) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPasswordName1) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = passwordName2,
                    onValueChange = { passwordName2 = it },
                    label = { Text("Repite la contraseña") },
                    singleLine = true,
                    visualTransformation = if (showPasswordName2)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPasswordName2 = !showPasswordName2 }) {
                            Icon(
                                imageVector = if (showPasswordName2) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPasswordName2) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        localError = null
                        localInfo = null

                        if (newDisplayName.isBlank()) {
                            localError = "Introduce un nombre válido"
                            return@Button
                        }

                        if (passwordName1 != passwordName2) {
                            localError = "Las contraseñas no coinciden"
                            return@Button
                        }

                        val currentUser = user
                        val emailUser = currentUser?.email

                        if (currentUser != null && !emailUser.isNullOrBlank()) {
                            val cred = EmailAuthProvider.getCredential(emailUser, passwordName1)
                            currentUser.reauthenticate(cred)
                                .addOnSuccessListener {
                                    currentUser.updateProfile(
                                        com.google.firebase.auth.UserProfileChangeRequest.Builder()
                                            .setDisplayName(newDisplayName)
                                            .build()
                                    ).addOnSuccessListener {
                                        localInfo = "Nombre actualizado"
                                        newDisplayName = ""
                                        passwordName1 = ""
                                        passwordName2 = ""
                                        showPasswordName1 = false
                                        showPasswordName2 = false
                                    }.addOnFailureListener {
                                        localError = "Error actualizando nombre"
                                    }
                                }
                                .addOnFailureListener {
                                    localError = "Contraseña incorrecta"
                                }
                        } else {
                            localError = "Usuario no válido"
                        }
                    },
                    enabled = newDisplayName.isNotBlank() &&
                            passwordName1.isNotBlank() &&
                            passwordName2.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Actualizar nombre")
                }
            }

            // -------- CUENTA: EMAIL --------
            SectionCard(
                title = "Cuenta",
                subtitle = "Actualiza tu correo de acceso",
                icon = Icons.Filled.Email
            ) {
                OutlinedTextField(
                    value = oldEmail,
                    onValueChange = { oldEmail = it },
                    label = { Text("Correo actual") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = passwordForEmail,
                    onValueChange = { passwordForEmail = it },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    visualTransformation = if (showPasswordForEmail)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPasswordForEmail = !showPasswordForEmail }) {
                            Icon(
                                imageVector = if (showPasswordForEmail) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPasswordForEmail) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newEmail,
                    onValueChange = { newEmail = it },
                    label = { Text("Nuevo correo") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (user != null) {
                            localError = null
                            localInfo = null

                            val cred = EmailAuthProvider.getCredential(oldEmail, passwordForEmail)
                            user.reauthenticate(cred)
                                .addOnSuccessListener {
                                    user.updateEmail(newEmail)
                                        .addOnSuccessListener {
                                            localInfo = "Correo actualizado"
                                            oldEmail = ""
                                            passwordForEmail = ""
                                            newEmail = ""
                                            showPasswordForEmail = false
                                        }
                                        .addOnFailureListener {
                                            localError = "Error actualizando email"
                                        }
                                }
                                .addOnFailureListener {
                                    localError = "Datos incorrectos"
                                }
                        }
                    },
                    enabled = oldEmail.isNotBlank() &&
                            passwordForEmail.isNotBlank() &&
                            newEmail.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Actualizar correo")
                }
            }

            // -------- SEGURIDAD: CONTRASEÑA --------
            SectionCard(
                title = "Seguridad",
                subtitle = "Cambia tu contraseña",
                icon = Icons.Filled.Lock
            ) {
                OutlinedTextField(
                    value = oldPassword,
                    onValueChange = { oldPassword = it },
                    label = { Text("Contraseña actual") },
                    singleLine = true,
                    visualTransformation = if (showOldPassword)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showOldPassword = !showOldPassword }) {
                            Icon(
                                imageVector = if (showOldPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showOldPassword) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newPassword1,
                    onValueChange = { newPassword1 = it },
                    label = { Text("Nueva contraseña") },
                    singleLine = true,
                    visualTransformation = if (showNewPassword1)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showNewPassword1 = !showNewPassword1 }) {
                            Icon(
                                imageVector = if (showNewPassword1) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showNewPassword1) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = newPassword2,
                    onValueChange = { newPassword2 = it },
                    label = { Text("Repetir nueva contraseña") },
                    singleLine = true,
                    visualTransformation = if (showNewPassword2)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showNewPassword2 = !showNewPassword2 }) {
                            Icon(
                                imageVector = if (showNewPassword2) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showNewPassword2) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        localError = null
                        localInfo = null

                        if (newPassword1 != newPassword2) {
                            localError = "Las contraseñas no coinciden"
                            return@Button
                        }

                        if (user != null) {
                            val cred = EmailAuthProvider.getCredential(user.email!!, oldPassword)
                            user.reauthenticate(cred)
                                .addOnSuccessListener {
                                    user.updatePassword(newPassword1)
                                        .addOnSuccessListener {
                                            localInfo = "Contraseña actualizada"
                                            oldPassword = ""
                                            newPassword1 = ""
                                            newPassword2 = ""
                                            showOldPassword = false
                                            showNewPassword1 = false
                                            showNewPassword2 = false
                                        }
                                        .addOnFailureListener {
                                            localError = "Error al actualizar contraseña"
                                        }
                                }
                                .addOnFailureListener {
                                    localError = "Contraseña incorrecta"
                                }
                        }
                    },
                    enabled = oldPassword.isNotBlank() &&
                            newPassword1.isNotBlank() &&
                            newPassword2.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Cambiar contraseña")
                }
            }

            // -------- AYUDA --------
            SectionCard(
                title = "Ayuda",
                subtitle = "Soporte rápido con el desarrollador",
                icon = Icons.Filled.Help
            ) {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:jorge.gonzalvez@live.u-tad.com")
                            putExtra(Intent.EXTRA_SUBJECT, "Ayuda Stackeando")
                            putExtra(Intent.EXTRA_TEXT, "Escribe aquí tu duda:")
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Email, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Contactar al desarrollador")
                }
            }

            // -------- APARIENCIA --------
            SectionCard(
                title = "Apariencia",
                subtitle = "Personaliza cómo se ve la app",
                icon = if (isDarkTheme) Icons.Filled.DarkMode else Icons.Filled.WbSunny
            ) {
                val systemHint = if (isDarkTheme) " (ahora oscuro)" else " (ahora claro)"

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Modo de tema",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Elige si prefieres modo claro, oscuro o automático según tu móvil.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(6.dp))

                    ThemeModeOptionRow(
                        label = "Claro",
                        description = "La app siempre se verá en modo claro.",
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = { onChangeThemeMode(ThemeMode.LIGHT) }
                    )

                    ThemeModeOptionRow(
                        label = "Oscuro",
                        description = "La app siempre se verá en modo oscuro.",
                        selected = themeMode == ThemeMode.DARK,
                        onClick = { onChangeThemeMode(ThemeMode.DARK) }
                    )

                    ThemeModeOptionRow(
                        label = "Automático",
                        description = "Se adapta al tema del sistema$systemHint.",
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = { onChangeThemeMode(ThemeMode.SYSTEM) }
                    )
                }
            }

            // -------- LOGOUT --------
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                ),
                elevation = CardDefaults.cardElevation(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Sesión",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        "Cerrar sesión en este dispositivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showLogoutDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Cerrar sesión")
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Confirmación") },
            text = { Text("¿Seguro que deseas cerrar sesión?") },
            confirmButton = {
                Button(
                    onClick = {
                        auth.signOut()
                        onLoggedOut()
                        showLogoutDialog = false
                    }
                ) {
                    Text("Sí, cerrar sesión")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

// ----------------------------------
// COMPONENTES UI LOCALES
// ----------------------------------

@Composable
private fun ThemeModeOptionRow(
    label: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected)
            MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
        else
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        tonalElevation = if (selected) 2.dp else 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ProfileHeaderCard(
    profilePhotoUrl: String?,
    displayName: String?,
    email: String?,
    uploading: Boolean,
    onPickGallery: () -> Unit,
    onCameraClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (profilePhotoUrl != null) {
                        AsyncImage(
                            model = profilePhotoUrl,
                            contentDescription = "Foto perfil",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Filled.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(34.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Column(Modifier.weight(1f)) {
                    Text(
                        text = displayName?.takeIf { it.isNotBlank() } ?: "Tu perfil",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = email ?: "Sin correo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = !uploading,
                            onClick = onPickGallery
                        ) {
                            Text(if (uploading) "Subiendo..." else "Galería")
                        }
                        OutlinedButton(
                            onClick = onCameraClick
                        ) {
                            Text("Cámara")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            content()
        }
    }
}

@Composable
private fun SettingsBanner(
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    Surface(
        color = if (isError)
            MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
        else
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = onDismiss) { Text("OK") }
        }
    }
}