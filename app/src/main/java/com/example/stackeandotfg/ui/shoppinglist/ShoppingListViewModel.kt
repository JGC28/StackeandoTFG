package com.example.stackeandotfg.ui.shoppinglist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.stackeandotfg.data.ShoppingRepository
import com.example.stackeandotfg.data.model.ShoppingList
import com.example.stackeandotfg.data.model.ShoppingListItem
import com.example.stackeandotfg.ui.recipes.MealDbApi
import com.example.stackeandotfg.ui.scanner.OpenFoodApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ShoppingListUiState(
    val loading: Boolean = true,
    val lists: List<ShoppingList> = emptyList(),
    val selectedList: ShoppingList? = null,
    val items: List<ShoppingListItem> = emptyList(),
    val error: String? = null,
    val infoMessage: String? = null,

    // ✅ sugerencias imágenes para items manuales
    val suggestedItemImages: List<String> = emptyList(),
    val itemSuggestionsLoading: Boolean = false,
    val itemSuggestionsQuery: String = ""
)

class ShoppingListViewModel(
    private val repo: ShoppingRepository = ShoppingRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(ShoppingListUiState())
    val state: StateFlow<ShoppingListUiState> = _state

    // Sugerencias
    private var itemSuggestionsJob: Job? = null
    private val itemSuggestionsCache = mutableMapOf<String, List<String>>()

    init { loadLists() }

    fun clearMessages() {
        _state.value = _state.value.copy(error = null, infoMessage = null)
    }

    fun clearSelectedList() {
        _state.value = _state.value.copy(
            selectedList = null,
            items = emptyList(),
            error = null,
            infoMessage = null
        )
    }

    // ---------------- IMAGEN SUGGESTIONS (ITEMS) ----------------

    fun clearItemImageSuggestions() {
        itemSuggestionsJob?.cancel()
        _state.value = _state.value.copy(
            suggestedItemImages = emptyList(),
            itemSuggestionsLoading = false,
            itemSuggestionsQuery = ""
        )
    }

    fun onItemNameForImageSuggestions(name: String) {
        scheduleItemImageSuggestions(name = name, force = false)
    }

    fun refreshItemImageSuggestions(name: String) {
        scheduleItemImageSuggestions(name = name, force = true)
    }

    private fun scheduleItemImageSuggestions(name: String, force: Boolean) {
        val q = name.trim()
        if (q.isBlank()) {
            clearItemImageSuggestions()
            return
        }

        val key = q.lowercase()

        if (!force) {
            itemSuggestionsCache[key]?.let { cached ->
                _state.value = _state.value.copy(
                    suggestedItemImages = cached,
                    itemSuggestionsLoading = false,
                    itemSuggestionsQuery = q
                )
                return
            }

            if (_state.value.itemSuggestionsQuery.equals(q, ignoreCase = true)
                && _state.value.suggestedItemImages.isNotEmpty()
            ) {
                return
            }
        }

        itemSuggestionsJob?.cancel()
        itemSuggestionsJob = viewModelScope.launch {
            if (!force) delay(500)

            _state.value = _state.value.copy(
                itemSuggestionsLoading = true,
                itemSuggestionsQuery = q
            )

            try {
                val offImages = OpenFoodApi.searchProductImages(
                    query = q,
                    limit = 6,
                    shuffle = force
                ).distinct().take(3)

                val finalImages =
                    if (offImages.isNotEmpty()) offImages
                    else MealDbApi.searchMealThumbs(q, limit = 3)

                itemSuggestionsCache[key] = finalImages

                _state.value = _state.value.copy(
                    suggestedItemImages = finalImages,
                    itemSuggestionsLoading = false,
                    itemSuggestionsQuery = q
                )
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    suggestedItemImages = emptyList(),
                    itemSuggestionsLoading = false,
                    itemSuggestionsQuery = q
                )
            }
        }
    }

    // ---------------- LISTS ----------------

    fun loadLists() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, infoMessage = null)
            try {
                val lists = repo.getShoppingLists()
                val ordered = lists.sortedWith(
                    compareByDescending<ShoppingList> { it.isFavorite }
                        .thenByDescending { it.createdAt.seconds }
                )
                _state.value = _state.value.copy(loading = false, lists = ordered)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al cargar listas"
                )
            }
        }
    }

    private fun loadItemsForList(list: ShoppingList) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, infoMessage = null)
            try {
                val items = repo.getShoppingListItems(list.id)
                _state.value = _state.value.copy(
                    loading = false,
                    selectedList = list,
                    items = orderItems(items)
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al cargar productos de la lista"
                )
            }
        }
    }

    fun selectList(list: ShoppingList) {
        loadItemsForList(list)
    }

    fun createList(name: String, photoUrl: String? = null) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, infoMessage = null)
            try {
                repo.createShoppingList(name, photoUrl)
                loadLists()
                _state.value = _state.value.copy(
                    loading = false,
                    infoMessage = "Lista \"$name\" creada correctamente"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al crear lista"
                )
            }
        }
    }

    // ✅ NUEVO: actualizar foto de lista ya creada
    fun updateListPhoto(listId: String, photoUrl: String?) {
        viewModelScope.launch {
            try {
                repo.updateShoppingListPhoto(listId, photoUrl)

                // Refrescamos listas
                val refreshed = repo.getShoppingLists()
                val ordered = refreshed.sortedWith(
                    compareByDescending<ShoppingList> { it.isFavorite }
                        .thenByDescending { it.createdAt.seconds }
                )

                // Si estaba seleccionada, actualizamos también selectedList
                val currentSel = _state.value.selectedList
                val updatedSel = if (currentSel?.id == listId) {
                    refreshed.firstOrNull { it.id == listId }
                } else currentSel

                _state.value = _state.value.copy(
                    lists = ordered,
                    selectedList = updatedSel,
                    infoMessage = "Foto de la lista actualizada"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    error = e.message ?: "Error actualizando foto de lista"
                )
            }
        }
    }

    fun deleteList(list: ShoppingList) {
        viewModelScope.launch {
            try {
                repo.deleteShoppingList(list.id)
                loadLists()

                val wasSelected = _state.value.selectedList?.id == list.id
                _state.value = _state.value.copy(
                    selectedList = if (wasSelected) null else _state.value.selectedList,
                    items = if (wasSelected) emptyList() else _state.value.items,
                    infoMessage = "Lista \"${list.name}\" eliminada"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    error = e.message ?: "Error al eliminar lista"
                )
            }
        }
    }

    fun toggleFavoriteList(list: ShoppingList) {
        viewModelScope.launch {
            try {
                repo.setShoppingListFavorite(list.id, !list.isFavorite)
                loadLists()

                val sel = _state.value.selectedList
                if (sel?.id == list.id) {
                    _state.value = _state.value.copy(
                        selectedList = sel.copy(isFavorite = !list.isFavorite)
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    error = e.message ?: "Error al actualizar favorito"
                )
            }
        }
    }

    fun closeSelectedList(totalPrice: Double) {
        val list = _state.value.selectedList ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, infoMessage = null)
            try {
                repo.closeShoppingList(list.id, totalPrice)

                val refreshedLists = repo.getShoppingLists()
                val updatedList = refreshedLists.firstOrNull { it.id == list.id }
                val items = repo.getShoppingListItems(list.id)

                _state.value = _state.value.copy(
                    loading = false,
                    lists = refreshedLists.sortedWith(
                        compareByDescending<ShoppingList> { it.isFavorite }
                            .thenByDescending { it.createdAt.seconds }
                    ),
                    selectedList = updatedList,
                    items = orderItems(items),
                    infoMessage = "Lista cerrada con total: ${String.format("%.2f", totalPrice)} €"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al cerrar la lista"
                )
            }
        }
    }

    fun saveItem(item: ShoppingListItem) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, infoMessage = null)
            try {
                repo.upsertShoppingListItem(item)
                val list = _state.value.selectedList
                val items = if (list != null) repo.getShoppingListItems(list.id) else emptyList()

                _state.value = _state.value.copy(
                    loading = false,
                    items = orderItems(items),
                    infoMessage = "Producto guardado en la lista"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al guardar producto"
                )
            }
        }
    }

    fun toggleItemChecked(item: ShoppingListItem, checked: Boolean) {
        viewModelScope.launch {
            try {
                repo.toggleShoppingListItemChecked(item.id, checked)
                val list = _state.value.selectedList ?: return@launch
                val items = repo.getShoppingListItems(list.id)
                _state.value = _state.value.copy(items = orderItems(items))
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    error = e.message ?: "Error al actualizar producto"
                )
            }
        }
    }

    fun deleteItem(item: ShoppingListItem) {
        viewModelScope.launch {
            try {
                repo.deleteShoppingListItem(item.id)
                val list = _state.value.selectedList ?: return@launch
                val items = repo.getShoppingListItems(list.id)
                _state.value = _state.value.copy(
                    items = orderItems(items),
                    infoMessage = "Producto eliminado de la lista"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    error = e.message ?: "Error al eliminar producto"
                )
            }
        }
    }

    fun addItemToPantry(item: ShoppingListItem) {
        val sel = _state.value.selectedList
        if (sel?.isClosed == true) {
            _state.value = _state.value.copy(
                error = "La lista está cerrada. Solo puedes compartirla o marcarla como favorita."
            )
            return
        }

        viewModelScope.launch {
            try {
                repo.addProductFromShoppingListItem(item)
                _state.value = _state.value.copy(
                    infoMessage = "Producto añadido a la despensa"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    error = e.message ?: "Error al añadir a despensa"
                )
            }
        }
    }

    private fun orderItems(items: List<ShoppingListItem>): List<ShoppingListItem> {
        return items.sortedWith(
            compareBy<ShoppingListItem> { it.checked }
                .thenBy { it.name.lowercase() }
        )
    }
}
