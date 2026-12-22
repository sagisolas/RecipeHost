/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.ui.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** A line between two things side by side, as tall as its parent. */
@Composable
internal fun McVerticalDivider(modifier: Modifier = Modifier) {
    Box(modifier.width(McDimens.TexturePixelSize).fillMaxHeight().mcBackground(McTheme.skin.divider))
}
