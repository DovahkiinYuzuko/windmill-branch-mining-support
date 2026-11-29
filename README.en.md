# <img src="./assets/icon.png" width="48" align="absmiddle" alt="WBMS icon"> Windmill Branch Mining Support

[日本語](./README.md) | English

A client-side Fabric mod that renders visual guides for windmill-style branch mining around a chosen origin point.  
Designed for both beginners learning the windmill pattern and experienced players who want to track their position and progress at a glance

![screenshot](./assets/screenshot1.png)

## Table of Contents

- [Supported Versions & Mod Loader](#supported-versions--mod-loader)
- [Features](#features)
- [Installation](#installation)
- [Commands](#commands)
- [Notes & Limitations](#notes--limitations)
- [For Developers](#for-developers)
- [LICENSE](#license)

## Supported Versions & Mod Loader

Mod Loader: **Fabric**

### Supported Minecraft Versions

- 1.20.1
- 26.3

## Features

1. Renders a 3D visual guide for windmill-style branch mining.
2. Displays a HUD showing the remaining blocks to the next corner.
3. Shows the lap number at each corner.

Works in any dimension (including the Nether, End, and modded dimensions).

Supports internationalization (i18n) out of the box ([available language files for 26.3](./26.3/src/main/resources/assets/wbms/lang/)).

## Installation

Required dependencies:

- **Fabric API**
- **Fabric Language Kotlin**

1. Download the `.jar` file matching your Minecraft version from [Releases](https://github.com/DovahkiinYuzuko/windmill-branch-mining-support/releases).
2. Place it into the `mods` folder of your Minecraft profile or instance.

> [!NOTE]
> Make sure the required dependency mods are also installed.

## Commands

| Command | Description |
| --- | --- |
| `/wbms add <name> [spacing] [direction] [rotation]` | Registers your current block position as an origin. Defaults: spacing `3`, facing direction, clockwise (`cw`). Existing names cannot be overwritten. |
| `/wbms addat <name> <x> <y> <z> [spacing] [direction] [rotation]` | Registers an origin at the specified coordinates. Directions: `north`/`east`/`south`/`west`. Rotation: `cw` (clockwise) / `ccw` (counter-clockwise). |
| `/wbms toggle <name>` | Toggles guide visibility (ON / OFF) for the specified origin. |
| `/wbms remove <name>` | Deletes the specified origin. |
| `/wbms list` | Lists all registered origins (`*` marks origins in your current dimension). |
| `/wbms hud <position>` | Changes the HUD position (`top_left` / `top_right` / `bottom_left` / `bottom_right` / `above_hotbar` / `off`). |
| `/wbms help` | Displays the command list. |

## Notes & Limitations

## Notes & Limitations

| Limitation | Why it is designed this way | Workaround |
| --- | --- | --- |
| **Existing origin IDs cannot be overwritten**<br>(Unique across all dimensions, case-sensitive) | Prevents accidentally overwriting and losing an existing mining origin when reusing a common name like `main` in another dimension or base. | Remove the old origin first with `/wbms remove <name>` before registering it again. Use prefixes such as `ow_main` or `nether_1` to organize multiple bases. |
| **Renaming a world folder or changing a server address creates a separate save file**<br>(Stored per world/server under `.minecraft/config/wbms/`) | Keeps the mod 100% client-side with zero server-side installation or custom network packets by relying only on identifiers available to the client. | If your world folder name or server address changes, rename or copy the corresponding JSON file in `.minecraft/config/wbms/` to carry over your origins. |
| **Appearance may vary when using shader mods (e.g., Iris)** | Uses vanilla rendering paths without custom shaders to prioritize lightweight performance and cross-version maintainability. | Switch shader packs or temporarily disable shaders while mining if the guide is hard to see (the distance HUD is unaffected by shaders). |

## For Developers

<details>
<summery>Details</summery>

### Local Testing

Run inside a version directory (`26.3` or `1.20.1`):

```bash
./gradlew runClient

```

Local build check:

```bash
./gradlew build

```

### Releasing

Pushing a `v*` tag triggers GitHub Actions to build and publish a GitHub Release automatically.

Examples:

```bash
# Build & release both 26.3 and 1.20.1
git tag v1.0.0
git push origin v1.0.0

# Build & release 26.3 only
git tag v1.0.1+26.3
git push origin v1.0.1+26.3

# Build & release 1.20.1 only
git tag v1.0.1+1.20.1
git push origin v1.20.1+1.20.1

```

### Adding Translations

Each version directory contains `./<version>/src/main/resources/assets/wbms/lang/`.

Use `en_us.json` as the reference file when adding a new locale.

</details>

## Reference

The mining pattern in this mod follows the Windmill-type Branch Mining method popularized by てりぃ (Tery).
- [Windmill-type Branch Mining Guide (Niconico, Japanese)](https://www.nicovideo.jp/watch/sm20956019)

## LICENSE

[MIT](./LICENSE)
