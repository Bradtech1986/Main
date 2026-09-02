package com.mealprep.crockpot

import android.app.Application

class MealPlannerApp : Application() {
    val graph: AppGraph by lazy { AppGraph(this) }
}
