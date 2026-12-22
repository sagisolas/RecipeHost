/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.presentation

import com.mikepenz.aboutlibraries.Libs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class LicensesViewModelTest {
    @BeforeTest
    fun setMain() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun `lists the libraries with their licenses`() =
        runTest {
            val viewModel = LicensesViewModel { libsOf(LIBRARIES) }
            runCurrent()

            assertEquals(
                listOf(
                    LibraryEntry("b:font", "Font", "b:font", listOf(LicenseEntry("OFL", null, "https://ofl"))),
                    LibraryEntry("a:okio", "Okio", "a:okio:3.0", listOf(LicenseEntry("MIT", "Text", "https://mit"))),
                ),
                viewModel.state.value.libraries,
            )
        }

    @Test
    fun `opens a library's license and closes it`() =
        runTest {
            val viewModel = LicensesViewModel { libsOf(LIBRARIES) }
            runCurrent()

            viewModel.open("a:okio")
            runCurrent()
            assertEquals(
                "Okio",
                viewModel.state.value.opened
                    ?.name,
            )

            viewModel.close()
            runCurrent()
            assertNull(viewModel.state.value.opened)
        }

    @Test
    fun `every bundled library has a license with its text`() =
        runTest {
            val bundled = File("src/commonMain/composeResources/files/aboutlibraries.json").readText()
            val viewModel = LicensesViewModel { libsOf(bundled) }
            runCurrent()

            val libraries = viewModel.state.value.libraries
            assertEquals(true, libraries.isNotEmpty())
            assertEquals(
                emptyList(),
                libraries.filter { it.licenses.isEmpty() || it.licenses.any { license -> license.text == null } },
            )
        }
}

private fun libsOf(json: String) = Libs.Builder().withJson(json).build()

private val LIBRARIES =
    """
    {
      "libraries": [
        {"uniqueId": "a:okio", "artifactVersion": "3.0", "name": "Okio", "licenses": ["mit"]},
        {"uniqueId": "b:font", "name": "Font", "licenses": ["ofl"]}
      ],
      "licenses": {
        "mit": {"name": "MIT", "url": "https://mit", "content": "Text", "hash": "mit"},
        "ofl": {"name": "OFL", "url": "https://ofl", "hash": "ofl"}
      }
    }
    """.trimIndent()
