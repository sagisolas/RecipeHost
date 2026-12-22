/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import org.sagisolas.recipehost.presentation.LayoutSlotUi
import org.sagisolas.recipehost.presentation.RecipeLayoutUi
import org.sagisolas.recipehost.presentation.StackUi
import org.sagisolas.recipehost.ui.item.IconAtlasCache
import org.sagisolas.recipehost.ui.item.LayoutImageCache
import kotlin.io.encoding.Base64

private val stack = StackUi("sample:item", count = 4, item = null)

private val capturedLayout =
    RecipeLayoutUi.Captured(
        key = "sample",
        width = 118,
        height = 54,
        slots =
            List(9) { LayoutSlotUi(x = it % 3 * 18, y = it / 3 * 18, width = 18, height = 18, stack) } +
                LayoutSlotUi(x = 92, y = 14, width = 26, height = 26, stack),
    )

/** Recipes for previews: captured ones, and generic ones with few and with many stacks. */
internal val SampleRecipeLayouts: List<RecipeLayoutUi> =
    listOf(
        capturedLayout,
        RecipeLayoutUi.Generic(List(9) { stack }, listOf(stack)),
        RecipeLayoutUi.Generic(List(2) { stack }, listOf(stack)),
        capturedLayout,
        RecipeLayoutUi.Generic(List(9) { stack }, List(10) { stack }),
        RecipeLayoutUi.Generic(emptyList(), listOf(stack)),
    )

/** Holds no Icons, so every Item shows as missing. */
@Composable
internal fun rememberSampleIconAtlases(): IconAtlasCache {
    val scope = rememberCoroutineScope()
    return remember(scope) { IconAtlasCache(scope, load = { null }) }
}

@Composable
internal fun rememberSampleLayoutImages(): LayoutImageCache {
    val scope = rememberCoroutineScope()
    return remember(scope) { LayoutImageCache(scope, load = { SAMPLE_LAYOUT_PNG }) }
}

/** A drawn 3×3 crafting grid with its result slot. */
private val SAMPLE_LAYOUT_PNG: ByteArray =
    Base64.decode(
        "iVBORw0KGgoAAAANSUhEUgAAAHYAAAA2CAIAAACdnfoqAAAAo0lEQVR42u3asQ3AIAwEQLbKkOyVtRwGSINiUID73hJc4YKnXL/P" +
            "vXhKu0PtTETMnEKMGDFixIgRI0aMGDFixIgRI0aMeEhyXwoRvxPXpLTzI55CHP2ZObUDsdbDokCMGDFixIgRI0a8LPH3+yNGjNgu" +
            "tosRI0aMGDFirYfWQ+thUSBGfDpx5AWxD1eIESNGjBgxYsSIESNGjBgx4mOItR5D8wBUTlC/VLHxvwAAAABJRU5ErkJggg==",
    )
