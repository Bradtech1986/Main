package com.mealprep.crockpot

import android.content.Context
import com.mealprep.crockpot.data.db.AppDatabase
import com.mealprep.crockpot.data.repo.MealPlanRepository

/** Simple hand-rolled dependency graph - deliberately no DI framework given the app's size. */
class AppGraph(context: Context) {

    val appContext: Context = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.get(appContext) }

    val mealPlanRepository: MealPlanRepository by lazy {
        MealPlanRepository(
            plannedMealDao = database.plannedMealDao(),
            groceryCheckDao = database.groceryCheckDao(),
            customGroceryItemDao = database.customGroceryItemDao(),
        )
    }
}
