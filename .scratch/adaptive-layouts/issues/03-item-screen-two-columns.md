# Item screen: Recipes and Uses side by side

Status: done
Blocked by: 01, 02
Spec: ../spec.md

## What

- `ItemViewModel` loads both directions at once. `ItemUiState` holds both section lists and the selected tab. Uses load once Recipes have arrived (each side is `null` until then), so a long list of Uses doesn't hold back Recipes.
- Paging, variant and bookmark actions take the `ItemTab` they act on, because both sides can be on screen and share type ids.
- `selectTab` only changes which side the tabs show; it no longer starts a load.
- Keep today's rule that a section never flashes with unresolved stacks, and keep one clock for cycling alternatives.
- `ItemScreen`: at expanded width or more, two equal columns headed "Recipes" and "Uses" (the tab titles) with no tab row; otherwise the tabs. Both use the same section list composable.
- Each side has its own scroll state, kept when switching tabs and when crossing the breakpoint.

## Acceptance

- `ItemViewModelTest` covers:
  - both sides load without selecting a tab;
  - the same type id on both sides pages, picks variants and bookmarks independently;
  - switching tabs keeps each side's positions.
- With two columns, an empty side shows "no recipes" and keeps its width.
- Narrowing the window returns to the tab that was selected before.
- Manual (user): open an Item with many Uses, such as `minecraft:stick`, on a phone. If opening is noticeably slower than before, raise the priority of `app-performance/02`.
