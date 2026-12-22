/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.sagisolas.recipehost.domain.catalog.CatalogItem
import org.sagisolas.recipehost.domain.catalog.StackResolution
import org.sagisolas.recipehost.domain.recipes.RecipeDirection
import org.sagisolas.recipehost.domain.recipes.RecipeGroup
import org.sagisolas.recipehost.domain.recipes.RecipeVariant

/**
 * What the Item screen shows: the Item in its [header], and the sections of its [recipes] and [uses].
 * Both are always here; [tab] says which one shows when there is room for only one.
 */
internal data class ItemUiState(
    /** `null` until the Item is looked up. */
    val header: StackUi? = null,
    val tab: ItemTab = ItemTab.Recipes,
    /** `null` until they first arrive. */
    val recipes: List<RecipeSectionUi>? = null,
    /** `null` until they first arrive. */
    val uses: List<RecipeSectionUi>? = null,
) {
    fun sections(tab: ItemTab): List<RecipeSectionUi>? =
        when (tab) {
            ItemTab.Recipes -> recipes
            ItemTab.Uses -> uses
        }
}

/** The Item screen's two sides, in tab order. */
internal enum class ItemTab { Recipes, Uses }

/**
 * One recipe type's section, headed by [title]: the type's name, or its [typeId] when the `Catalog`
 * has no name for it. It shows the recipe at [index] of its [count], in its [selectedVariant];
 * [bookmarked] says whether that recipe has a `Bookmark`.
 * [variants] lists each variant's Instance names, newest first, and is empty when the recipe has
 * only one body, so there is nothing to choose.
 */
internal data class RecipeSectionUi(
    val typeId: String,
    val title: String,
    val index: Int,
    val count: Int,
    val recipeId: String,
    val variants: List<List<String>>,
    val selectedVariant: Int,
    val layout: RecipeLayoutUi,
    val bookmarked: Boolean = false,
)

/** An Item's screen: its recipes and uses. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ItemViewModel(
    itemId: String,
    itemRecipes: (String, RecipeDirection) -> Flow<List<RecipeGroup>>,
    private val resolveStacks: (List<String>) -> Flow<Map<String, StackResolution>>,
    bookmarkedIds: Flow<Set<String>>,
    private val toggleRecipeBookmark: suspend (String) -> Unit,
) : ViewModel() {
    private val tab = MutableStateFlow(ItemTab.Recipes)

    /**
     * Where each section is, by side and type id; a missing one is at its first recipe's newest
     * variant. A type can be on both sides, each at its own position.
     */
    private val positions = MutableStateFlow(emptyMap<SectionKey, Position>())

    private val recipes = sectionsOf(ItemTab.Recipes, itemRecipes(itemId, RecipeDirection.Recipes))

    /**
     * Loaded only once the recipes are here: the `Catalog` may read on one connection, where an Item
     * with thousands of uses would hold the recipes back.
     */
    private val uses =
        sectionsOf(
            ItemTab.Uses,
            flow {
                recipes.first { it != null }
                emitAll(itemRecipes(itemId, RecipeDirection.Uses))
            },
        )

    private val header: Flow<StackUi> =
        resolveStacks(listOf(itemId)).map {
            StackUi(itemId, count = 1, item = it[itemId]?.let(::itemOf))
        }

    private val content: Flow<ItemUiState> =
        combine(header, recipes, uses, bookmarkedIds, alternativeTicks()) { header, recipes, uses, bookmarked, tick ->
            ItemUiState(
                header = header,
                recipes = recipes?.shownAt(tick, bookmarked),
                uses = uses?.shownAt(tick, bookmarked),
            )
        }

    val state: StateFlow<ItemUiState> =
        combine(content, tab) { content, tab -> content.copy(tab = tab) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ItemUiState())

    fun selectTab(tab: ItemTab) {
        this.tab.value = tab
    }

    /** Pages [typeId]'s section forward, stopping at its last recipe; it shows its newest variant. */
    fun next(
        tab: ItemTab,
        typeId: String,
    ) = page(tab, typeId, +1)

    /** Pages [typeId]'s section back, stopping at its first recipe; it shows its newest variant. */
    fun previous(
        tab: ItemTab,
        typeId: String,
    ) = page(tab, typeId, -1)

    /** Shows variant [index] of the recipe [typeId]'s section is at. */
    fun selectVariant(
        tab: ItemTab,
        typeId: String,
        index: Int,
    ) {
        val key = SectionKey(tab, typeId)
        positions.update { it + (key to (it[key] ?: Position()).copy(variant = index)) }
    }

    /** Bookmarks the recipe [typeId]'s section shows, or removes its bookmark if it has one. */
    fun toggleBookmark(
        tab: ItemTab,
        typeId: String,
    ) {
        val section = shownSection(tab, typeId) ?: return
        viewModelScope.launch { toggleRecipeBookmark(section.recipeId) }
    }

    private fun page(
        tab: ItemTab,
        typeId: String,
        by: Int,
    ) {
        val section = shownSection(tab, typeId) ?: return
        val key = SectionKey(tab, typeId)
        positions.update { it + (key to Position(page = (section.index + by).coerceIn(0, section.count - 1))) }
    }

    private fun shownSection(
        tab: ItemTab,
        typeId: String,
    ): RecipeSectionUi? = state.value.sections(tab)?.firstOrNull { it.typeId == typeId }

    /**
     * One side's [groups] at their positions, or `null` until they first arrive.
     *
     * The sections and their stacks' Items change together: the screen keeps the previous recipe
     * until the new one's stacks resolve, so they never flash as unresolved.
     */
    private fun sectionsOf(
        tab: ItemTab,
        groups: Flow<List<RecipeGroup>>,
    ): StateFlow<ResolvedSections?> {
        val ownPositions =
            positions.map { all -> all.filterKeys { it.tab == tab }.mapKeys { it.key.typeId } }.distinctUntilChanged()
        return combine(groups, ownPositions) { groups, positions ->
            groups.map { placedSection(it, positions[it.typeId] ?: Position()) }
        }.flatMapLatest { sections ->
            resolveItems(sections.flatMap { it.variant.display.itemIds }.distinct(), resolveStacks).map {
                ResolvedSections(sections, it)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)
    }
}

