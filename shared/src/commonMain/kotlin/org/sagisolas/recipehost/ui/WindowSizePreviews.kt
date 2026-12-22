/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.ui

import androidx.compose.ui.tooling.preview.Preview

/** Previews a screen in the window sizes that the layouts tell apart. */
@Preview(name = "Phone", device = "spec:width=360dp,height=800dp,dpi=440")
@Preview(name = "Landscape phone", device = "spec:width=900dp,height=400dp,dpi=440")
@Preview(name = "Portrait tablet", device = "spec:width=800dp,height=1280dp,dpi=320")
@Preview(name = "Landscape tablet", device = "spec:width=1280dp,height=800dp,dpi=320")
internal annotation class WindowSizePreviews
