(function () {
  "use strict";

  const state = {
    search: "",
    cuisine: "all",
    diets: new Set(),
    sort: "price-asc",
    selected: new Set(),
  };

  const grid = document.getElementById("recipe-grid");
  const resultCount = document.getElementById("result-count");
  const cuisineFilter = document.getElementById("cuisine-filter");
  const searchInput = document.getElementById("search");
  const sortBy = document.getElementById("sort-by");
  const dietChips = document.querySelectorAll(".chip[data-diet]");
  const selectionBar = document.getElementById("selection-bar");
  const selectionCount = document.getElementById("selection-count");
  const selectionCost = document.getElementById("selection-cost");
  const viewGroceryListBtn = document.getElementById("view-grocery-list");
  const clearSelectionBtn = document.getElementById("clear-selection");

  const recipeModal = document.getElementById("recipe-modal");
  const modalBody = document.getElementById("modal-body");
  const modalClose = document.getElementById("modal-close");

  const groceryModal = document.getElementById("grocery-modal");
  const groceryBody = document.getElementById("grocery-body");
  const groceryClose = document.getElementById("grocery-close");

  const currency = (n) => `$${n.toFixed(2)}`;

  function populateCuisineFilter() {
    const cuisines = Array.from(new Set(RECIPES.map((r) => r.cuisine))).sort();
    for (const c of cuisines) {
      const opt = document.createElement("option");
      opt.value = c;
      opt.textContent = c;
      cuisineFilter.appendChild(opt);
    }
  }

  function getFilteredSortedRecipes() {
    let list = RECIPES.filter((r) => {
      if (state.cuisine !== "all" && r.cuisine !== state.cuisine) return false;
      for (const d of state.diets) {
        if (!r.diet.includes(d)) return false;
      }
      if (state.search) {
        const q = state.search.toLowerCase();
        const inName = r.name.toLowerCase().includes(q);
        const inIngredients = r.ingredients.some((i) => i.name.toLowerCase().includes(q));
        const inCuisine = r.cuisine.toLowerCase().includes(q);
        if (!inName && !inIngredients && !inCuisine) return false;
      }
      return true;
    });

    switch (state.sort) {
      case "price-asc":
        list.sort((a, b) => a.costPerServing - b.costPerServing);
        break;
      case "price-desc":
        list.sort((a, b) => b.costPerServing - a.costPerServing);
        break;
      case "cuisine":
        list.sort((a, b) => a.cuisine.localeCompare(b.cuisine) || a.name.localeCompare(b.name));
        break;
      case "protein-desc":
        list.sort((a, b) => b.proteinPerServing - a.proteinPerServing);
        break;
      case "name":
        list.sort((a, b) => a.name.localeCompare(b.name));
        break;
    }
    return list;
  }

  function renderGrid() {
    const list = getFilteredSortedRecipes();
    grid.innerHTML = "";

    if (list.length === 0) {
      grid.innerHTML = `<p class="empty-state">No recipes match those filters. Try clearing search or diet filters.</p>`;
    }

    resultCount.textContent = `${list.length} meal${list.length === 1 ? "" : "s"} shown${
      state.cuisine !== "all" ? ` in ${state.cuisine}` : ""
    }`;

    for (const r of list) {
      const card = document.createElement("article");
      card.className = "recipe-card";

      const dietTags = r.diet.map((d) => `<span class="diet-tag">${capitalize(d)}</span>`).join("");

      card.innerHTML = `
        <div class="recipe-card-top">
          <div>
            <span class="cuisine-tag">${escapeHtml(r.cuisine)}</span>
            <h3>${escapeHtml(r.name)}</h3>
          </div>
        </div>
        <div class="recipe-stats">
          <span><strong>${currency(r.costPerServing)}</strong>/serving</span>
          <span><strong>${r.proteinPerServing}g</strong> protein</span>
          <span><strong>${r.ingredientCount}</strong> ingredients</span>
          <span>${r.servings} servings</span>
        </div>
        ${dietTags ? `<div class="diet-tags">${dietTags}</div>` : ""}
        <div class="recipe-card-actions">
          <label class="select-label">
            <input type="checkbox" data-id="${r.id}" ${state.selected.has(r.id) ? "checked" : ""} />
            Select
          </label>
          <button type="button" class="btn-view" data-view="${r.id}">View recipe</button>
        </div>
      `;
      grid.appendChild(card);
    }

    grid.querySelectorAll('input[type="checkbox"][data-id]').forEach((cb) => {
      cb.addEventListener("change", (e) => {
        const id = e.target.getAttribute("data-id");
        if (e.target.checked) state.selected.add(id);
        else state.selected.delete(id);
        renderSelectionBar();
      });
    });

    grid.querySelectorAll("[data-view]").forEach((btn) => {
      btn.addEventListener("click", () => openRecipeModal(btn.getAttribute("data-view")));
    });
  }

  function renderSelectionBar() {
    const count = state.selected.size;
    if (count === 0) {
      selectionBar.hidden = true;
      return;
    }
    selectionBar.hidden = false;
    const selectedRecipes = RECIPES.filter((r) => state.selected.has(r.id));
    const totalCost = selectedRecipes.reduce((sum, r) => sum + r.totalCost, 0);
    selectionCount.textContent = `${count} meal${count === 1 ? "" : "s"} selected`;
    selectionCost.textContent = `Est. grocery total: ${currency(totalCost)}`;
  }

  function capitalize(s) {
    return s.charAt(0).toUpperCase() + s.slice(1);
  }

  function escapeHtml(s) {
    const div = document.createElement("div");
    div.textContent = s;
    return div.innerHTML;
  }

  // ---- Recipe detail modal ----

  function openRecipeModal(id) {
    const r = RECIPES.find((x) => x.id === id);
    if (!r) return;

    modalBody.innerHTML = `
      <span class="cuisine-tag">${escapeHtml(r.cuisine)}</span>
      <h2 id="modal-title">${escapeHtml(r.name)}</h2>
      <div class="modal-meta">
        <span><strong>${currency(r.costPerServing)}</strong>/serving (${currency(r.totalCost)} total)</span>
        <span><strong>${r.proteinPerServing}g</strong> protein/serving</span>
        <span>${r.servings} servings</span>
        <span>${escapeHtml(r.crockTime)}</span>
      </div>
      <div class="modal-section">
        <h4>Grocery ingredients (${r.ingredientCount})</h4>
        <ul>
          ${r.ingredients
            .map((i) => `<li>${escapeHtml(i.amount)} ${escapeHtml(i.name)} <span class="item-price">(~${currency(i.price)})</span></li>`)
            .join("")}
        </ul>
        ${
          r.staples.length
            ? `<p class="staples-note">Pantry staples used (assumed on hand, not costed): ${r.staples
                .map(escapeHtml)
                .join(", ")}.</p>`
            : ""
        }
      </div>
      <div class="modal-section">
        <h4>Cooking instructions</h4>
        <ol>
          ${r.instructions.map((step) => `<li>${escapeHtml(step)}</li>`).join("")}
        </ol>
      </div>
      <div class="recipe-card-actions">
        <label class="select-label">
          <input type="checkbox" id="modal-select" ${state.selected.has(r.id) ? "checked" : ""} />
          Select this meal
        </label>
      </div>
    `;

    document.getElementById("modal-select").addEventListener("change", (e) => {
      if (e.target.checked) state.selected.add(r.id);
      else state.selected.delete(r.id);
      renderSelectionBar();
      renderGrid();
    });

    recipeModal.hidden = false;
  }

  modalClose.addEventListener("click", () => (recipeModal.hidden = true));
  recipeModal.addEventListener("click", (e) => {
    if (e.target === recipeModal) recipeModal.hidden = true;
  });

  // ---- Grocery list ----

  function buildGroceryList(selectedRecipes) {
    // Group costed ingredients by lowercase name, keeping every recipe's
    // line so nothing gets silently merged into a wrong quantity.
    const byName = new Map();
    for (const r of selectedRecipes) {
      for (const ing of r.ingredients) {
        const key = ing.name.toLowerCase();
        if (!byName.has(key)) {
          byName.set(key, { name: ing.name, category: ing.category, entries: [] });
        }
        byName.get(key).entries.push({ amount: ing.amount, price: ing.price, recipe: r.name });
      }
    }

    const categoryOrder = ["Protein", "Produce", "Canned", "Sauce", "Dairy", "Pantry"];
    const categories = new Map();
    for (const item of byName.values()) {
      if (!categories.has(item.category)) categories.set(item.category, []);
      categories.get(item.category).push(item);
    }

    let total = 0;
    for (const item of byName.values()) {
      for (const e of item.entries) total += e.price;
    }

    return { categories, categoryOrder, total };
  }

  function renderGroceryList() {
    const selectedRecipes = RECIPES.filter((r) => state.selected.has(r.id));
    if (selectedRecipes.length === 0) return;

    const { categories, categoryOrder, total } = buildGroceryList(selectedRecipes);
    const servingsTotal = selectedRecipes.reduce((s, r) => s + r.servings, 0);

    let html = `
      <h2 id="grocery-title">Grocery List</h2>
      <p>${selectedRecipes.length} meal${selectedRecipes.length === 1 ? "" : "s"} selected &middot; ${servingsTotal} servings total</p>
      <div class="grocery-total">Estimated total: ${currency(total)} (avg ${currency(total / servingsTotal)}/serving)</div>
      <p class="disclaimer">
        Each line lists the amount needed per recipe. If two recipes use the same ingredient, buy enough to cover
        both amounts listed &mdash; and if you already have a partly-used jar/bottle from a previous recipe (e.g.
        soy sauce, curry paste), you likely don't need to buy it again, so your real total will often be a bit
        lower than the estimate above.
      </p>
    `;

    for (const cat of categoryOrder) {
      const items = categories.get(cat);
      if (!items || items.length === 0) continue;
      html += `<div class="grocery-category"><h4>${escapeHtml(cat)}</h4>`;
      for (const item of items) {
        const totalPrice = item.entries.reduce((s, e) => s + e.price, 0);
        const noteParts = item.entries.map((e) => `${escapeHtml(e.amount)} for ${escapeHtml(e.recipe)}`);
        html += `
          <div class="grocery-item">
            <span>${escapeHtml(item.name)}<span class="item-note">${noteParts.join(" + ")}</span></span>
            <span class="item-price">${currency(totalPrice)}</span>
          </div>
        `;
      }
      html += `</div>`;
    }

    // Combined pantry staples list across selected recipes.
    const staples = new Set();
    for (const r of selectedRecipes) r.staples.forEach((s) => staples.add(s));
    if (staples.size) {
      html += `<div class="grocery-category"><h4>Pantry staples (check you have these)</h4><p>${Array.from(staples)
        .map(escapeHtml)
        .join(", ")}</p></div>`;
    }

    html += `<div class="grocery-actions">
      <button type="button" class="btn btn-primary" id="copy-list">Copy list as text</button>
    </div>`;

    html += `<h3>Cooking instructions</h3>`;
    for (const r of selectedRecipes) {
      html += `
        <div class="meal-instructions-block">
          <h5>${escapeHtml(r.name)} <span class="item-note">(${escapeHtml(r.crockTime)})</span></h5>
          <ol>${r.instructions.map((s) => `<li>${escapeHtml(s)}</li>`).join("")}</ol>
        </div>
      `;
    }

    groceryBody.innerHTML = html;

    document.getElementById("copy-list").addEventListener("click", () => {
      const text = buildGroceryListText(selectedRecipes, categories, categoryOrder, total, servingsTotal);
      navigator.clipboard
        .writeText(text)
        .then(() => {
          const btn = document.getElementById("copy-list");
          const original = btn.textContent;
          btn.textContent = "Copied!";
          setTimeout(() => (btn.textContent = original), 1500);
        })
        .catch(() => {
          alert("Couldn't copy automatically -- select and copy the list manually.");
        });
    });

    groceryModal.hidden = false;
  }

  function buildGroceryListText(selectedRecipes, categories, categoryOrder, total, servingsTotal) {
    let lines = [];
    lines.push(`Grocery List -- ${selectedRecipes.length} meals, ${servingsTotal} servings`);
    lines.push(`Estimated total: ${currency(total)}`);
    lines.push("");
    for (const cat of categoryOrder) {
      const items = categories.get(cat);
      if (!items || items.length === 0) continue;
      lines.push(`${cat.toUpperCase()}`);
      for (const item of items) {
        const totalPrice = item.entries.reduce((s, e) => s + e.price, 0);
        const noteParts = item.entries.map((e) => `${e.amount} for ${e.recipe}`);
        lines.push(`- ${item.name}: ${noteParts.join(" + ")} (${currency(totalPrice)})`);
      }
      lines.push("");
    }
    lines.push("MEALS & INSTRUCTIONS");
    for (const r of selectedRecipes) {
      lines.push("");
      lines.push(`${r.name} (${r.crockTime})`);
      r.instructions.forEach((step, i) => lines.push(`${i + 1}. ${step}`));
    }
    return lines.join("\n");
  }

  groceryClose.addEventListener("click", () => (groceryModal.hidden = true));
  groceryModal.addEventListener("click", (e) => {
    if (e.target === groceryModal) groceryModal.hidden = true;
  });

  // ---- Wire up controls ----

  searchInput.addEventListener("input", (e) => {
    state.search = e.target.value.trim();
    renderGrid();
  });

  cuisineFilter.addEventListener("change", (e) => {
    state.cuisine = e.target.value;
    renderGrid();
  });

  sortBy.addEventListener("change", (e) => {
    state.sort = e.target.value;
    renderGrid();
  });

  dietChips.forEach((chip) => {
    chip.addEventListener("click", () => {
      const diet = chip.getAttribute("data-diet");
      if (state.diets.has(diet)) {
        state.diets.delete(diet);
        chip.classList.remove("active");
      } else {
        state.diets.add(diet);
        chip.classList.add("active");
      }
      renderGrid();
    });
  });

  viewGroceryListBtn.addEventListener("click", renderGroceryList);

  clearSelectionBtn.addEventListener("click", () => {
    state.selected.clear();
    renderSelectionBar();
    renderGrid();
  });

  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
      recipeModal.hidden = true;
      groceryModal.hidden = true;
    }
  });

  // ---- Init ----

  populateCuisineFilter();
  renderGrid();
  renderSelectionBar();
})();
