package com.example.stackeandotfg.ui.chat

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(
    viewModel: AiChatViewModel = viewModel(),
    onBack: (() -> Unit)? = null
) {
    // Fallback elegante al back del sistema si no se proporciona onBack
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val handleBack: () -> Unit = onBack ?: { backDispatcher?.onBackPressed() }

    // Tu VM usa mutableStateOf, no Flow
    val state = viewModel.state

    // ✅ NUEVO: estado de scroll para auto-scroll
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // ✅ NUEVO: auto-scroll inteligente al último item visible
    // - Reacciona a nuevos mensajes
    // - Reacciona a aparición/desaparición del "Escribiendo..."
    // - También funcionará al cargar una conversación guardada
    LaunchedEffect(state.messages.size, state.isTyping) {
        val totalItems = state.messages.size + if (state.isTyping) 1 else 0
        val lastIndex = totalItems - 1
        if (lastIndex >= 0) {
            // usamos animate para mantener el feeling premium
            try {
                listState.animateScrollToItem(lastIndex)
            } catch (_: Exception) {
                // fallback silencioso
                listState.scrollToItem(lastIndex)
            }
        }
    }

    val mainGradient = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
            MaterialTheme.colorScheme.background
        )
    )

    val topGlow = Brush.radialGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.06f),
            MaterialTheme.colorScheme.background.copy(alpha = 0f)
        )
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver atrás"
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Restaurant,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Chef IA", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Ideas, recetas y organización",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    // Historial
                    IconButton(onClick = { viewModel.openSavedSheet() }) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = "Conversaciones guardadas"
                        )
                    }

                    // Guardar
                    IconButton(
                        onClick = { viewModel.saveCurrentConversation() },
                        enabled = state.messages.isNotEmpty() && !state.saving
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = "Guardar conversación"
                        )
                    }

                    // Limpiar
                    IconButton(onClick = { viewModel.clearChat() }) {
                        Icon(
                            imageVector = Icons.Filled.CleaningServices,
                            contentDescription = "Limpiar chat"
                        )
                    }
                }
            )
        }
    ) { padding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(mainGradient)
        ) {
            // Glow superior decorativo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(topGlow)
            )

            Column(
                modifier = Modifier.fillMaxSize()
            ) {

                // Error banner suave
                AnimatedVisibility(visible = state.error != null) {
                    state.error?.let { msg ->
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = msg,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { viewModel.clearError() }) {
                                    Text("Cerrar")
                                }
                            }
                        }
                    }
                }

                // Info banner
                AnimatedVisibility(visible = state.info != null) {
                    state.info?.let { msg ->
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = msg,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { viewModel.clearInfo() }) {
                                    Text("OK")
                                }
                            }
                        }
                    }
                }

                // Quick suggestions (ya estaban conectadas)
                QuickSuggestionsRow(
                    onSuggestion = { viewModel.sendMessage(it) }
                )

                // Tip pequeño
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TipsAndUpdates,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Puedes preguntarme de cualquier tema, no solo cocina 😉",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Mensajes / Empty
                if (state.messages.isEmpty() && !state.isTyping) {
                    ChatEmptyState(
                        onTopicClick = { viewModel.sendMessage(it) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    LazyColumn(
                        state = listState, // ✅ NUEVO: conecta listState
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        items(state.messages, key = { it.id }) { msg ->
                            ChatBubble(msg)
                        }

                        if (state.isTyping) {
                            item(key = "typing") {
                                TypingBubble()
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                )

                // Input
                ChatInputBar(
                    input = state.input,
                    onInputChange = viewModel::onInputChange,
                    onSend = {
                        // ✅ extra: aseguramos scroll inmediato también al enviar
                        viewModel.sendMessage(state.input)
                        scope.launch {
                            val totalItems = state.messages.size + 1 // optimista
                            val lastIndex = (totalItems - 1).coerceAtLeast(0)
                            try {
                                listState.animateScrollToItem(lastIndex)
                            } catch (_: Exception) { }
                        }
                    },
                    enabled = !state.isTyping
                )
            }
        }
    }

    // BottomSheet de conversaciones guardadas
    if (state.showSavedSheet) {
        SavedConversationsSheet(
            state = state,
            onClose = viewModel::closeSavedSheet,
            onReload = viewModel::loadSavedConversations,
            onOpen = viewModel::loadConversation,
            onDelete = viewModel::deleteConversation
        )
    }
}

/* ---------------- QUICK SUGGESTIONS ---------------- */

@Composable
private fun QuickSuggestionsRow(
    onSuggestion: (String) -> Unit
) {
    val suggestions = listOf(
        "Dame una cena rápida con lo que suele haber en casa",
        "Cómo organizar mejor mi despensa",
        "Ideas de recetas para aprovechar verduras",
        "Qué puedo comprar esta semana para ahorrar",
        "Plan semanal sencillo y barato",
        "Recetas altas en proteína"
    )

    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(suggestions, key = { it }) { text ->
            SuggestionChip(
                text = text,
                onClick = { onSuggestion(text) }
            )
        }
    }
}

