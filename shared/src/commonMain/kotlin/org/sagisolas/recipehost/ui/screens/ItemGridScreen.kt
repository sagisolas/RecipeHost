/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.ui.screens

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.sagisolas.recipehost.domain.catalog.CatalogItem
import org.sagisolas.recipehost.presentation.ItemGridUiState
import org.sagisolas.recipehost.presentation.ItemGridViewModel
import org.sagisolas.recipehost.shared.generated.resources.Res
import org.sagisolas.recipehost.shared.generated.resources.grid_mods
import org.sagisolas.recipehost.shared.generated.resources.grid_scan
import org.sagisolas.recipehost.shared.generated.resources.grid_search_clear
import org.sagisolas.recipehost.shared.generated.resources.grid_search_hint
import org.sagisolas.recipehost.shared.generated.resources.ic_backspace
import org.sagisolas.recipehost.ui.AppTheme
import org.sagisolas.recipehost.ui.WindowSizePreviews
import org.sagisolas.recipehost.ui.designsystem.McButton
import org.sagisolas.recipehost.ui.designsystem.McDimens
import org.sagisolas.recipehost.ui.designsystem.McPanel
import org.sagisolas.recipehost.ui.designsystem.McProgressBar
import org.sagisolas.recipehost.ui.designsystem.McSlotGrid
import org.sagisolas.recipehost.ui.designsystem.McText
import org.sagisolas.recipehost.ui.designsystem.McTextField
import org.sagisolas.recipehost.ui.designsystem.McTextFieldIconButton
import org.sagisolas.recipehost.ui.designsystem.McTheme
import org.sagisolas.recipehost.ui.designsystem.mcBackground
import org.sagisolas.recipehost.ui.designsystem.mcTiledBackground
import org.sagisolas.recipehost.ui.item.IconAtlasCache
import org.sagisolas.recipehost.ui.item.ItemIcon
import org.sagisolas.recipehost.ui.navigation.Navigator
import org.sagisolas.recipehost.ui.navigation.Screen
import org.sagisolas.recipehost.ui.rememberSampleIconAtlases
import org.sagisolas.recipehost.ui.tabScreenInsetsPadding

/**
 * The Items tab's first screen: Mods, search and Scan on top, a thin bar while Icons, then layouts, arrive, and
 * the Items as bare Icons, as many slot-sized cells per row as fit beside a scrollbar, on the tiled
 * dirt list background.
 */
@Composable
internal fun ItemGridScreen(
    viewModel: ItemGridViewModel,
    navigator: Navigator,
    atlases: IconAtlasCache,
    modifier: Modifier = Modifier,
) {
    // Main.immediate: the field's value must follow each edit within the same frame, or a fast
    // typist's next keystroke edits a stale value.
    val state by viewModel.state.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    ItemGridContent(
        state,
        atlases,
        onSearchTextChange = viewModel::onSearchTextChange,
        onOpenMods = { navigator.push(Screen.ModList) },
        onScan = viewModel::scan,
        onOpenItem = { navigator.push(Screen.Item(it)) },
        modifier,
    )
}

@Composable
private fun ItemGridContent(
    state: ItemGridUiState,
    atlases: IconAtlasCache,
    onSearchTextChange: (String) -> Unit,
    onOpenMods: () -> Unit,
    onScan: () -> Unit,
    onOpenItem: (itemId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().mcBackground(McTheme.skin.screen)) {
        Column(Modifier.tabScreenInsetsPadding(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)) {
            SearchPanel(state.searchText, onSearchTextChange, onOpenMods, onScan)
            state.loadingProgress?.let { McProgressBar(it, Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) }
        }
        McSlotGrid(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .mcTiledBackground(McTheme.skin.listBackground)
                .tabScreenInsetsPadding(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
        ) {
            items(state.items, key = { it.key }) { item ->
                ItemCell(item, atlases, onClick = { onOpenItem(item.itemId) })
            }
        }
    }
}

/** Mods, the search field and Scan, in a row. */
@Composable
private fun SearchPanel(
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onOpenMods: () -> Unit,
    onScan: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        McButton(stringResource(Res.string.grid_mods), onClick = onOpenMods)
        McTextField(
            searchText,
            onSearchTextChange,
            Modifier.weight(1f),
            hint = stringResource(Res.string.grid_search_hint),
            trailing =
                if (searchText.isEmpty()) {
                    null
                } else {
                    {
                        McTextFieldIconButton(
                            painterResource(Res.drawable.ic_backspace),
                            stringResource(Res.string.grid_search_clear),
                            onClick = { onSearchTextChange("") },
                        )
                    }
                },
        )
        McButton(stringResource(Res.string.grid_scan), onClick = onScan)
    }
}

/** One Item: tap opens it, a long press shows its id until dismissed. */
@Composable
private fun ItemCell(
    item: CatalogItem,
    atlases: IconAtlasCache,
    onClick: () -> Unit,
) {
    var showId by remember { mutableStateOf(false) }
    Box(
        Modifier.size(McDimens.SlotSize).combinedClickable(onLongClick = { showId = true }, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        ItemIcon(item.icon, atlases)
        if (showId) {
            val below = with(LocalDensity.current) { McDimens.SlotSize.roundToPx() }
            Popup(offset = IntOffset(0, below), onDismissRequest = { showId = false }) {
                McPanel { McText(item.itemId, maxLines = 1) }
            }
        }
    }
}

/** The same item id can be in several releases, each with its own Icon. */
private val CatalogItem.key get() = "$releaseId/$itemId"

@WindowSizePreviews
@Composable
private fun ItemGridPreview() {
    val state =
        ItemGridUiState(items = List(500) { CatalogItem(1, "sample:$it", "Item $it", null) }, loadingProgress = 0.4f)
    AppTheme { ItemGridContent(state, rememberSampleIconAtlases(), {}, {}, {}, {}) }
}
