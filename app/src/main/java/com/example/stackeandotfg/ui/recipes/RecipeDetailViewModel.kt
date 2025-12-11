package com.example.stackeandotfg.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.stackeandotfg.data.ShoppingRepository
import com.example.stackeandotfg.data.model.RecipeDetail
import com.example.stackeandotfg.data.model.RecipeIngredient
import com.example.stackeandotfg.data.model.ShoppingList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class RecipeDetailUiState(
    val loading: Boolean = false,
    val recipe: RecipeDetail? = null,
    val error: String? = null,
    val info: String? = null,

    val listsLoading: Boolean = false,
    val lists: List<ShoppingList> = emptyList(),
    val showListPicker: Boolean = false,
    val ingredientPending: RecipeIngredient? = null
)

class RecipeDetailViewModel(
    private val repo: ShoppingRepository = ShoppingRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(RecipeDetailUiState())
    val state: StateFlow<RecipeDetailUiState> = _state

    private val translator = InstructionsTranslator()

    override fun onCleared() {
        super.onCleared()
        translator.close()
    }

    fun setRecipe(recipe: RecipeDetail) {
        _state.value = _state.value.copy(recipe = recipe, error = null, info = null)

        // ✅ “Seguro anti-inglés” si este detalle llega desde otro módulo
        viewModelScope.launch {
            try {
                val titleEs = translator.translateEnToEs(recipe.title)
                val instrEs = recipe.instructions?.let { translator.translateEnToEs(it) }

                val ingredientsEs = recipe.ingredients.map { ing ->
                    try {
                        ing.copy(name = translator.translateEnToEs(ing.name))
                    } catch (_: Exception) {
                        ing
                    }
                }

                _state.value = _state.value.copy(
                    recipe = recipe.copy(
                        title = titleEs,
                        instructions = instrEs,
                        ingredients = ingredientsEs
                    )
                )
            } catch (_: Exception) {
                // si falla, dejamos el original
            }
        }
    }

    fun clearMessages() {
        _state.value = _state.value.copy(error = null, info = null)
    }

    fun openAddIngredientToList(ingredient: RecipeIngredient) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                listsLoading = true,
                showListPicker = false,
                ingredientPending = ingredient,
                error = null,
                info = null
            )

            try {
                val all = repo.getShoppingLists()
                val open = all.filter { !it.isClosed }

                _state.value = _state.value.copy(
                    listsLoading = false,
                    lists = open,
                    showListPicker = true
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    listsLoading = false,
                    lists = emptyList(),
                    ingredientPending = null,
                    showListPicker = false,
                    error = e.message ?: "Error al cargar listas"
                )
            }
        }
    }

    fun dismissListPicker() {
        _state.value = _state.value.copy(
            showListPicker = false,
            ingredientPending = null
        )
    }

    fun confirmAddIngredientToList(list: ShoppingList) {
        val ingredient = _state.value.ingredientPending ?: return

        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, info = null)
            try {
                repo.addShoppingItemFromIngredientToList(
                    ingredient = ingredient,
                    listId = list.id
                )

                _state.value = _state.value.copy(
                    loading = false,
                    showListPicker = false,
                    ingredientPending = null,
                    info = "Añadido \"${ingredient.name}\" a \"${list.name}\""
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Error al añadir ingrediente"
                )
            }
        }
    }
}
