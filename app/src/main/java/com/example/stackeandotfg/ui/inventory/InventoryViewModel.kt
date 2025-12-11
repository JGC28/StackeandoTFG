package com.example.stackeandotfg.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.stackeandotfg.data.ShoppingRepository
import com.example.stackeandotfg.data.model.Product
import com.example.stackeandotfg.data.model.ShoppingList
import com.example.stackeandotfg.ui.recipes.MealDbApi
import com.example.stackeandotfg.ui.scanner.OpenFoodApi
import com.google.firebase.Timestamp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import kotlin.random.Random

data class InventoryUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val products: List<Product> = emptyList(),
    val query: String = "",
    val filter: InventoryFilter = InventoryFilter.ALL,
    val sort: InventorySort = InventorySort.EXPIRY_ASC,
    val error: String? = null,
    val infoMessage: String? = null,

    val listsLoading: Boolean = false,
    val lists: List<ShoppingList> = emptyList(),
    val showListPicker: Boolean = false,
    val productPendingForList: Product? = null,

    // ✅ sugerencias de imágenes para creación manual
    val suggestedImages: List<String> = emptyList(),
    val suggestionsLoading: Boolean = false,
    val suggestionsQuery: String = ""
)

enum class InventoryFilter { ALL, LOW_STOCK, SOON, FAVS }
enum class InventorySort { EXPIRY_ASC, CATEGORY_ASC, FAVS_FIRST }

