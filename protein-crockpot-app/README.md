# High-Protein Crock Pot

A small, dependency-free static web app: 32 high-protein slow cooker recipes,
each with few ingredients, sortable by price or protein and filterable by
cuisine or diet. Select one or more meals and it builds a combined grocery
list (grouped by category, with a running cost estimate) plus the cooking
instructions for everything you picked.

## Running it

No build step and no server required for the basics:

```
open index.html      # macOS
xdg-open index.html  # Linux
```

If your browser is picky about `file://` access (some clipboard/permission
features behave better over http), serve it locally instead:

```
python3 -m http.server 8080
# then open http://localhost:8080
```

It's also just static files, so it can be hosted for free on GitHub Pages,
Netlify, Vercel, or Cloudflare Pages with zero configuration.

## What's in each recipe

- Cuisine tag, servings, protein grams/serving, cost/serving and total cost
- The costed grocery ingredients (kept short - most recipes use 4-7 items)
- Common pantry staples (salt, dried spices, oil) that are assumed on hand
  and left off the shopping list and ingredient count
- Slow cooker time/temp and step-by-step instructions

## Data accuracy notes

- **Prices** are rough U.S. national-average estimates (2025) for buying a
  full package/can/jar of an item - not a live price feed, and not what a
  partial amount actually costs at your store. They're meant for relative
  comparison (which meals are cheapest) and rough total planning, not an
  exact grocery bill. Regional and store-to-store pricing varies a lot,
  especially for meat and seafood - check your own store before budgeting
  tightly against these numbers.
- **Protein grams** are rounded estimates based on typical USDA nutrient
  values for the main ingredients at the listed serving size. They're a
  planning aid, not a substitute for exact macro tracking.
- The **grocery list** sums the listed price for every ingredient in every
  selected recipe, even if two recipes share a jar/bottle you'd only buy
  once (e.g. soy sauce, curry paste) - so it's a ceiling, and your real
  total will often come in a little lower.

## Project layout

```
protein-crockpot-app/
├── index.html       markup + modals
├── css/styles.css   styling (light/dark aware)
└── js/
    ├── recipes.js   recipe data (32 recipes)
    └── app.js       filtering, sorting, selection, grocery-list logic
```

This app is unrelated to the rest of this repository (BradGuard, the Android
parental-monitoring app) - it lives in its own folder and doesn't touch any
existing code.
