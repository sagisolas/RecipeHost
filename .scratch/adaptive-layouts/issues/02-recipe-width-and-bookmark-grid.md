# Recipe image width and the bookmark grid

Status: done
Blocked by: —
Spec: ../spec.md

## What

- **Captured recipes:** `CapturedLayout` targets a fixed 280 dp width, limited to its cell, instead of 80% of the window width. `layoutScale` still rounds down to whole pixels. Remove `LAYOUT_WIDTH_FRACTION` and the `LocalWindowInfo` lookup.
- **Generic recipes:** `GenericLayout` is measured at unlimited width today, so its inputs never wrap and would run into the next cell. Drop the unbounded `wrapContentSize` and let the inputs wrap within the cell. Results wrap after three, so they leave the inputs room.
- **Bookmarks:** replace the `LazyColumn` with a `LazyVerticalGrid` using `GridCells.Adaptive` with a 300 dp minimum. Keep the 16 dp gap, now in both directions, and the current keys.

## Acceptance

- A captured recipe is at most 280 dp wide on every window, with even pixels. A layout too wide even for scale 1 is still drawn at 1, as today.
- A generic recipe with nine inputs wraps and stays inside its cell.
- Bookmarks show one column on a portrait phone and more as the width allows, newest first from left to right.
- `LayoutScaleTest` covers the 280 dp target and the cell limit.
