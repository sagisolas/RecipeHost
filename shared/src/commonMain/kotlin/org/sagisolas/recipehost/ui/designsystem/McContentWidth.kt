/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.ui.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Modifier

/** Fills the width up to [McDimens.MaxContentWidth]; the parent places what's narrower than itself. */
internal fun Modifier.mcContentWidth(): Modifier = widthIn(max = McDimens.MaxContentWidth).fillMaxWidth()
