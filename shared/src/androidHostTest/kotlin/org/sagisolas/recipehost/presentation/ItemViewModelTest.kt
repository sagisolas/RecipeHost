/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package org.sagisolas.recipehost.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.sagisolas.recipehost.domain.catalog.CatalogItem
import org.sagisolas.recipehost.domain.catalog.StackResolution
import org.sagisolas.recipehost.domain.recipes.CatalogRecipe
import org.sagisolas.recipehost.domain.recipes.DisplaySlot
import org.sagisolas.recipehost.domain.recipes.DisplayStack
import org.sagisolas.recipehost.domain.recipes.RecipeDirection
import org.sagisolas.recipehost.domain.recipes.RecipeDisplay
import org.sagisolas.recipehost.domain.recipes.RecipeGroup
import org.sagisolas.recipehost.domain.recipes.RecipeVariant
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ItemViewModelTest {
    private val recipes = MutableStateFlow<List<RecipeGroup>>(emptyList())
    private val uses = MutableStateFlow<List<RecipeGroup>>(emptyList())
    private val bookmarks = MutableStateFlow<Set<String>>(emptySet())

    /** The screen, showing the ViewModel's state. */
    private lateinit var collecting: Job

    /** Every id resolves to an Item named after its path, except those in [unknown]. */
    private val unknown = mutableSetOf<String>()

    @BeforeTest
    fun setMain() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(
        itemId: String = "minecraft:stick",
        uses: Flow<List<RecipeGroup>> = this@ItemViewModelTest.uses,
        resolveStacks: (List<String>) -> Flow<Map<String, StackResolution>> = { ids ->
            MutableStateFlow(ids.associateWith(::resolutionOf))
        },
    ): ItemViewModel {
        val viewModel =
            ItemViewModel(
                itemId = itemId,
                itemRecipes = { _, direction -> if (direction == RecipeDirection.Recipes) recipes else uses },
                resolveStacks = resolveStacks,
                bookmarkedIds = bookmarks,
                toggleRecipeBookmark = { id ->
                    bookmarks.value =
                        if (id in bookmarks.value) bookmarks.value - id else bookmarks.value + id
                },
            )
        // The state is shared while the screen collects it, as the UI does.
        collecting = backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    private fun resolutionOf(id: String): StackResolution =
        if (id in unknown) StackResolution.Unresolved(id) else StackResolution.Resolved(itemOf(id))

    @Test
    fun recipesShowOneSectionPerRecipeType() =
        runTest {
            recipes.value =
                listOf(
                    group(
                        "minecraft:crafting_shaped",
                        recipe("minecraft:stick"),
                        recipe("minecraft:stick_from_bamboo"),
                    ),
                    group("minecraft:stonecutting", recipe("minecraft:stick_from_stone")),
                )
            val viewModel = viewModel()

            val sections = viewModel.state.value.recipes!!
            assertEquals(listOf("minecraft:crafting_shaped", "minecraft:stonecutting"), sections.map { it.typeId })
            assertEquals(listOf(2, 1), sections.map { it.count })
            assertEquals(listOf(0, 0), sections.map { it.index })
        }

    @Test
    fun aSectionIsTitledWithItsTypesNameOrItsTypeIdWhenItHasNone() =
        runTest {
            recipes.value =
                listOf(
                    group("minecraft:crafting", recipe("minecraft:stick"), name = "Crafting"),
                    group("create:pressing", recipe("create:pressing/stick")),
                )
            val viewModel = viewModel()

            assertEquals(
                listOf("Crafting", "create:pressing"),
                viewModel.state.value.recipes!!
                    .map { it.title },
            )
        }

    @Test
    fun thePagerMovesWithinItsSectionOnly() =
        runTest {
            recipes.value =
                listOf(
                    group(
                        "minecraft:crafting_shaped",
                        recipe("minecraft:stick"),
                        recipe("minecraft:stick_from_bamboo"),
                    ),
                    group(
                        "minecraft:stonecutting",
                        recipe("minecraft:stick_from_stone"),
                        recipe("minecraft:stick_from_andesite"),
                    ),
                )
            val viewModel = viewModel()

            viewModel.next(ItemTab.Recipes, "minecraft:crafting_shaped")
            runCurrent()
            assertEquals(
                listOf("minecraft:stick_from_bamboo", "minecraft:stick_from_stone"),
                viewModel.state.value.recipes!!
                    .map { it.recipeId },
            )

            viewModel.next(ItemTab.Recipes, "minecraft:crafting_shaped")
            runCurrent()
            assertEquals(
                1,
                viewModel.state.value.recipes!!
                    .first()
                    .index,
                "the pager stops at the last recipe",
            )

            viewModel.previous(ItemTab.Recipes, "minecraft:crafting_shaped")
            runCurrent()
            assertEquals(
                "minecraft:stick",
                viewModel.state.value.recipes!!
                    .first()
                    .recipeId,
            )
        }

    @Test
    fun onlyARecipeWithSeveralBodiesOffersItsInstances() =
        runTest {
            recipes.value =
                listOf(
                    group(
                        "minecraft:crafting_shaped",
                        recipe(
                            "minecraft:stick",
                            listOf("Pack") to display(inputs = listOf(listOf("minecraft:bamboo"))),
                            listOf("Vanilla", "Other") to display(inputs = listOf(listOf("minecraft:oak_planks"))),
                        ),
                    ),
                    group("minecraft:stonecutting", recipe("minecraft:stick_from_stone")),
                )
            val viewModel = viewModel()

            val (crafting, stonecutting) = viewModel.state.value.recipes!!
            assertEquals(listOf(listOf("Pack"), listOf("Vanilla", "Other")), crafting.variants)
            assertEquals(0, crafting.selectedVariant, "the newest variant shows first")
            assertEquals(listOf("minecraft:bamboo"), crafting.inputIds)
            assertEquals(emptyList(), stonecutting.variants)
        }

    @Test
    fun switchingTheVariantShowsItsBody() =
        runTest {
            recipes.value =
                listOf(
                    group(
                        "minecraft:crafting_shaped",
                        recipe(
                            "minecraft:stick",
                            listOf("Pack") to display(inputs = listOf(listOf("minecraft:bamboo"))),
                            listOf("Vanilla") to display(inputs = listOf(listOf("minecraft:oak_planks"))),
                        ),
                    ),
                )
            val viewModel = viewModel()

            viewModel.selectVariant(ItemTab.Recipes, "minecraft:crafting_shaped", 1)
            runCurrent()

            val section =
                viewModel.state.value.recipes!!
                    .single()
            assertEquals(1, section.selectedVariant)
            assertEquals(listOf("minecraft:oak_planks"), section.inputIds)
        }

    @Test
    fun alternativesCycleEverySecondOnOneClock() =
        runTest {
            val planks = listOf("minecraft:oak_planks", "minecraft:spruce_planks", "minecraft:birch_planks")
            val logs = listOf("minecraft:oak_log", "minecraft:spruce_log")
            recipes.value =
                listOf(
                    group(
                        "minecraft:crafting_shaped",
                        recipe("minecraft:stick", listOf("ATM") to display(inputs = listOf(planks, logs))),
                    ),
                )
            val viewModel = viewModel()
            assertEquals(
                listOf("minecraft:oak_planks", "minecraft:oak_log"),
                viewModel.state.value.recipes!!
                    .single()
                    .inputIds,
            )

            advanceTimeBy(1_000)
            runCurrent()
            assertEquals(
                listOf("minecraft:spruce_planks", "minecraft:spruce_log"),
                viewModel.state.value.recipes!!
                    .single()
                    .inputIds,
            )

            advanceTimeBy(2_000)
            runCurrent()
            assertEquals(
                listOf("minecraft:oak_planks", "minecraft:spruce_log"),
                viewModel.state.value.recipes!!
                    .single()
                    .inputIds,
            )
        }

    @Test
    fun aCapturedRecipeShowsOneAlternativePerSlot() =
        runTest {
            val crafting =
                RecipeDisplay.Captured(
                    key = "minecraft:crafting",
                    width = 116,
                    height = 54,
                    slots =
                        listOf(
                            DisplaySlot(
                                x = 1,
                                y = 1,
                                width = 18,
                                height = 18,
                                stacks =
                                    listOf(
                                        DisplayStack("minecraft:oak_planks", 1),
                                        DisplayStack("minecraft:spruce_planks", 1),
                                    ),
                            ),
                            DisplaySlot(x = 19, y = 1, width = 18, height = 18, stacks = emptyList()),
                            DisplaySlot(
                                x = 94,
                                y = 18,
                                width = 26,
                                height = 26,
                                stacks = listOf(DisplayStack("minecraft:stick", 4)),
                            ),
                        ),
                    results = listOf(DisplayStack("minecraft:stick", 4)),
                )
            recipes.value =
                listOf(
                    group(
                        "minecraft:crafting_shaped",
                        CatalogRecipe(1, "minecraft:stick", listOf(RecipeVariant(crafting, listOf("ATM")))),
                    ),
                    group("minecraft:stonecutting", recipe("minecraft:stick_from_stone")),
                )
            val viewModel = viewModel()

            val (shaped, stonecutting) = viewModel.state.value.recipes!!
            assertEquals(
                RecipeLayoutUi.Captured(
                    key = "minecraft:crafting",
                    width = 116,
                    height = 54,
                    slots =
                        listOf(
                            LayoutSlotUi(
                                x = 1,
                                y = 1,
                                width = 18,
                                height = 18,
                                stack = StackUi("minecraft:oak_planks", 1, itemOf("minecraft:oak_planks")),
                            ),
                            LayoutSlotUi(x = 19, y = 1, width = 18, height = 18, stack = null),
                            LayoutSlotUi(
                                x = 94,
                                y = 18,
                                width = 26,
                                height = 26,
                                stack = StackUi("minecraft:stick", 4, itemOf("minecraft:stick")),
                            ),
                        ),
                ),
                shaped.layout,
            )
            assertIs<RecipeLayoutUi.Generic>(stonecutting.layout, "a recipe without a stored layout stays generic")

            advanceTimeBy(1_000)
            runCurrent()
            val firstSlot =
                (
                    viewModel.state.value.recipes!!
                        .first()
                        .layout as RecipeLayoutUi.Captured
                ).slots.first()
            assertEquals("minecraft:spruce_planks", firstSlot.stack?.itemId, "alternatives cycle on the same clock")
        }

    @Test
    fun stacksShowTheirItemOrJustTheirIdWhenUnresolved() =
        runTest {
            unknown += "gadgets:widget"
            recipes.value =
                listOf(
                    group(
                        "minecraft:crafting_shaped",
                        recipe(
                            "minecraft:stick",
                            listOf("ATM") to
                                display(
                                    inputs = listOf(listOf("gadgets:widget"), emptyList()),
                                    results = listOf("minecraft:stick" to 1),
                                ),
                        ),
                    ),
                )
            val viewModel = viewModel()

            val layout =
                viewModel.state.value.recipes!!
                    .single()
                    .layout as RecipeLayoutUi.Generic
            assertEquals(listOf(StackUi("gadgets:widget", count = 1, item = null), null), layout.inputs)
            assertEquals(
                listOf(StackUi("minecraft:stick", count = 1, item = itemOf("minecraft:stick"))),
                layout.results,
            )
        }

    @Test
    fun theHeaderShowsTheItem() =
        runTest {
            unknown += "gadgets:widget"

            assertEquals(
                StackUi("minecraft:stick", count = 1, item = itemOf("minecraft:stick")),
                viewModel("minecraft:stick").state.value.header,
            )
            assertEquals(
                StackUi("gadgets:widget", count = 1, item = null),
                viewModel("gadgets:widget").state.value.header,
            )
        }

    @Test
    fun recipesAndUsesShowTogetherWhateverTabIsSelected() =
        runTest {
            recipes.value = listOf(group("minecraft:crafting_shaped", recipe("minecraft:stick")))
            uses.value = listOf(group("minecraft:crafting_shaped", recipe("minecraft:torch")))
            val viewModel = viewModel()

            for (tab in ItemTab.entries) {
                viewModel.selectTab(tab)
                runCurrent()

                val state = viewModel.state.value
                assertEquals(tab, state.tab)
                assertEquals(listOf("minecraft:stick"), state.recipes?.map { it.recipeId })
                assertEquals(listOf("minecraft:torch"), state.uses?.map { it.recipeId })
            }
        }

    @Test
    fun recipesShowWhileUsesAreStillLoading() =
        runTest {
            recipes.value = listOf(group("minecraft:crafting_shaped", recipe("minecraft:stick")))
            val viewModel = viewModel(uses = MutableSharedFlow())

            val state = viewModel.state.value
            assertEquals(listOf("minecraft:stick"), state.recipes?.map { it.recipeId })
            assertNull(state.uses)
        }

    @Test
    fun usesStartLoadingOnlyOnceRecipesShow() =
        runTest {
            val resolved = MutableSharedFlow<Map<String, StackResolution>>()
            recipes.value = listOf(group(CRAFTING, recipe("minecraft:stick")))
            var usesLoading = false
            val viewModel =
                viewModel(
                    uses = uses.onStart { usesLoading = true },
                    resolveStacks = { ids -> if (ids.size == 1) flowOf(emptyMap()) else resolved },
                )
            assertEquals(false, usesLoading, "the recipes' Items are still being looked up")

            resolved.emit(emptyMap())
            runCurrent()

            assertEquals(
                listOf("minecraft:stick"),
                viewModel.state.value.recipes
                    ?.map { it.recipeId },
            )
            assertEquals(true, usesLoading)
        }

    @Test
    fun theSameTypeMovesIndependentlyInRecipesAndUses() =
        runTest {
            val variants =
                arrayOf(
                    listOf("Pack") to display(inputs = listOf(listOf("minecraft:bamboo"))),
                    listOf("Vanilla") to display(inputs = listOf(listOf("minecraft:oak_planks"))),
                )
            recipes.value =
                listOf(group(CRAFTING, recipe("minecraft:stick"), recipe("minecraft:stick_from_bamboo", *variants)))
            uses.value = listOf(group(CRAFTING, recipe("minecraft:torch", *variants), recipe("minecraft:ladder")))
            val viewModel = viewModel()

            viewModel.next(ItemTab.Recipes, CRAFTING)
            viewModel.selectVariant(ItemTab.Uses, CRAFTING, 1)
            runCurrent()
            viewModel.toggleBookmark(ItemTab.Uses, CRAFTING)
            runCurrent()

            val recipe =
                viewModel.state.value.recipes!!
                    .single()
            val use =
                viewModel.state.value.uses!!
                    .single()
            assertEquals("minecraft:stick_from_bamboo", recipe.recipeId)
            assertEquals(0, recipe.selectedVariant)
            assertEquals(false, recipe.bookmarked)
            assertEquals("minecraft:torch", use.recipeId)
            assertEquals(1, use.selectedVariant)
            assertEquals(true, use.bookmarked)
        }

    @Test
    fun aScreenShownAgainKeepsItsSectionsWhileTheyReload() =
        runTest {
            recipes.value = listOf(group(CRAFTING, recipe("minecraft:stick")))
            val viewModel = viewModel()
            collecting.cancel()
            advanceTimeBy(60_000)

            val seen = mutableListOf<ItemUiState>()
            backgroundScope.launch { viewModel.state.toList(seen) }
            runCurrent()

            assertTrue(seen.all { it.recipes != null }, "a reload must not blank the screen")
        }

    @Test
    fun aSectionIsBookmarkedWhenTheRecipeItShowsIs() =
        runTest {
            recipes.value =
                listOf(
                    group(
                        "minecraft:crafting_shaped",
                        recipe("minecraft:stick"),
                        recipe("minecraft:stick_from_bamboo"),
                    ),
                )
            bookmarks.value = setOf("minecraft:stick_from_bamboo")
            val viewModel = viewModel()
            assertEquals(
                false,
                viewModel.state.value.recipes!!
                    .single()
                    .bookmarked,
            )

            viewModel.next(ItemTab.Recipes, "minecraft:crafting_shaped")
            runCurrent()

            assertEquals(
                true,
                viewModel.state.value.recipes!!
                    .single()
                    .bookmarked,
                "the flag follows the pager",
            )
        }

    @Test
    fun togglingABookmarkBookmarksTheRecipeTheSectionShows() =
        runTest {
            recipes.value =
                listOf(
                    group(
                        "minecraft:crafting_shaped",
                        recipe("minecraft:stick"),
                        recipe("minecraft:stick_from_bamboo"),
                    ),
                )
            val viewModel = viewModel()
            viewModel.next(ItemTab.Recipes, "minecraft:crafting_shaped")
            runCurrent()

            viewModel.toggleBookmark(ItemTab.Recipes, "minecraft:crafting_shaped")
            runCurrent()
            assertEquals(setOf("minecraft:stick_from_bamboo"), bookmarks.value)
            assertEquals(
                true,
                viewModel.state.value.recipes!!
                    .single()
                    .bookmarked,
            )

            viewModel.toggleBookmark(ItemTab.Recipes, "minecraft:crafting_shaped")
            runCurrent()
            assertEquals(emptySet(), bookmarks.value)
        }
}

private const val CRAFTING = "minecraft:crafting_shaped"

/** The stacks the section's generic layout shows in its input slots now. */
private val RecipeSectionUi.inputIds get() = (layout as RecipeLayoutUi.Generic).inputs.map { it?.itemId }

private fun itemOf(id: String) =
    CatalogItem(releaseId = 1, itemId = id, displayName = id.substringAfter(':'), icon = null)

private fun group(
    typeId: String,
    vararg recipes: CatalogRecipe,
    name: String? = null,
) = RecipeGroup(typeId, name, recipes.toList())

/** A recipe with one variant per entry of [variants]: its Instance names and how it is drawn. */
private fun recipe(
    id: String,
    vararg variants: Pair<List<String>, RecipeDisplay> = arrayOf(listOf("ATM") to display()),
) = CatalogRecipe(
    releaseId = 1,
    recipeId = id,
    variants = variants.map { (names, display) -> RecipeVariant(display, names) },
)

/** A generic display taking one stack per input slot (alternatives within a slot) and making [results]. */
private fun display(
    inputs: List<List<String>> = listOf(listOf("minecraft:oak_planks")),
    results: List<Pair<String, Int>> = listOf("minecraft:stick" to 4),
) = RecipeDisplay.Generic(
    inputs = inputs.map { alternatives -> alternatives.map { DisplayStack(it, 1) } },
    results = results.map { (item, count) -> DisplayStack(item, count) },
)
