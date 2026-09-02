package com.mealprep.crockpot.data.repo

import com.mealprep.crockpot.data.RecipeCatalog
import com.mealprep.crockpot.data.db.CustomGroceryItemDao
import com.mealprep.crockpot.data.db.CustomGroceryItemEntity
import com.mealprep.crockpot.data.db.GroceryCheckDao
import com.mealprep.crockpot.data.db.GroceryCheckEntity
import com.mealprep.crockpot.data.db.PlannedMealDao
import com.mealprep.crockpot.data.db.PlannedMealEntity
import com.mealprep.crockpot.data.grocery.CustomGroceryItem
import com.mealprep.crockpot.data.grocery.GroceryListGenerator
import com.mealprep.crockpot.data.grocery.GrocerySection
import com.mealprep.crockpot.data.grocery.PlannedRecipe
import com.mealprep.crockpot.data.model.GroceryCategory
import com.mealprep.crockpot.data.model.Recipe
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class MealPlanRepository(
    private val plannedMealDao: PlannedMealDao,
    private val groceryCheckDao: GroceryCheckDao,
    private val customGroceryItemDao: CustomGroceryItemDao,
) {
    private val recipesById: Map<String, Recipe> = RecipeCatalog.all.associateBy { it.id }

    val plannedRecipes: Flow<List<PlannedRecipe>> = plannedMealDao.observeAll().map { entities ->
        entities.mapNotNull { entity ->
            recipesById[entity.recipeId]?.let { recipe -> PlannedRecipe(recipe, entity.servings) }
        }
    }

    fun isPlanned(recipeId: String): Flow<Boolean> =
        plannedMealDao.observeAll().map { entities -> entities.any { it.recipeId == recipeId } }

    suspend fun addToPlan(recipe: Recipe) {
        plannedMealDao.upsert(
            PlannedMealEntity(recipeId = recipe.id, servings = recipe.servings, addedAtMillis = System.currentTimeMillis()),
        )
    }

    suspend fun removeFromPlan(recipeId: String) {
        plannedMealDao.delete(recipeId)
    }

    suspend fun setServings(recipeId: String, servings: Int) {
        val current = plannedMealDao.observeAll().first().firstOrNull { it.recipeId == recipeId } ?: return
        plannedMealDao.upsert(current.copy(servings = servings.coerceIn(1, 24)))
    }

    suspend fun clearPlan() {
        plannedMealDao.clear()
    }

    val groceryList: Flow<List<GrocerySection>> = combine(
        plannedRecipes,
        groceryCheckDao.observeAll(),
        customGroceryItemDao.observeAll(),
    ) { planned, checks, customEntities ->
        val checkedKeys = checks.filter { it.checked }.map { it.itemKey }.toSet()
        val customItems = customEntities.map {
            CustomGroceryItem(id = it.id, label = it.label, category = GroceryCategory.valueOf(it.category), checked = it.checked)
        }
        GroceryListGenerator.build(planned, checkedKeys, customItems)
    }

    suspend fun setChecked(itemKey: String, checked: Boolean) {
        if (itemKey.startsWith("custom:")) {
            val id = itemKey.removePrefix("custom:")
            val item = customGroceryItemDao.observeAll().first().firstOrNull { it.id == id } ?: return
            customGroceryItemDao.upsert(item.copy(checked = checked))
        } else {
            groceryCheckDao.upsert(GroceryCheckEntity(itemKey = itemKey, checked = checked))
        }
    }

    suspend fun addCustomItem(label: String, category: GroceryCategory) {
        customGroceryItemDao.upsert(
            CustomGroceryItemEntity(
                id = UUID.randomUUID().toString(),
                label = label,
                category = category.name,
                checked = false,
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun clearCheckedItems() {
        groceryCheckDao.clearChecked()
        customGroceryItemDao.clearChecked()
    }

    suspend fun clearGroceryList() {
        groceryCheckDao.clearAll()
        customGroceryItemDao.clearAll()
    }
}
