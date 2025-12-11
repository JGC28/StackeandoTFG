package com.example.stackeandotfg.ui.recipes

class RecipesRepository {

    suspend fun getCategories(): List<MealCategory> =
        MealDbApi.fetchCategories()

    suspend fun getAreas(): List<MealArea> =
        MealDbApi.fetchAreas()

    suspend fun getMealsByCategory(category: String): List<MealShort> =
        MealDbApi.filterByCategory(category)

    suspend fun getMealsByArea(area: String): List<MealShort> =
        MealDbApi.filterByArea(area)

    suspend fun searchMeals(query: String): List<MealShort> =
        MealDbApi.searchByName(query)

    suspend fun getMealDetail(id: String): MealDetail? =
        MealDbApi.lookupMeal(id)

    suspend fun getRandom(): MealDetail? =
        MealDbApi.randomMeal()
}
