# Universal Keybinds

> Your keybinds, everywhere. Save, export and import your Minecraft keybinds so you never
> set them up by hand again, across every install, instance and modpack.

A **client-side Fabric mod** for Minecraft **1.20 to 26.4.1** that replaces the vanilla
keybinds screen with something much better.

![icon](src/main/resources/assets/universalkeybinds/icon.png)

## Features

- **Export / Import profiles**: one JSON file with every keybind (vanilla *and* modded).
  Copy it to a new install, hit *Import*, done.
  - Binds from mods you don't have installed are **skipped safely** (and counted), never lost.
  - Default save location is your `.minecraft` folder. Configurable, with a native folder picker.
- **Pixel-art key buttons**: keys render as hand-drawn keycap sprites (`A`-`Z`, `F1`-`F12`,
  arrows, `SPACE`, `SHIFT`, `CNTRL`, mouse buttons and more). Left/right modifiers get
  `L-` / `R-` badges. Keys without a sprite fall back to clean text, with no vanilla button texture.
- **Conflict detection**: colliding keys get a pixel-consistent outline:
  - **red** = same key in the same category (both will fire)
  - **yellow** = same key across different categories (maybe fine, worth a look)
  - A **warning banner** counts every conflict and *unbound* key; click it to scroll straight
    to each problem.
- **Mod sidebar**: every mod that adds keybinds gets an entry with **its own icon**;
  click to filter. Vanilla is listed first.
- **Search**: filter by key name, bound key, category or mod name, live.
- **Fancy category names** (like "· Movement ·"), **change markers** on keys changed from
  default, **hover tooltips everywhere** (hover *reset* to see exactly what key it will
  restore), and a **Reset All** button with a confirmation dialog.
- **ModMenu config screen**: toggle any of the above, set the export folder.

## Installation

1. Install the [Fabric Loader](https://fabricmc.net/use/).
2. Install the [Fabric API](https://modrinth.com/mod/fabric-api) (required).
3. Drop `universalkeybinds-<version>.jar` into your `mods` folder. Done.

[ModMenu](https://modrinth.com/mod/modmenu) is optional; the settings screen is also
reachable from the gear button inside the keybinds screen.

Works on **1.20 to 1.20.6**, **1.21 to 1.21.11** and **26.1 to 26.4.1**. Pick the jar
matching your Minecraft version.

## Building

Gradle itself has to run on **Java 25**. The targets up to 1.21.11 are compiled with a Java 21
toolchain, so have both installed.

```bash
# build one version
./gradlew build -Pmcver=1.21.1

# valid targets:
# 1.20.1  1.20.4  1.20.6  1.21.1  1.21.5  1.21.8  1.21.10  26.1.2  26.2  26.3  26.4.1
```

Jars land in `build/libs/`. The whole matrix:

```bash
for v in 1.20.1 1.20.4 1.20.6 1.21.1 1.21.5 1.21.8 1.21.10 26.1.2 26.2 26.3 26.4.1; do
  ./gradlew build -Pmcver=$v
done
```

The codebase is written against **Mojang mappings** with a small per-version compat layer in
`src/compat/`. That is how one source tree spans 1.20 to 26.4.1.

### Testing in the real game

```bash
# play through the mod with the jar for 26.4.1, in Minecraft 26.4
./gradlew runClienttest -Pmcver=26.4.1 -Prunver=26.4
```

This starts the real game with the built jar, makes a new world, opens the keybinds screen through
the menus and tries search, sidebar, binding, conflicts, export, reset, import and settings. The
result and the screenshots land in `build/clienttest/<version>/`. `-Prunver` is optional and picks
the game version, `-Pdialogs` also opens the native file dialogs, `-Pprofile=<file>` also imports
that profile. The test is its own source set (`src/clienttest`) and never part of the jar.

## Profile format

```json
{
  "format": 1,
  "exported": "2026-07-31",
  "binds": [
    { "id": "key.jump", "category": "key.categories.movement", "mod": "minecraft", "key": "key.keyboard.space" }
  ]
}
```

Plain JSON: diff it, sync it, put it in your dotfiles.

## License

Dual licensed:

- **Code**: [MIT](LICENSE). Do whatever you like, credit appreciated.
- **Assets** (icon, keycap sprites and all pixel art): [CC BY 4.0](LICENSE-ASSETS).
  Free to use and adapt, but if you use them outside this project you **must credit
  ReimaginedPixel** and link back here. Suggested credit line:
  `Keycap pixel art by ReimaginedPixel (https://github.com/ReimaginedPixel/UniversalKeybinds)`.
  Playing with the mod or shipping it unmodified in a modpack needs no extra credit.
