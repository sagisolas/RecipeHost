/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.sagisolas.recipehost.presentation.ItemTab
import org.sagisolas.recipehost.presentation.ItemUiState
import org.sagisolas.recipehost.presentation.ItemViewModel
import org.sagisolas.recipehost.presentation.RecipeSectionUi
import org.sagisolas.recipehost.presentation.StackUi
import org.sagisolas.recipehost.shared.generated.resources.Res
import org.sagisolas.recipehost.shared.generated.resources.back
import org.sagisolas.recipehost.shared.generated.resources.ic_bookmark
import org.sagisolas.recipehost.shared.generated.resources.ic_bookmark_filled
import org.sagisolas.recipehost.shared.generated.resources.item_bookmark
import org.sagisolas.recipehost.shared.generated.resources.item_no_recipes
import org.sagisolas.recipehost.shared.generated.resources.item_tab_recipes
import org.sagisolas.recipehost.shared.generated.resources.item_tab_uses
import org.sagisolas.recipehost.shared.generated.resources.item_unbookmark
import org.sagisolas.recipehost.ui.AppTheme
import org.sagisolas.recipehost.ui.SampleRecipeLayouts
import org.sagisolas.recipehost.ui.WindowSizePreviews
import org.sagisolas.recipehost.ui.designsystem.McHeader
import org.sagisolas.recipehost.ui.designsystem.McIconButton
import org.sagisolas.recipehost.ui.designsystem.McPager
import org.sagisolas.recipehost.ui.designsystem.McSlot
import org.sagisolas.recipehost.ui.designsystem.McTabs
import org.sagisolas.recipehost.ui.designsystem.McText
import org.sagisolas.recipehost.ui.designsystem.McTheme
import org.sagisolas.recipehost.ui.designsystem.McVerticalDivider
import org.sagisolas.recipehost.ui.designsystem.mcBackground
import org.sagisolas.recipehost.ui.item.IconAtlasCache
import org.sagisolas.recipehost.ui.item.LayoutImageCache
import org.sagisolas.recipehost.ui.item.StackIcon
import org.sagisolas.recipehost.ui.navigation.Navigator
import org.sagisolas.recipehost.ui.navigation.Screen
import org.sagisolas.recipehost.ui.recipe.RecipeLayout
import org.sagisolas.recipehost.ui.recipe.RecipeVariantDropdown
import org.sagisolas.recipehost.ui.rememberSampleIconAtlases
import org.sagisolas.recipehost.ui.rememberSampleLayoutImages
import org.sagisolas.recipehost.ui.tabScreenInsetsPadding

/**
 * An Item, pushed onto the current tab's stack: its Icon, name and id on top, then its Recipes and
 * Uses, side by side in a wide window and as tabs otherwise. Each is a list of one section per
 * recipe type. Tapping a stack opens its Item.
 */
@Composable
internal fun ItemScreen(
    viewModel: ItemViewModel,
    navigator: Navigator,
    atlases: IconAtlasCache,
    layoutImages: LayoutImageCache,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ItemContent(state, atlases, onSelectTab = viewModel::selectTab, onBack = navigator::pop, modifier) { tab, section ->
        RecipeSection(
            section,
            atlases,
            layoutImages,
            onPrevious = { viewModel.previous(tab, section.typeId) },
            onNext = { viewModel.next(tab, section.typeId) },
            onToggleBookmark = { viewModel.toggleBookmark(tab, section.typeId) },
            onSelectVariant = { viewModel.selectVariant(tab, section.typeId, it) },
            onOpen = { navigator.push(Screen.Item(it)) },
        )
    }
}

@Composable
private fun ItemContent(
    state: ItemUiState,
    atlases: IconAtlasCache,
    onSelectTab: (ItemTab) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    section: @Composable (ItemTab, RecipeSectionUi) -> Unit,
) {
    // Kept out here, so each side stays where it was when the tab or the window's size changes.
    val listStates = ItemTab.entries.associateWith { rememberLazyListState() }
    val sideBySide =
        currentWindowAdaptiveInfoV2()
            .windowSizeClass
            .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
    Column(modifier.fillMaxSize().mcBackground(McTheme.skin.screen).tabScreenInsetsPadding()) {
        Header(state.header, atlases, onBack)
        if (!sideBySide) {
            McTabs(
                tabs = ItemTab.entries.map { titleOf(it) },
                selectedIndex = state.tab.ordinal,
                onSelect = { onSelectTab(ItemTab.entries[it]) },
            )
        }
        Row(Modifier.weight(1f)) {
            val shown = if (sideBySide) ItemTab.entries else listOf(state.tab)
            shown.forEachIndexed { index, tab ->
                if (index > 0) McVerticalDivider()
                Column(Modifier.weight(1f)) {
                    if (sideBySide) {
                        McText(
                            titleOf(tab),
                            Modifier.padding(horizontal = 8.dp),
                            color = McTheme.colors.textOnDark,
                            style = McTheme.typography.title,
                        )
                    }
                    SectionList(state.sections(tab), listStates.getValue(tab)) { section(tab, it) }
                }
            }
        }
    }
}

