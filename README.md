# Recipehost

Mobile app + companion Minecraft mod for offline recipe browsing. Download recipes once via QR code over LAN, then browse on mobile device. For any modpack!

## Features

### Search items from offline catalog
 <img src="docs/images/item_grid.png" alt="Item grid" width="250">

### Browse item's recipes and uses (including modded recipe types)

<img src="docs/images/recipes.jpg" alt="Recipes" width="250">

### Save chosen recipes for fast access

<img src="docs/images/bookmarks.jpg" alt="Bookmarks" width="250">

### Select from multiple mod versions saved in catalog

<img src="docs/images/multiple_mod_versions.jpg" alt="Multiple mod versions" width="250">

## Requirements

### Mod
The mod is client only.
- Minecraft 1.21.1
- Fabric Loader >= 0.15 + Fabric API OR neoforge 21.1
- Optional: EMI is required for full support of custom recipe types from mods.

### Mobile app
- Android 7.0
- iOS 16

## How it works

Mobile app connects to TCP listener inside Minecraft mod by using IP, port and addr encoded in QR code. On scan, mod collects all items, icons, recipes and recipe layouts. Then all collected data is incrementally saved to local database, to allow browsing recipes from multiple instances.

In order to support custom recipe types with its own gui, recipe layouts are captured as images with item slot positions. To capture such recipes, EMI is used, as it provides API to inspect its layout and inputs and has compatibility with JEI plugins.



## Development
Project is developed using AI agents. Conventional commits format is used. Issues and PRs are welcome.

### Structure

```
.
├── shared/          # the mobile app itself, shared between Android and iOS
├── androidApp/      # thin Android wrapper that hosts the shared app
├── iosApp/          # thin iOS wrapper (Xcode project)
├── protocol/        # protobuf messages the mod and the app exchange
├── mod/
│   ├── common/      # mod code that doesn't depend on a mod loader
│   ├── fabric/      # Fabric entrypoint and hooks
│   └── neoforge/    # NeoForge entrypoint and hooks
├── tools/probe/     # small CLI that pairs with the mod like the app does, handy for debugging
```

### Stack

#### App

| Technology | Usage |
|---|---|
| Kotlin Multiplatform | one codebase for Android and iOS |
| Compose Multiplatform | shared UI on both platforms |
| Navigation 3 | moving between screens |
| SQLDelight | the offline catalog in SQLite |
| Ktor sockets | the TCP connection to the mod |
| Wire | protobuf classes for the protocol |
| Google code scanner / AVFoundation | scanning the QR code on Android / iOS |

#### Mod

| Technology | Usage |
|---|---|
| Java | the mod itself |
| Architectury Loom | building Fabric and NeoForge versions from one codebase |
| Fabric API | loader hooks on Fabric |
| protobuf-javalite | protobuf classes for the protocol |
| EMI (optional) | reading modded recipe types and their layouts |

### Architecture

The mod and the app are two independent programs connected only by the protocol in `protocol/`.

**Mod.** When you open the pairing screen in game, the mod starts a TCP listener and shows a QR code with the machine's addresses, the port and a one-time token. Once the app connects and authenticates, the mod builds a snapshot of the game: it walks the item registry, renders item icons on the render thread and packs them into atlases, and collects recipes from vanilla and, if installed, from EMI. Recipe types with their own GUI are captured as a background image plus the positions of their slots, so the app can draw them without knowing anything about the mod that added them. The snapshot is streamed back to the app, and the listener shuts down as soon as the transfer completes or the player leaves the world.

Everything that touches a specific loader goes through a small `Platform` abstraction, so `mod/common` stays loader agnostic and the `fabric` and `neoforge` modules only wire up entrypoints and hooks.

**App.** The app follows MVVM with a layered layout inside `shared/`:

- `data` handles pairing, the socket transport, scanning and the SQLDelight catalog;
- `domain` holds the catalog and recipe models the rest of the app works with;
- `presentation` contains ViewModels, each exposing a single immutable UI state;
- `ui` contains the Compose screens and a Minecraft-styled design system.

`AppGraph` wires everything together and is created by each platform's `createAppGraph`, which the Android and iOS wrappers call. Each scan is merged into the catalog keyed by mod release, so data from several instances and modpacks lives side by side and browsing works entirely offline.

The reasoning behind the bigger decisions is recorded in [`docs/adr`](docs/adr).

### Building

Java 21 and Xcode 26.2 are required.

Android app:

```bash
./gradlew :androidApp:assembleDebug
```
```bash
./gradlew :androidApp:assembleRelease
```

iOS app:

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS' -derivedDataPath build/ios
```

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release -destination 'generic/platform=iOS' -derivedDataPath build/ios
```

Mod (fabric):
```bash
./gradlew :mod:fabric:assemble
```

Mod (neoforge):
```bash
./gradlew :mod:neoforge:assemble
```

### License
[MPL 2.0](LICENSE)

## Planned
- Visualize crafting tree down to raw materials
- Better support for modpacks without EMI
- Newer versions of MC
- Adaptive UI for larger screens

