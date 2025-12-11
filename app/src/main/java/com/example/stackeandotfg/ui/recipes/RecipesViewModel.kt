package com.example.stackeandotfg.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.stackeandotfg.data.model.RecipeDetail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class RecipesUiState(
    val loading: Boolean = true,
    val categories: List<MealCategory> = emptyList(),
    val selectedCategory: MealCategory? = null,
    val areas: List<MealArea> = emptyList(),
    val selectedArea: MealArea? = null,
    val meals: List<MealShort> = emptyList(),
    val featured: MealDetail? = null,
    val query: String = "",
    val error: String? = null
)

class RecipesViewModel(
    private val repo: RecipesRepository = RecipesRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(RecipesUiState())
    val state: StateFlow<RecipesUiState> = _state

    // ✅ Traductor EN->ES reutilizable
    private val translator = InstructionsTranslator()

    init { loadInitial() }

    override fun onCleared() {
        super.onCleared()
        translator.close()
    }

    fun loadInitial() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val categories = repo.getCategories()
                val areas = repo.getAreas()
                val featuredRaw = repo.getRandom()

                val selectedCategory = categories.firstOrNull()
                val mealsRaw = if (selectedCategory != null) {
                    repo.getMealsByCategory(selectedCategory.name)
                } else emptyList()

                val meals = localizeMealShorts(mealsRaw)
                val featured = localizeMealDetail(featuredRaw)

                _state.value = _state.value.copy(
                    loading = false,
                    categories = categories,
                    areas = areas,
                    selectedCategory = selectedCategory,
                    selectedArea = null,
                    meals = meals,
                    featured = featured
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al cargar recetas"
                )
            }
        }
    }

    fun refreshFeatured() {
        viewModelScope.launch {
            try {
                val featuredRaw = repo.getRandom()
                val featured = localizeMealDetail(featuredRaw)
                _state.value = _state.value.copy(featured = featured)
            } catch (_: Exception) { }
        }
    }

    fun onQueryChange(new: String) {
        _state.value = _state.value.copy(query = new)
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    fun selectCategory(category: MealCategory) {
        _state.value = _state.value.copy(
            selectedCategory = category,
            selectedArea = null,
            query = "",
            loading = true,
            error = null
        )

        viewModelScope.launch {
            try {
                val mealsRaw = repo.getMealsByCategory(category.name)
                val meals = localizeMealShorts(mealsRaw)

                _state.value = _state.value.copy(
                    loading = false,
                    meals = meals
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al cargar categoría"
                )
            }
        }
    }

    fun selectArea(area: MealArea?) {
        _state.value = _state.value.copy(
            selectedArea = area,
            selectedCategory = null,
            query = "",
            loading = true,
            error = null
        )

        viewModelScope.launch {
            try {
                val mealsRaw = if (area == null) {
                    val fallback = _state.value.categories.firstOrNull()
                    if (fallback != null) {
                        _state.value = _state.value.copy(selectedCategory = fallback)
                        repo.getMealsByCategory(fallback.name)
                    } else emptyList()
                } else {
                    repo.getMealsByArea(area.name)
                }

                val meals = localizeMealShorts(mealsRaw)

                _state.value = _state.value.copy(
                    loading = false,
                    meals = meals
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al cargar país/región"
                )
            }
        }
    }

    fun search() {
        val q = _state.value.query.trim()
        if (q.isBlank()) {
            _state.value.selectedArea?.let { selectArea(it); return }
            _state.value.selectedCategory?.let { selectCategory(it); return }
            loadInitial()
            return
        }

        _state.value = _state.value.copy(loading = true, error = null)

        viewModelScope.launch {
            try {
                val mealsRaw = repo.searchMeals(q)
                val meals = localizeMealShorts(mealsRaw)

                _state.value = _state.value.copy(
                    loading = false,
                    meals = meals
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al buscar recetas"
                )
            }
        }
    }

    suspend fun getMealDetail(id: String): MealDetail? =
        repo.getMealDetail(id)

    /**
     * ✅ DEVUELVE RecipeDetail listo para RecipeDetailScreen en español visual.
     * Aquí traducimos:
     * - título
     * - instrucciones
     * - nombres de ingredientes
     */
    suspend fun getRecipeDetail(id: String): RecipeDetail? {
        val mealRaw = repo.getMealDetail(id) ?: return null
        val meal = localizeMealDetail(mealRaw) ?: mealRaw

        val base = meal.toRecipeDetail()

        val titleEs = translator.translateEnToEs(base.title)

        val instrEs = base.instructions?.let { translator.translateEnToEs(it) }

        val ingEs = base.ingredients.map { ing ->
            try {
                ing.copy(name = translator.translateEnToEs(ing.name))
            } catch (_: Exception) {
                ing
            }
        }

        return base.copy(
            title = titleEs,
            instructions = instrEs,
            ingredients = ingEs
        )
    }

    // ---------------- LOCALIZACIÓN ----------------

    private suspend fun localizeMealShorts(meals: List<MealShort>): List<MealShort> {
        if (meals.isEmpty()) return meals

        val out = ArrayList<MealShort>(meals.size)
        for (m in meals) {
            val translated = try {
                translator.translateEnToEs(m.name)
            } catch (_: Exception) {
                m.name
            }

            out += m.copy(
                nameEs = translated.takeIf { it.isNotBlank() && it != m.name }
            )
        }
        return out
    }

    private suspend fun localizeMealDetail(meal: MealDetail?): MealDetail? {
        if (meal == null) return null

        val translatedName = try {
            translator.translateEnToEs(meal.name)
        } catch (_: Exception) {
            meal.name
        }

        return meal.copy(
            nameEs = translatedName.takeIf { it.isNotBlank() && it != meal.name }
        )
    }
}