@Composable
private fun titleOf(tab: ItemTab): String =
    stringResource(
        when (tab) {
            ItemTab.Recipes -> Res.string.item_tab_recipes
            ItemTab.Uses -> Res.string.item_tab_uses
        },
    )

/** One side's [sections], a hint when there are none, or nothing while they load. */
@Composable
private fun SectionList(
    sections: List<RecipeSectionUi>?,
    listState: LazyListState,
    section: @Composable (RecipeSectionUi) -> Unit,
) {
    if (sections == null) return
    if (sections.isEmpty()) {
        McText(
            stringResource(Res.string.item_no_recipes),
            Modifier.fillMaxWidth().padding(16.dp),
            color = McTheme.colors.textOnDark,
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(sections, key = { it.typeId }) { section(it) }
    }
}

/**
 * An [McHeader] with the Item's Icon, then its display name over its id, left-aligned beside it;
 * the Icon and text are centred as one group.
 * An unresolved Item shows only its id.
 */
@Composable
private fun Header(
    item: StackUi?,
    atlases: IconAtlasCache,
    onBack: () -> Unit,
) {
    McHeader(onBack, stringResource(Res.string.back)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (item != null) {
                McSlot { StackIcon(item, atlases) }
            }
            Column {
                McText(
                    item?.item?.displayName ?: "",
                    color = McTheme.colors.textOnDark,
                    style = McTheme.typography.title,
                    maxLines = 2,
                )
                McText(
                    item?.item?.itemId ?: "",
                    color = McTheme.colors.textOnDark,
                    style = McTheme.typography.small,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * One recipe type: its type id with the bookmark button and the pager at the end, the
 * "From <instance>" choice when the recipe has several bodies, then the recipe.
 */
@Composable
private fun RecipeSection(
    section: RecipeSectionUi,
    atlases: IconAtlasCache,
    layoutImages: LayoutImageCache,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSelectVariant: (Int) -> Unit,
    onOpen: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            McText(
                section.title,
                Modifier.weight(1f),
                color = McTheme.colors.textOnDark,
                style = McTheme.typography.small,
                maxLines = 2,
            )
            BookmarkButton(section.bookmarked, onToggleBookmark)
            McPager(section.index, section.count, onPrevious, onNext)
        }
        RecipeVariantDropdown(section.variants, section.selectedVariant, onSelectVariant)
        RecipeLayout(section.layout, atlases, layoutImages, onOpen)
    }
}

/** Bookmarks the recipe shown, or removes its bookmark: filled while it has one. */
@Composable
private fun BookmarkButton(
    bookmarked: Boolean,
    onToggle: () -> Unit,
) {
    val icon = if (bookmarked) Res.drawable.ic_bookmark_filled else Res.drawable.ic_bookmark
    val label = if (bookmarked) Res.string.item_unbookmark else Res.string.item_bookmark
    McIconButton(painterResource(icon), stringResource(label), onToggle)
}

@WindowSizePreviews
@Composable
private fun ItemPreview() {
    val sections =
        SampleRecipeLayouts.mapIndexed { i, layout ->
            RecipeSectionUi("sample:type_$i", "Recipe type $i", 0, 12, "sample:$i", emptyList(), 0, layout)
        }
    val atlases = rememberSampleIconAtlases()
    val layoutImages = rememberSampleLayoutImages()
    AppTheme {
        ItemContent(
            ItemUiState(StackUi("sample:item", 1, null), recipes = sections.take(3), uses = sections.reversed()),
            atlases,
            onSelectTab = {},
            onBack = {},
        ) { _, section ->
            RecipeSection(section, atlases, layoutImages, {}, {}, {}, {}, {})
        }
    }
}
