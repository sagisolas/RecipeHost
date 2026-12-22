/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.ui.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics

/** One destination in an [McNavigationBar] or [McNavigationRail]. */
@Immutable
internal data class McNavigationItem(
    val label: String,
    val icon: Painter,
)

/**
 * The navigation along the bottom of a small window: equal-width [items], icon over label. Its
 * background also fills [windowInsets] (the system navigation bar by default), which the items stay
 * clear of.
 */
@Composable
internal fun McNavigationBar(
    items: List<McNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    Row(
        modifier
            .fillMaxWidth()
            .mcBackground(McTheme.skin.navigation)
            .windowInsetsPadding(windowInsets)
            .height(McDimens.NavigationItemHeight),
    ) {
        items.forEachIndexed { index, item ->
            NavigationItem(item, index == selectedIndex, { onSelect(index) }, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/**
 * The navigation along the start edge of a large window: an [McNavigationBar]'s [items], stacked
 * from the top. It widens when a large font makes a label too long. Its background also fills
 * [windowInsets], which the items stay clear of.
 */
@Composable
internal fun McNavigationRail(
    items: List<McNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    windowInsets: WindowInsets,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxHeight()
            .mcBackground(McTheme.skin.navigation)
            .windowInsetsPadding(windowInsets)
            .width(IntrinsicSize.Max)
            .widthIn(min = McDimens.NavigationRailMinWidth),
    ) {
        items.forEachIndexed { index, item ->
            NavigationItem(
                item,
                index == selectedIndex,
                { onSelect(index) },
                Modifier.fillMaxWidth().height(McDimens.NavigationItemHeight),
            )
        }
    }
}

@Composable
private fun NavigationItem(
    item: McNavigationItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val skin = McTheme.skin
    McPressable(
        onClick = onClick,
        textures = if (selected) McStateTextures.all(skin.navigationItemSelected) else skin.navigationItem,
        modifier = modifier.semantics { this.selected = selected },
        role = Role.Tab,
    ) {
        // The icon takes the label's colour, so either can come in any colour.
        val color = if (selected) McTheme.colors.textOnDark else McTheme.colors.textDisabled
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                item.icon,
                contentDescription = null,
                modifier = Modifier.size(McDimens.NavigationIconSize),
                colorFilter = ColorFilter.tint(color),
            )
            McText(
                text = item.label,
                color = color,
                style = McTheme.typography.small,
                maxLines = 1,
            )
        }
    }
}
