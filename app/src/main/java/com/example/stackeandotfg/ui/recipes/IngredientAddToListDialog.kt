package com.example.stackeandotfg.ui.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.stackeandotfg.data.model.ShoppingList

@Composable
fun IngredientAddToListDialog(
    lists: List<ShoppingList>,
    onDismiss: () -> Unit,
    onConfirm: (ShoppingList) -> Unit
) {
    val selected = remember(lists) { mutableStateOf(lists.firstOrNull()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir ingrediente") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (lists.isEmpty()) {
                    Text(
                        "No tienes listas abiertas disponibles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    lists.forEach { list ->
                        val isSel = selected.value?.id == list.id

                        ElevatedAssistChip(
                            onClick = { selected.value = list },
                            label = {
                                Text(
                                    text = if (isSel) "✅ ${list.name}" else list.name
                                )
                            },
                            colors = AssistChipDefaults.elevatedAssistChipColors(
                                containerColor = if (isSel)
                                    MaterialTheme.colorScheme.primaryContainer
                                else
                                    MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { selected.value?.let(onConfirm) },
                enabled = selected.value != null
            ) { Text("Añadir") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
