/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** What the Licenses screen shows. */
internal data class LicensesUiState(
    val libraries: List<LibraryEntry> = emptyList(),
    /** The library whose license texts are open; null while none is. */
    val opened: LibraryEntry? = null,
)

/** One library's row: its Maven [artifact], with the version if it's known. */
internal data class LibraryEntry(
    val id: String,
    val name: String,
    val artifact: String,
    val licenses: List<LicenseEntry>,
)

internal data class LicenseEntry(
    val name: String,
    /** The full license; null if the list only has its [url]. */
    val text: String?,
    val url: String?,
)

/** The Licenses screen, pushed onto the Settings tab's stack: the libraries the app is built with. */
internal class LicensesViewModel(
    /** Reads the bundled library list, sorted by name. */
    loadLibraries: suspend () -> Libs,
) : ViewModel() {
    private val openedId = MutableStateFlow<String?>(null)

    val state: StateFlow<LicensesUiState> =
        combine(flow { emit(loadLibraries().libraries.map(::entryOf)) }, openedId) { libraries, id ->
            LicensesUiState(libraries, opened = libraries.find { it.id == id })
        }.stateIn(viewModelScope, SharingStarted.Eagerly, LicensesUiState())

    /** Opens the license texts of the library with [id]. */
    fun open(id: String) {
        openedId.value = id
    }

    fun close() {
        openedId.value = null
    }
}

private fun entryOf(library: Library) =
    LibraryEntry(
        id = library.uniqueId,
        name = library.name,
        artifact = listOfNotNull(library.uniqueId, library.artifactVersion).joinToString(":"),
        licenses =
            library.licenses.map { license ->
                LicenseEntry(license.name, license.licenseContent?.takeIf { it.isNotBlank() }, license.url)
            },
    )
