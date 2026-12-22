/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.sagisolas.recipehost.presentation.LibraryEntry
import org.sagisolas.recipehost.presentation.LicenseEntry
import org.sagisolas.recipehost.presentation.LicensesViewModel
import org.sagisolas.recipehost.shared.generated.resources.Res
import org.sagisolas.recipehost.shared.generated.resources.back
import org.sagisolas.recipehost.shared.generated.resources.close
import org.sagisolas.recipehost.shared.generated.resources.licenses_title
import org.sagisolas.recipehost.ui.AppTheme
import org.sagisolas.recipehost.ui.WindowSizePreviews
import org.sagisolas.recipehost.ui.designsystem.McButton
import org.sagisolas.recipehost.ui.designsystem.McDimens
import org.sagisolas.recipehost.ui.designsystem.McHeader
import org.sagisolas.recipehost.ui.designsystem.McPanel
import org.sagisolas.recipehost.ui.designsystem.McText
import org.sagisolas.recipehost.ui.designsystem.McTheme
import org.sagisolas.recipehost.ui.designsystem.mcBackground
import org.sagisolas.recipehost.ui.designsystem.mcContentWidth
import org.sagisolas.recipehost.ui.navigation.Navigator
import org.sagisolas.recipehost.ui.tabScreenInsetsPadding

/** Pushed onto the Settings tab's stack: the open source libraries, a tap on one shows its license. */
@Composable
internal fun LicensesScreen(
    viewModel: LicensesViewModel,
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LicensesContent(state.libraries, viewModel::open, onBack = navigator::pop, modifier)
    state.opened?.let { LicenseDialog(it, onClose = viewModel::close) }
}

@Composable
private fun LicensesContent(
    libraries: List<LibraryEntry>,
    onOpen: (id: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().mcBackground(McTheme.skin.screen).tabScreenInsetsPadding()) {
        McHeader(stringResource(Res.string.licenses_title), onBack, stringResource(Res.string.back))
        // No side padding or gaps here: each row pads itself inside its tap area, edge to edge.
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(libraries, key = { it.id }) { library ->
                LibraryRow(library, onClick = { onOpen(library.id) })
            }
        }
    }
}

/** The library's name, with its artifact and license names below. */
@Composable
private fun LibraryRow(
    library: LibraryEntry,
    onClick: () -> Unit,
) {
    Column(
        Modifier.mcContentWidth().clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val muted = McTheme.colors.textOnDarkMuted
        McText(library.name, color = McTheme.colors.textOnDark)
        McText(library.artifact, color = muted, style = McTheme.typography.small)
        McText(library.licenses.joinToString { it.name }, color = muted, style = McTheme.typography.small)
    }
}

/** The library's license texts, scrolling above a Close button; back and a tap outside close it too. */
@Composable
private fun LicenseDialog(
    library: LibraryEntry,
    onClose: () -> Unit,
) {
    Dialog(onDismissRequest = onClose) { LicensePanel(library, onClose) }
}

@Composable
private fun LicensePanel(
    library: LibraryEntry,
    onClose: () -> Unit,
) {
    McPanel(
        Modifier.widthIn(max = McDimens.MaxContentWidth).padding(vertical = 16.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            McText(library.name, style = McTheme.typography.title)
            Column(
                Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                library.licenses.forEach { LicenseText(it) }
            }
            McButton(stringResource(Res.string.close), onClick = onClose)
        }
    }
}

/** The license's text, or a link to it if the text isn't bundled. */
@Composable
private fun LicenseText(license: LicenseEntry) {
    val style = McTheme.typography.small
    if (license.text != null || license.url == null) {
        McText(license.text ?: license.name, style = style)
        return
    }
    val uriHandler = LocalUriHandler.current
    McText(
        license.name,
        modifier = Modifier.clickable { uriHandler.openUri(license.url) },
        style = style.copy(textDecoration = TextDecoration.Underline),
    )
}

private val sampleLibraries =
    LicenseEntry("Apache License 2.0", text = "Licensed under the Apache License. ".repeat(200), url = null)
        .let { license ->
            List(20) { LibraryEntry("$it", "Library $it", "org.example:library-$it:1.0", listOf(license)) }
        }

@WindowSizePreviews
@Composable
private fun LicensesPreview() {
    AppTheme { LicensesContent(sampleLibraries, onOpen = {}, onBack = {}) }
}

@WindowSizePreviews
@Composable
private fun LicensePanelPreview() {
    AppTheme {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LicensePanel(sampleLibraries.first(), onClose = {})
        }
    }
}
