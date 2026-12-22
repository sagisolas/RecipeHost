# Navigation rail on large windows

Status: done
Blocked by: —
Spec: ../spec.md

## What

- Add `org.jetbrains.compose.material3.adaptive:adaptive` 1.3.0 to the version catalog and `:shared`'s `commonMain`. Run `./gradlew :shared:exportLibraryDefinitions` and include the result.
- Add an `McNavigationRail` design-system component: at least 80 dp wide (wider if a large font needs it), items starting at the top, with the bottom bar's items and textures. Share the item composable with `McBottomBar` rather than copying it; keep both in one file, since they are one component family.
- `RootScaffold` shows the rail on the left at medium width **and** medium height or more, the bottom bar otherwise.
- Insets: the bar or rail pads its own background over the system insets on its side, and `RootScaffold` consumes those for the content. `tabScreenInsetsPadding` then covers what is left, including the bottom edge beside a rail, so screens don't need to know which one is shown. The keyboard must affect the content as it does today.
- Switching between bar and rail must not recreate the `NavDisplay`, so screens keep their state.
- Pushed screens slide under the rail, not over it.
- Update comments that say "bottom bar" where they now mean either one.

## Acceptance

- The rail shows on a tablet in both orientations; a phone keeps the bottom bar in both.
- Tapping the selected tab still pops it to its root, and Back works as before.
- Folding or resizing across the breakpoint keeps the back stack, search text and scroll position.
- No content sits under the status bar, a display cutout or the system navigation bar.
- `NavigatorTest` passes unchanged.
