package com.mealprep.crockpot.data.model

/** Cuisine groupings used to sort/section the recipe browser. */
enum class Cuisine(val displayName: String, val emoji: String) {
    AMERICAN("American", "🍗"),
    MEXICAN("Mexican", "🌶️"),
    ITALIAN("Italian", "🍝"),
    ASIAN("Asian", "🥢"),
    INDIAN("Indian", "🍛"),
    MEDITERRANEAN("Mediterranean", "🫒"),
    BBQ_SOUTHERN("BBQ & Southern", "🔥"),
}
