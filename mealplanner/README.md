# Crockpot Planner

A standalone Android app for planning crockpot/slow-cooker dinners: browse
recipes by cuisine, filter for high protein / lower calorie / few
ingredients / kid-friendly / budget, add a few to a meal plan, and generate
one combined, aisle-sorted grocery list with cooking instructions for each
recipe. It shares this Gradle project with BradGuard purely for convenience
(one repo, one `gradlew`) - it has no functional relationship to BradGuard
and needs **no permissions and no network access**: everything ships in the
app and your meal plan/grocery list live in a local database on your phone.

## What it does

- **Browse** - 20 crockpot recipes grouped by cuisine (American, Mexican,
  Italian, Asian, Indian, Mediterranean, BBQ & Southern), each sortable by
  rating, protein, calories, or cost, and filterable by kid-friendly, high
  protein (28g+), lower calorie (400 or less), 6 or fewer ingredients, and
  budget picks ($2.50/serving or less).
- **Recipe detail** - full ingredient list, numbered slow-cooker
  instructions, nutrition/cost/time at a glance, and a kitchen tip.
- **Meal plan** - add one or several recipes, adjust servings per recipe,
  see the estimated total cost.
- **Grocery list** - every planned recipe's ingredients merged into one
  checklist, combined by matching name + unit and scaled to your chosen
  servings, grouped the way a store is laid out (produce, meat, dairy,
  pantry, condiments, spices, frozen). Check items off as you shop, add
  your own extra items, and clear the list when you're done.

## On the recipe data

Ratings, review counts, and nutrition/cost figures are rounded, real-world
estimates for *this style* of recipe, compiled from well-known slow-cooker
recipe sources (Skinnytaste, Budget Bytes, AllRecipes, and similar) - see
each recipe's source note in the app. They're a practical planning guide,
not lab-verified nutrition facts or a live pull from any single site, so
treat calorie/protein numbers as approximate, especially if you're tracking
precisely.

## Building for your Samsung S24

Same toolchain as the rest of this repo - JDK 17, Android Studio (Giraffe/
Koala or newer), minSdk 26, compileSdk/targetSdk 34. This module was
**not** compiled in the environment it was generated in (no Android SDK, no
network access to `dl.google.com`), so build and click through it once
before relying on it:

1. Open the repo root in Android Studio and let it sync.
2. Run `./gradlew :mealplanner:assembleDebug`, or use the Studio run
   configuration for the `mealplanner` module, targeting your S24 over USB
   (with Developer Options + USB debugging on) or an emulator.
3. For a build you keep long-term, `./gradlew :mealplanner:assembleRelease`
   needs your own signing config in `mealplanner/build.gradle.kts` - none
   is checked in.
