# Adaptive layouts for large screens

Status: ready-for-agent

## Problem

The mobile app was laid out for portrait phones. On tablets, unfolded foldables and landscape windows the bottom bar wastes height, lists and settings stretch across the whole width, bookmarks use one column, and the Item screen shows only one of Recipes and Uses. Settings doesn't scroll, so a short window cuts it off.

## Principles

- Every layout decision comes from the window's or the container's size, never from the device type or orientation.
- Prefer components that adapt by themselves (`GridCells.Adaptive`, `widthIn(max)`) to conditional code. Only two places branch on a breakpoint: the navigation bar/rail and the Item screen's tabs/columns.
- The item grid already adapts; it stays as it is.

## Solution

| Area | Behaviour |
|---|---|
| Navigation | Rail on the left at window width ≥ 600 dp **and** height ≥ 480 dp; bottom bar otherwise |
| Bookmarks | Grid with as many equal columns of at least 300 dp as fit |
| Item screen | Recipes and Uses side by side at window width ≥ 840 dp, whatever the height; tabs otherwise |
| Settings, mod filter, mod versions, licenses | Content at most 600 dp wide, centred |
| Welcome | Steps in a grid with columns of at least 200 dp, at most 840 dp wide in total and centred: three across, or stacked on a portrait phone |
| Captured recipe images | Drawn 280 dp wide, whatever the `Recipe layout`'s own size |

## Decisions

1. **Breakpoints come from a library:** `org.jetbrains.compose.material3.adaptive:adaptive`, stable 1.3.0. It depends on Compose foundation and UI and on Jetpack `window`, not on `material3`. Use its `WindowSizeClass` and the standard medium and expanded lower bounds, not hand-written numbers.
2. **A landscape phone keeps the bottom bar**, because its height is below 480 dp.
3. **Rail look:** 80 dp wide, the bottom bar's items (icon over label) and textures, items starting at the top. It stays visible on pushed screens, as the bar does.
4. **Bookmark rows are aligned** (`LazyVerticalGrid`), not staggered: "newest first" stays readable, and removing a bookmark doesn't move cells between columns unpredictably.
5. **The Item screen splits at 840 dp, not 600 dp.** At 600 dp a column beside the rail is about 240 dp, and the bookmark button and pager take about 210 dp of it.
6. **Both columns keep their place.** Each has a plain heading and scrolls on its own. An empty one shows the existing "no recipes" text, so the layout doesn't jump between Items.
7. **The Item ViewModel always loads both sides** and knows nothing about the layout. Phones therefore also load Uses for every Item opened; `app-performance/02` reduces that cost and comes later.
8. **Recipe image width is 280 dp**, rounded down to a whole number of screen pixels per GUI pixel so the pixel art stays even, and limited to the cell. This replaces "80% of the window width".
9. **The three list screens stay full screens** on large windows. Dialogs would add a second navigation path.
10. **Only the rows are limited in width.** The list fills the window, so a drag in the side margins scrolls it. The header stays full width, with Back in the window's corner.
11. **Crossing a breakpoint while running** (folding, rotating, resizing split screen) keeps the back stacks, search text, selected Item tab, pager positions and scroll positions. The swap isn't animated.

## Out of scope

- List-detail panes, such as the grid beside an Item.
- Layouts around a foldable's hinge.
- Changes to the item grid and Scan progress.
- Paging recipe bodies (`app-performance/02`).

## Testing

- `ItemViewModelTest`: both sides load, and each pages, picks variants and bookmarks independently.
- `LayoutScaleTest`: the scale for the 280 dp target, limited by the cell.
- No Compose UI test framework is added. The user checks layouts on devices: portrait and landscape phone, tablet in both orientations, and a foldable or split screen crossing each breakpoint.

## Issues

1. Navigation rail (adds the adaptive library).
2. Recipe image width, wrapping generic recipes, bookmark grid.
3. Item screen in two columns (needs 01 and 02).
4. Maximum content width, scrolling Settings.
5. Welcome steps in an adaptive grid.
