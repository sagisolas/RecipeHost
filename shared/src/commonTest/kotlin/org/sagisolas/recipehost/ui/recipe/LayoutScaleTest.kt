/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.ui.recipe

import androidx.compose.ui.unit.IntRect
import kotlin.test.Test
import kotlin.test.assertEquals

class LayoutScaleTest {
    @Test
    fun theLargestWholeScaleThatFitsTheTargetIsChosen() {
        assertEquals(6, layoutScale(targetWidthPx = 1080, availableWidthPx = 2000, layoutWidth = 176))
        assertEquals(6, layoutScale(1056, availableWidthPx = 2000, layoutWidth = 176), "6 × 176 = 1056 fits exactly")
        assertEquals(5, layoutScale(targetWidthPx = 1055, availableWidthPx = 2000, layoutWidth = 176))
        assertEquals(1, layoutScale(targetWidthPx = 176, availableWidthPx = 2000, layoutWidth = 176))
    }

    @Test
    fun aCellNarrowerThanTheTargetLimitsTheScale() {
        assertEquals(3, layoutScale(targetWidthPx = 1080, availableWidthPx = 600, layoutWidth = 176))
    }

    @Test
    fun aLayoutWiderThanTheCellIsStillDrawnAtScaleOne() {
        assertEquals(1, layoutScale(targetWidthPx = 1080, availableWidthPx = 100, layoutWidth = 176))
    }

    @Test
    fun slotRectanglesScaleWithTheImage() {
        assertEquals(
            IntRect(left = 2, top = 4, right = 38, bottom = 40),
            scaledRect(x = 1, y = 2, width = 18, height = 18, scale = 2),
        )
        assertEquals(
            IntRect(left = 300, top = 102, right = 408, bottom = 210),
            scaledRect(x = 50, y = 17, width = 18, height = 18, scale = 6),
        )
    }
}