class InventoryViewModel(
    private val repo: ShoppingRepository = ShoppingRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(InventoryUiState())
    val state: StateFlow<InventoryUiState> = _state

    // ✅ Debounce + caché
    private var suggestionsJob: Job? = null
    private val suggestionsCache = mutableMapOf<String, List<String>>()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, infoMessage = null)
            try {
                val products = repo.getProducts()
                _state.value = _state.value.copy(loading = false, products = products)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al cargar despensa"
                )
            }
        }
    }

    fun onQueryChange(new: String) { _state.value = _state.value.copy(query = new) }
    fun onFilterChange(filter: InventoryFilter) { _state.value = _state.value.copy(filter = filter) }
    fun onSortChange(sort: InventorySort) { _state.value = _state.value.copy(sort = sort) }

    fun clearMessage() { _state.value = _state.value.copy(infoMessage = null, error = null) }

    // ✅ Limpia sugerencias (al cerrar diálogo o abrir uno nuevo)
    fun clearImageSuggestions() {
        suggestionsJob?.cancel()
        _state.value = _state.value.copy(
            suggestedImages = emptyList(),
            suggestionsLoading = false,
            suggestionsQuery = ""
        )
    }

    /**
     * ✅ Llamar desde el diálogo cuando cambia el nombre
     * (solo si no hay photoUrl).
     */
    fun onNameForImageSuggestions(name: String) {
        scheduleImageSuggestions(name = name, force = false)
    }

    /**
     * ✅ Botón "Refrescar sugerencias"
     */
    fun refreshImageSuggestions(name: String) {
        scheduleImageSuggestions(name = name, force = true)
    }

    /**
     * ✅ MEJORA CLAVE:
     * - Evita buscar con nombres cortos (ruido).
     * - Cache solo en modo normal.
     * - En refresh, fuerza variedad real.
     * - Pide un pool más grande y elige 3 diferentes.
     */
    private fun scheduleImageSuggestions(name: String, force: Boolean) {
        val q = name.trim()

        // ✅ Evitamos sugerencias con entradas cortas tipo "a", "ch", "ok"
        if (q.length < 3) {
            clearImageSuggestions()
            return
        }

        val key = q.lowercase()

        // ✅ Solo usamos caché si NO es refresh
        if (!force) {
            suggestionsCache[key]?.let { cached ->
                _state.value = _state.value.copy(
                    suggestedImages = cached,
                    suggestionsLoading = false,
                    suggestionsQuery = q
                )
                return
            }

            // Si ya estamos mostrando sugerencias para ese query, no repetimos llamadas
            if (_state.value.suggestionsQuery.equals(q, ignoreCase = true)
                && _state.value.suggestedImages.isNotEmpty()
            ) {
                return
            }
        }

        suggestionsJob?.cancel()
        suggestionsJob = viewModelScope.launch {
            if (!force) delay(500)

            _state.value = _state.value.copy(
                suggestionsLoading = true,
                suggestionsQuery = q
            )

            try {
                // 1) ✅ OpenFoodFacts primero
                // Pedimos un pool grande para poder variar resultados
                val offPool = OpenFoodApi.searchProductImages(
                    query = q,
                    limit = 12,
                    shuffle = force
                ).distinct()

                // ✅ Si estamos en refresh, mezclamos localmente de nuevo
                val offFinal = if (offPool.size > 3 && force) {
                    offPool.shuffled(Random(System.currentTimeMillis())).take(3)
                } else {
                    offPool.take(3)
                }

                // 2) ✅ TheMealDB fallback
                val finalImages =
                    if (offFinal.isNotEmpty()) {
                        offFinal
                    } else {
                        MealDbApi.searchMealThumbs(q, limit = 3)
                    }

                // ✅ Guardamos caché solo del resultado final "bueno"
                if (!force) {
                    suggestionsCache[key] = finalImages
                } else {
                    // Incluso en refresh, actualizamos caché con lo último visto
                    // para que no vuelva al set viejo si el usuario sigue escribiendo igual
                    suggestionsCache[key] = finalImages
                }

                _state.value = _state.value.copy(
                    suggestedImages = finalImages,
                    suggestionsLoading = false,
                    suggestionsQuery = q
                )
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    suggestedImages = emptyList(),
                    suggestionsLoading = false,
                    suggestionsQuery = q
                )
            }
        }
    }

    fun filteredProducts(): List<Product> {
        val s = _state.value
        val now = LocalDate.now()

        val filtered = s.products
            .filter { s.query.isBlank() || it.name.contains(s.query, ignoreCase = true) }
            .filter { p ->
                when (s.filter) {
                    InventoryFilter.ALL -> true
                    InventoryFilter.LOW_STOCK -> p.quantity <= 1.0
                    InventoryFilter.FAVS -> p.isPinned
                    InventoryFilter.SOON -> {
                        p.expiryDate?.let {
                            val date = Instant.ofEpochSecond(it.seconds)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            !date.isAfter(now.plusDays(3))
                        } ?: false
                    }
                }
            }

        return when (s.sort) {
            InventorySort.EXPIRY_ASC ->
                filtered.sortedBy { it.expiryDate?.seconds ?: Long.MAX_VALUE }
            InventorySort.CATEGORY_ASC ->
                filtered.sortedWith(compareBy<Product> { it.category ?: "ZZZ" }
                    .thenBy { it.name.lowercase() })
            InventorySort.FAVS_FIRST ->
                filtered.sortedWith(compareByDescending<Product> { it.isPinned }
                    .thenBy { it.expiryDate?.seconds ?: Long.MAX_VALUE })
        }
    }

    // ===================== CRUD DESPENSA ======================

    fun createProduct(
        name: String,
        quantityText: String,
        unit: String,
        category: String,
        priceText: String,
        purchaseDate: LocalDate?,
        expiryDate: LocalDate?,
        barcode: String?,
        photoUrl: String?
    ) {
        if (name.isBlank()) {
            _state.value = _state.value.copy(error = "El nombre no puede estar vacío")
            return
        }
        if (expiryDate == null) {
            _state.value = _state.value.copy(error = "La fecha de caducidad es obligatoria")
            return
        }

        val quantity = quantityText.toDoubleOrNull() ?: 0.0
        val price = priceText.toDoubleOrNull()

        val purchaseTs = purchaseDate?.let {
            val instant = it.atStartOfDay(ZoneId.systemDefault()).toInstant()
            Timestamp(Date.from(instant))
        }

        val expiryTs = run {
            val instant = expiryDate.atStartOfDay(ZoneId.systemDefault()).toInstant()
            Timestamp(Date.from(instant))
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null, infoMessage = null)
            try {
                val product = Product(
                    name = name.trim(),
                    quantity = quantity,
                    unit = unit.ifBlank { "uds" },
                    category = category.ifBlank { null },
                    price = price,
                    purchaseDate = purchaseTs,
                    expiryDate = expiryTs,
                    barcode = barcode?.ifBlank { null },
                    photoUrl = photoUrl
                )
                repo.upsertProduct(product)
                refresh()
                _state.value = _state.value.copy(
                    saving = false,
                    infoMessage = "Producto guardado correctamente"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    saving = false,
                    error = e.message ?: "Error al guardar producto"
                )
            }
        }
    }

    fun updateProduct(
        original: Product,
        name: String,
        quantityText: String,
        unit: String,
        category: String,
        priceText: String,
        purchaseDate: LocalDate?,
        expiryDate: LocalDate?,
        barcode: String?,
        photoUrl: String?
    ) {
        if (name.isBlank()) {
            _state.value = _state.value.copy(error = "El nombre no puede estar vacío")
            return
        }
        if (expiryDate == null) {
            _state.value = _state.value.copy(error = "La fecha de caducidad es obligatoria")
            return
        }

        val quantity = quantityText.toDoubleOrNull() ?: 0.0
        val price = priceText.toDoubleOrNull()

        val purchaseTs = purchaseDate?.let {
            val instant = it.atStartOfDay(ZoneId.systemDefault()).toInstant()
            Timestamp(Date.from(instant))
        }

        val expiryTs = run {
            val instant = expiryDate.atStartOfDay(ZoneId.systemDefault()).toInstant()
            Timestamp(Date.from(instant))
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null, infoMessage = null)
            try {
                val updated = original.copy(
                    name = name.trim(),
                    quantity = quantity,
                    unit = unit.ifBlank { "uds" },
                    category = category.ifBlank { null },
                    price = price,
                    purchaseDate = purchaseTs,
                    expiryDate = expiryTs,
                    barcode = barcode?.ifBlank { null },
                    photoUrl = photoUrl
                )

                repo.upsertProduct(updated)
                refresh()

                _state.value = _state.value.copy(
                    saving = false,
                    infoMessage = "Producto actualizado correctamente"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    saving = false,
                    error = e.message ?: "Error al actualizar producto"
                )
            }
        }
    }

    fun addQuickPurchase(product: Product, amount: Double = 1.0) {
        if (product.id.isBlank()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null, infoMessage = null)
            try {
                repo.addPurchase(product.id, amount)
                refresh()
                _state.value = _state.value.copy(
                    saving = false,
                    infoMessage = "Uso registrado para ${product.name}"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    saving = false,
                    error = e.message ?: "Error al registrar uso"
                )
            }
        }
    }

    fun toggleFavorite(product: Product) {
        if (product.id.isBlank()) return
        viewModelScope.launch {
            try {
                repo.setFavorite(product.id, !product.isPinned)
                refresh()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Error al actualizar favorito")
            }
        }
    }

    fun deleteProduct(product: Product) {
        if (product.id.isBlank()) return
        viewModelScope.launch {
            try {
                repo.deleteProduct(product.id)
                refresh()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Error al eliminar producto")
            }
        }
    }

    fun restoreProduct(product: Product) {
        viewModelScope.launch {
            try {
                repo.upsertProduct(product)
                refresh()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Error al restaurar producto")
            }
        }
    }

    // ===================== DESPENSA -> LISTA (SELECTOR) ======================

    fun openAddToListPicker(product: Product) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                listsLoading = true,
                error = null,
                infoMessage = null,
                productPendingForList = product
            )

            try {
                val lists = repo.getShoppingLists()
                val openLists = lists.filter { !it.isClosed }

                _state.value = _state.value.copy(
                    listsLoading = false,
                    lists = openLists,
                    showListPicker = true
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    listsLoading = false,
                    error = e.message ?: "Error al cargar listas",
                    showListPicker = false,
                    lists = emptyList(),
                    productPendingForList = null
                )
            }
        }
    }

    fun closeAddToListPicker() {
        _state.value = _state.value.copy(
            showListPicker = false,
            productPendingForList = null
        )
    }

    fun addPendingProductToList(list: ShoppingList, amount: Double = 1.0) {
        val product = _state.value.productPendingForList ?: return

        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null, infoMessage = null)
            try {
                repo.addShoppingItemFromProductToList(product, list.id, amount)

                _state.value = _state.value.copy(
                    saving = false,
                    infoMessage = "Añadido a \"${list.name}\": ${product.name}",
                    showListPicker = false,
                    productPendingForList = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    saving = false,
                    error = e.message ?: "Error al añadir a la lista"
                )
            }
        }
    }
}