/** A section of one side. */
private data class SectionKey(
    val tab: ItemTab,
    val typeId: String,
)

/** A section's pager [page] and the [variant] shown of the recipe there. */
private data class Position(
    val page: Int = 0,
    val variant: Int = 0,
)

/** One side's sections at their positions, with the Items of their stacks. */
private class ResolvedSections(
    val sections: List<PlacedSection>,
    val items: Map<String, CatalogItem?>,
) {
    fun shownAt(
        tick: Int,
        bookmarked: Set<String>,
    ): List<RecipeSectionUi> = sections.map { sectionOf(it, items, tick, it.recipe.recipeId in bookmarked) }
}

/** A group at its pager's recipe and that recipe's chosen variant, before its stacks resolve. */
private class PlacedSection(
    val group: RecipeGroup,
    val index: Int,
    val variantIndex: Int,
) {
    val recipe get() = group.recipes[index]
    val variant: RecipeVariant get() = recipe.variants[variantIndex]
}

/** [group] at [position], kept inside the group and the recipe if they shrank since. */
private fun placedSection(
    group: RecipeGroup,
    position: Position,
): PlacedSection {
    val index = position.page.coerceIn(0, group.recipes.lastIndex)
    return PlacedSection(group, index, position.variant.coerceIn(0, group.recipes[index].variants.lastIndex))
}

private fun sectionOf(
    placed: PlacedSection,
    items: Map<String, CatalogItem?>,
    tick: Int,
    bookmarked: Boolean,
) = RecipeSectionUi(
    typeId = placed.group.typeId,
    title = placed.group.name ?: placed.group.typeId,
    index = placed.index,
    count = placed.group.recipes.size,
    recipeId = placed.recipe.recipeId,
    variants = variantChoicesOf(placed.recipe.variants),
    selectedVariant = placed.variantIndex,
    layout = layoutOf(placed.variant.display, items, tick),
    bookmarked = bookmarked,
)
