/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost

import androidx.activity.ComponentActivity
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.sagisolas.recipehost.data.catalog.CatalogDatabase
import org.sagisolas.recipehost.platform.GmsQrScanner
import org.sagisolas.recipehost.platform.RuntimeLocalNetworkAccess
import org.sagisolas.recipehost.platform.WindowScreenWake

private const val CATALOG_DB = "catalog.db"

/**
 * The Android half of the composition root: builds the [AppGraph] with the Android platform
 * collaborators. Must be called during [activity]'s `onCreate`: the local network permission
 * launcher has to be registered before the activity starts.
 */
fun createAppGraph(activity: ComponentActivity): AppGraph =
    AppGraph(
        driver = AndroidSqliteDriver(CatalogDatabase.Schema, activity.applicationContext, CATALOG_DB),
        qrScanner = GmsQrScanner(activity),
        localNetwork = RuntimeLocalNetworkAccess(activity),
        screenWake = WindowScreenWake(activity),
    )