@Composable
private fun SuggestionChip(
    text: String,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium
            )
        }
    )
}

/* ---------------- EMPTY STATE ---------------- */

@Composable
private fun ChatEmptyState(
    onTopicClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                ) {
                    Box(
                        modifier = Modifier.size(54.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = "Tu asistente está listo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Pregúntame recetas, ideas para ahorrar, o cómo organizar tu despensa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // ✅ NUEVO: chips conectados a acción real
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { onTopicClick("Dame ideas de recetas rápidas y fáciles") },
                        label = { Text("Recetas") }
                    )
                    AssistChip(
                        onClick = { onTopicClick("Cómo puedo ahorrar en la compra semanal") },
                        label = { Text("Ahorro") }
                    )
                    AssistChip(
                        onClick = { onTopicClick("Consejos para organizar mi despensa de forma práctica") },
                        label = { Text("Despensa") }
                    )
                }
            }
        }
    }
}

/* ---------------- CHAT BUBBLES ---------------- */

@Composable
private fun ChatBubble(msg: ChatMessage) {
    val isUser = msg.role == ChatRole.USER

    val userBrush = Brush.linearGradient(
        listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary
        )
    )

    val assistantBg = MaterialTheme.colorScheme.surface

    val fg = if (isUser)
        MaterialTheme.colorScheme.onPrimary
    else
        MaterialTheme.colorScheme.onSurface

    val align = if (isUser) Arrangement.End else Arrangement.Start

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = align
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (isUser) userBrush
                    else Brush.linearGradient(listOf(assistantBg, assistantBg))
                )
                .animateContentSize()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (!isUser) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                    ) {
                        Box(
                            modifier = Modifier.size(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SmartToy,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Chef IA",
                        style = MaterialTheme.typography.labelSmall,
                        color = fg.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.height(6.dp))
            }

            Text(
                text = msg.text,
                color = fg,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun TypingBubble() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 1.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.widthIn(max = 220.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Escribiendo...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/* ---------------- INPUT BAR ---------------- */

@Composable
private fun ChatInputBar(
    input: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    enabled: Boolean
) {
    Surface(
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ✅ NUEVO: multiline input
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = { Text("Escribe tu pregunta...") },
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            )

            Surface(
                shape = CircleShape,
                tonalElevation = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
            ) {
                IconButton(
                    onClick = onSend,
                    enabled = enabled && input.trim().isNotBlank()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

/* ---------------- SAVED SHEET ---------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedConversationsSheet(
    state: AiChatUiState,
    onClose: () -> Unit,
    onReload: () -> Unit,
    onOpen: (AiChatStorageRepository.SavedConversationLite) -> Unit,
    onDelete: (AiChatStorageRepository.SavedConversationLite) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onClose
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pequeño handle visual
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Conversaciones guardadas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(onClick = onReload) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Actualizar")
                }
            }

            if (state.loadingSaved) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else if (state.savedConversations.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Aún no tienes conversaciones guardadas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 440.dp)
                ) {
                    items(state.savedConversations, key = { it.id }) { conv ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        conv.title,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "${conv.messageCount} mensajes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                OutlinedButton(onClick = { onOpen(conv) }) {
                                    Text("Abrir")
                                }

                                IconButton(onClick = { onDelete(conv) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Eliminar conversación",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cerrar") }
        }
    }
}
