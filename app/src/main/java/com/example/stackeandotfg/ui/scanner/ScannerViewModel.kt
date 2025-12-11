package com.example.stackeandotfg.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ScannerUiState(
    val manualCode: String = "",
    val lastCode: String? = null,

    val loadingProduct: Boolean = false,
    val productInfo: OpenFoodProductInfo? = null,
    val error: String? = null,

    val saving: Boolean = false,

    val lists: List<ShoppingListLite> = emptyList(),
    val listsLoading: Boolean = false,
    val listsError: String? = null,
    val selectedList: ShoppingListLite? = null,

    val listsLoadedOnce: Boolean = false
)

class ScannerViewModel(
    private val storage: ScannerStorageRepository = ScannerStorageRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(ScannerUiState())
    val state: StateFlow<ScannerUiState> = _state

    fun onManualCodeChange(new: String) {
        _state.value = _state.value.copy(
            manualCode = new.filter { it.isDigit() },
            error = null
        )
    }

    fun onSearchManualCode() {
        val code = _state.value.manualCode.trim()
        if (code.isBlank()) return
        fetchProduct(code)
    }

    fun onCodeScanned(code: String) {
        val clean = code.trim()
        if (clean.isBlank()) return
        if (_state.value.lastCode == clean && _state.value.productInfo?.barcode == clean) return

        _state.value = _state.value.copy(
            lastCode = clean,
            manualCode = clean,
            error = null
        )

        fetchProduct(clean)
    }

    private fun fetchProduct(code: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                loadingProduct = true,
                productInfo = null,
                error = null,
                listsError = null,
                selectedList = null
            )

            val info = runCatching { OpenFoodApi.fetchProduct(code) }
                .getOrElse { OpenFoodProductInfo(found = false, barcode = code) }

            if (!info.found) {
                _state.value = _state.value.copy(
                    loadingProduct = false,
                    productInfo = info,
                    error = "No se encontró un producto con ese código."
                )
                return@launch
            }

            _state.value = _state.value.copy(
                loadingProduct = false,
                productInfo = info
            )
        }
    }

    fun ensureListsLoaded() {
        if (_state.value.listsLoadedOnce || _state.value.listsLoading) return
        loadLists()
    }

    private fun loadLists() {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                listsLoading = true,
                listsError = null
            )

            runCatching { storage.getListsLite() }
                .onFailure { e ->
                    _state.value = _state.value.copy(
                        listsLoading = false,
                        listsError = e.message ?: "Error al cargar listas",
                        lists = emptyList(),
                        selectedList = null,
                        listsLoadedOnce = true
                    )
                }
                .onSuccess { lists ->
                    _state.value = _state.value.copy(
                        listsLoading = false,
                        lists = lists,
                        selectedList = lists.firstOrNull(),
                        listsLoadedOnce = true
                    )
                }
        }
    }

    fun selectList(list: ShoppingListLite) {
        _state.value = _state.value.copy(selectedList = list)
    }

    fun discardProduct() {
        _state.value = _state.value.copy(
            productInfo = null,
            error = null,
            listsError = null,
            saving = false
        )
    }

    fun saveCurrentProductToPantry() {
        val info = _state.value.productInfo ?: return
        if (!info.found) return

        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null)

            runCatching { storage.addToPantry(info) }
                .onSuccess {
                    _state.value = _state.value.copy(
                        saving = false,
                        error = "✅ Producto añadido a tu despensa"
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        saving = false,
                        error = it.message ?: "Error al guardar en despensa"
                    )
                }
        }
    }

    fun saveCurrentProductToSelectedList() {
        val info = _state.value.productInfo ?: return
        if (!info.found) return

        ensureListsLoaded()

        val list = _state.value.selectedList
        if (list == null) {
            _state.value = _state.value.copy(
                error = "Selecciona una lista para continuar."
            )
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null)

            runCatching { storage.addToList(list.id, info) }
                .onSuccess {
                    _state.value = _state.value.copy(
                        saving = false,
                        error = "✅ Producto añadido a la lista \"${list.name}\""
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        saving = false,
                        error = it.message ?: "Error al guardar en la lista"
                    )
                }
        }
    }
}
