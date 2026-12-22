/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.sagisolas.recipehost.shared.generated.resources.Res
import org.sagisolas.recipehost.shared.generated.resources.ic_bookmark
import org.sagisolas.recipehost.shared.generated.resources.ic_build
import org.sagisolas.recipehost.shared.generated.resources.ic_grid_view
import org.sagisolas.recipehost.shared.generated.resources.tab_bookmarks
import org.sagisolas.recipehost.shared.generated.resources.tab_items
import org.sagisolas.recipehost.shared.generated.resources.tab_settings
import org.sagisolas.recipehost.ui.designsystem.McNavigationBar
import org.sagisolas.recipehost.ui.designsystem.McNavigationItem
import org.sagisolas.recipehost.ui.designsystem.McNavigationRail
import org.sagisolas.recipehost.ui.designsystem.McTheme
import org.sagisolas.recipehost.ui.designsystem.mcBackground
import org.sagisolas.recipehost.ui.navigation.Navigator
import org.sagisolas.recipehost.ui.navigation.Screen
import org.sagisolas.recipehost.ui.navigation.StackEntry
import org.sagisolas.recipehost.ui.navigation.Tab
import org.sagisolas.recipehost.ui.navigation.noTransition
import org.sagisolas.recipehost.ui.navigation.popTransition
import org.sagisolas.recipehost.ui.navigation.predictivePopTransition
import org.sagisolas.recipehost.ui.navigation.pushTransition

/**
 * The tabs' root: a `NavDisplay` of the selected tab's stack, beside an [McNavigationRail] in a large
 * window and above an [McNavigationBar] otherwise. Either stays visible on pushed screens. Back is
 * handled by `NavDisplay`, which calls [Navigator.pop].
 */
@Composable
internal fun RootScaffold(
    navigator: Navigator,
    modifier: Modifier = Modifier,
    screen: @Composable (Screen) -> Unit,
) {
    // Every tab keeps its decorated entries, so a hidden tab keeps its saved state and ViewModels.
    val entries =
        Tab.entries.associateWith { tab ->
            rememberDecoratedNavEntries(
                backStack = navigator.stacks.getValue(tab),
                entryDecorators =
                    listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                // The default content key is the key's toString(), which includes StackEntry's unique id.
                entryProvider = { key ->
                    val entry = key as StackEntry
                    NavEntry(key) { screen(entry.screen) }
                },
            )
        }
    TabsLayout(
        items = Tab.entries.map { navigationItem(it) },
        selectedIndex = navigator.selectedTab.ordinal,
        onSelect = { navigator.selectTab(Tab.entries[it]) },
        modifier = modifier,
    ) { contentModifier ->
        NavDisplay(
            entries = entries.getValue(navigator.selectedTab),
            onBack = navigator::pop,
            modifier = contentModifier,
            // A push slides the new screen in from the right; a pop slides the screen being left
            // off to the right, quickly for the back button and with the finger for the back
            // gesture. The push checks the stack depth: NavDisplay also consults transitionSpec
            // while it finishes a released back gesture, and must not run the push slide then.
            transitionSpec = {
                if (targetState.previousEntries.size > initialState.previousEntries.size) {
                    pushTransition()
                } else {
                    noTransition()
                }
            },
            popTransitionSpec = { popTransition() },
            predictivePopTransitionSpec = { predictivePopTransition() },
        )
    }
}

/**
 * [content] with the navigation for the window's size: a rail beside it, or a bar below it. The
 * content keeps its place in the composition when a resize swaps the two, so it keeps its state.
 */
@Composable
private fun TabsLayout(
    items: List<McNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    val showRail =
        currentWindowAdaptiveInfoV2().windowSizeClass.isAtLeastBreakpoint(
            WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
            WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND,
        )
    val navigationSide = if (showRail) WindowInsetsSides.Start else WindowInsetsSides.Bottom
    // The rail starts below the status bar, which has the screens' background across the whole window.
    Row(modifier.fillMaxSize().mcBackground(McTheme.skin.screen)) {
        if (showRail) {
            McNavigationRail(
                items,
                selectedIndex,
                onSelect,
                windowInsets = tabInsets.only(WindowInsetsSides.Start + WindowInsetsSides.Bottom),
                modifier = Modifier.windowInsetsPadding(tabInsets.only(WindowInsetsSides.Top)),
            )
        }
        Column(Modifier.weight(1f)) {
            content(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    // A sliding screen starts or ends beyond the content's edges, over the rail.
                    .clipToBounds()
                    .consumeWindowInsets(tabInsets.only(navigationSide)),
            )
            if (!showRail) McNavigationBar(items, selectedIndex, onSelect)
        }
    }
}

/** The system bars and display cutouts, but not the keyboard, which covers a tab screen. */
private val tabInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)

/**
 * Keeps a tab screen's content clear of the system bars and display cutouts on [sides], except on
 * the side that the navigation bar or rail takes. Apply it after the screen's background, so the background
 * runs behind them.
 */
@Composable
internal fun Modifier.tabScreenInsetsPadding(
    sides: WindowInsetsSides = WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical,
): Modifier = windowInsetsPadding(tabInsets.only(sides))

/** A tab's entry in the bar or rail. */
@Composable
private fun navigationItem(tab: Tab): McNavigationItem =
    when (tab) {
        Tab.Items -> {
            McNavigationItem(stringResource(Res.string.tab_items), painterResource(Res.drawable.ic_grid_view))
        }

        Tab.Bookmarks -> {
            McNavigationItem(stringResource(Res.string.tab_bookmarks), painterResource(Res.drawable.ic_bookmark))
        }

        Tab.Settings -> {
            McNavigationItem(stringResource(Res.string.tab_settings), painterResource(Res.drawable.ic_build))
        }
    }

@WindowSizePreviews
@Composable
private fun TabsLayoutPreview() {
    AppTheme {
        TabsLayout(Tab.entries.map { navigationItem(it) }, selectedIndex = 0, onSelect = {}) {
            Box(it.mcBackground(McTheme.skin.screen))
        }
    }
}
