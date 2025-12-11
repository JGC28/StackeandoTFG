package com.example.stackeandotfg.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.stackeandotfg.data.ShoppingRepository
import com.example.stackeandotfg.data.model.Product
import com.example.stackeandotfg.util.toLocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class StatsUiState(
    val loading: Boolean = true,
    val products: List<Product> = emptyList(),

    // Derivados calculados en VM
    val totalProducts: Int = 0,
    val totalPurchases: Int = 0,
    val mostBought: Product? = null,
    val soonProducts: List<Product> = emptyList(),
    val topProducts: List<Product> = emptyList(),

    // ✅ NUEVO: KPI de valor estimado en despensa
    val estimatedPantryValue: Double = 0.0,

    // ✅ NUEVO: dataset para mini gráfica (simple)
    // Usaremos top N por compras.
    val activityChartProducts: List<Product> = emptyList(),

    // Caducidades
    val expiredProducts: List<Product> = emptyList(),
    val expiringSoonProducts: List<Product> = emptyList(),

    val error: String? = null
)

class StatsViewModel(
    private val repo: ShoppingRepository = ShoppingRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(StatsUiState())
    val state: StateFlow<StatsUiState> = _state

    companion object {
        private const val SOON_DAYS: Long = 3
        private const val TOP_LIMIT = 8
        private const val CHART_LIMIT = 7
    }

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)

            try {
                val products = repo.getProducts()
                val today = LocalDate.now()
                val soonLimit = today.plusDays(SOON_DAYS)

                val totalProducts = products.size
                val totalPurchases = products.sumOf { it.timesBought }
                val mostBought = products.maxByOrNull { it.timesBought }

                // Próximas compras sugeridas (incluye hoy)
                val soonProducts = products
                    .filter { p ->
                        p.nextSuggested?.let {
                            val d = it.toLocalDate()
                            !d.isAfter(soonLimit)
                        } ?: false
                    }
                    .sortedBy { it.nextSuggested?.seconds }

                val topProducts = products
                    .filter { it.timesBought > 0 }
                    .sortedByDescending { it.timesBought }
                    .take(TOP_LIMIT)

                // ✅ KPI valor estimado de despensa
                val estimatedValue = products.sumOf { p ->
                    val price = p.price ?: 0.0
                    val qty = p.quantity.takeIf { it > 0 } ?: 0.0
                    price * qty
                }

                // ✅ Dataset mini gráfica (simple usando top por compras)
                val activityChartProducts = products
                    .filter { it.timesBought > 0 }
                    .sortedByDescending { it.timesBought }
                    .take(CHART_LIMIT)

                // Caducidades
                val withExpiry = products.filter { it.expiryDate != null }

                val expired = withExpiry.filter { p ->
                    val d = p.expiryDate!!.toLocalDate()
                    d.isBefore(today)
                }.sortedBy { it.expiryDate?.seconds }

                val expiringSoon = withExpiry.filter { p ->
                    val d = p.expiryDate!!.toLocalDate()
                    !d.isBefore(today) && !d.isAfter(soonLimit)
                }.sortedBy { it.expiryDate?.seconds }

                _state.value = StatsUiState(
                    loading = false,
                    products = products,
                    totalProducts = totalProducts,
                    totalPurchases = totalPurchases,
                    mostBought = mostBought,
                    soonProducts = soonProducts,
                    topProducts = topProducts,
                    estimatedPantryValue = estimatedValue,
                    activityChartProducts = activityChartProducts,
                    expiredProducts = expired,
                    expiringSoonProducts = expiringSoon,
                    error = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al cargar estadísticas"
                )
            }
        }
    }
}
