package com.mealprep.crockpot.data.model

/** Aisle grouping for the generated grocery list, in the order a store is usually walked. */
enum class GroceryCategory(val displayName: String) {
    PRODUCE("Produce"),
    MEAT_SEAFOOD("Meat & Seafood"),
    DAIRY_EGGS("Dairy & Eggs"),
    GRAINS_BREAD("Grains & Bread"),
    CANNED_PANTRY("Canned & Pantry"),
    CONDIMENTS_SAUCES("Condiments & Sauces"),
    SPICES_SEASONINGS("Spices & Seasonings"),
    FROZEN("Frozen"),
    OTHER("Other"),
}
