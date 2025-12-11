package com.example.stackeandotfg.ui.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.stackeandotfg.data.model.ShoppingList

@Composable
fun SelectShoppingListDialog(
    lists: List<ShoppingList>,
    onDismiss: () -> Unit,
    onConfirm: (ShoppingList) -> Unit
) {
    val selected = remember(lists) { mutableStateOf(lists.firstOrNull()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Selecciona una lista") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (lists.isEmpty()) {
                    Text("No tienes listas abiertas disponibles.")
                } else {
                    lists.forEach { list ->
                        OutlinedButton(
                            onClick = { selected.value = list },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (selected.value?.id == list.id)
                                    "✅ ${list.name}"
                                else
                                    list.name
                            )
                        }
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

