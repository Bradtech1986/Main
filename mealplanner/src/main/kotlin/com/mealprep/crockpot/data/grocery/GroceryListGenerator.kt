package com.mealprep.crockpot.data.grocery

import com.mealprep.crockpot.data.model.GroceryCategory
import com.mealprep.crockpot.data.model.Recipe

/** A recipe in the current meal plan, scaled to a chosen serving count. */
data class PlannedRecipe(val recipe: Recipe, val servings: Int)

private data class AccumulatedIngredient(
    val displayName: String,
    val category: GroceryCategory,
    var quantity: Double?,
    val unit: String?,
    val recipes: MutableSet<String>,
)

/**
 * Merges ingredients across every planned recipe into a shoppable, aisle-grouped list.
 *
 * Ingredients are combined when they share a name (case-insensitive) and unit; quantities are
 * scaled per-recipe by [PlannedRecipe.servings] / the recipe's default serving count first, then
 * summed. Ingredients without a countable quantity (unit-less "to taste" items) are still listed,
 * just without a merged amount.
 */
object GroceryListGenerator {

    fun build(
        plannedRecipes: List<PlannedRecipe>,
        checkedKeys: Set<String>,
        customItems: List<CustomGroceryItem>,
    ): List<GrocerySection> {
        val merged = LinkedHashMap<String, AccumulatedIngredient>()

        for (planned in plannedRecipes) {
            val scale = planned.servings.toDouble() / planned.recipe.servings.toDouble()
            for (ingredient in planned.recipe.ingredients) {
                val key = "${ingredient.name.lowercase()}|${ingredient.unit?.lowercase().orEmpty()}"
                val scaledQuantity = ingredient.quantity?.let { it * scale }
                val existing = merged[key]
                if (existing == null) {
                    merged[key] = AccumulatedIngredient(
                        displayName = ingredient.name,
                        category = ingredient.category,
                        quantity = scaledQuantity,
                        unit = ingredient.unit,
                        recipes = mutableSetOf(planned.recipe.name),
                    )
                } else {
                    if (scaledQuantity != null && existing.quantity != null) {
                        existing.quantity = existing.quantity!! + scaledQuantity
                    }
                    existing.recipes.add(planned.recipe.name)
                }
            }
        }

        val byCategory = LinkedHashMap<GroceryCategory, MutableList<GroceryLine>>()

        merged.forEach { (key, acc) ->
            val quantityLabel = acc.quantity?.let { qty ->
                val amount = QuantityFormat.format(qty)
                if (acc.unit != null) "$amount ${acc.unit}" else amount
            }
            val line = GroceryLine(
                key = key,
                displayName = acc.displayName,
                quantityLabel = quantityLabel,
                fromRecipes = acc.recipes.sorted(),
                checked = checkedKeys.contains(key),
            )
            byCategory.getOrPut(acc.category) { mutableListOf() }.add(line)
        }

        customItems.forEach { item ->
            val line = GroceryLine(
                key = "custom:${item.id}",
                displayName = item.label,
                quantityLabel = null,
                fromRecipes = emptyList(),
                checked = item.checked,
                isCustom = true,
            )
            byCategory.getOrPut(item.category) { mutableListOf() }.add(line)
        }

        return GroceryCategory.entries.mapNotNull { category ->
            byCategory[category]?.let { lines -> GrocerySection(category, lines.sortedBy { it.displayName }) }
        }
    }
}
