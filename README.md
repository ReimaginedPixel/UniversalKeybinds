# Universal Keybinds

> Your keybinds, everywhere. Save, export and import your Minecraft keybinds so you never
> set them up by hand again — across every install, instance and modpack.

A **client-side Fabric mod** for Minecraft **1.20 → 26.2** that replaces the vanilla
keybinds screen with something much better.

![icon](src/main/resources/assets/universalkeybinds/icon.png)

## ✨ Features

- **Export / Import profiles** — one JSON file with every keybind (vanilla *and* modded).
  Copy it to a new install, hit *Import*, done.
  - Binds from mods you don't have installed are **skipped safely** (and counted), never lost.
  - Default save location is your `.minecraft` folder — configurable, with a native folder picker.
- **Pixel-art key buttons** — keys render as hand-drawn keycap sprites (`A`–`Z`, `F1`–`F12`,
  arrows ↑ ↓ ← →, `SPACE`, `SHIFT`, `CNTRL`, mouse buttons, …). Left/right modifiers get
  `L-` / `R-` badges. Keys without a sprite fall back to clean text — no vanilla button texture.
- **Conflict detection** — colliding keys get a pixel-consistent outline:
  - 🟥 **red** = same key in the same category (both will fire)
  - 🟨 **yellow** = same key across different categories (maybe fine, worth a look)
  - A **⚠ banner** counts every conflict and *unbound* key; click it to scroll straight
    to each problem.
- **Mod sidebar** — every mod that adds keybinds gets an entry with **its own icon**;
  click to filter. Vanilla is listed first.
- **Search** — filter by key name, bound key, category or mod name, live.
- **· Fancy · category names**, **Δ markers** on keys changed from default,
  **hover tooltips everywhere** (hover *reset* to see exactly what key it will restore),
  and a **Reset All** button with a confirmation dialog.
- **ModMenu config screen** — toggle any of the above, set the export folder.

## 📦 Installation

1. Install the [Fabric Loader](https://fabricmc.net/use/).
2. Drop `universalkeybinds-<version>.jar` into your `mods` folder.
3. That's it — no dependencies. ([ModMenu](https://modrinth.com/mod/modmenu) optional, for the config screen.)

Works on **1.20 – 1.20.6**, **1.21 – 1.21.10** and **26.1 – 26.2** — pick the jar
matching your Minecraft version.

## 🛠 Building

```bash
# build one version
./gradlew build -Pmcver=1.21.1

# valid targets:
# 1.20.1  1.20.4  1.20.6  1.21.1  1.21.5  1.21.8  1.21.10  26.1.2  26.2
```

Jars land in `build/libs/`. The whole matrix:

```bash
for v in 1.20.1 1.20.4 1.20.6 1.21.1 1.21.5 1.21.8 1.21.10 26.1.2 26.2; do
  ./gradlew build -Pmcver=$v
done
```

The codebase is written against **Mojang mappings** with a tiny per-version compat layer in
`src/compat/` — that's how one source tree spans 1.20 → 26.2.

## 📄 Profile format

```json
{
  "format": 1,
  "exported": "2026-07-31",
  "binds": [
    { "id": "key.jump", "category": "key.categories.movement", "mod": "minecraft", "key": "key.keyboard.space" }
  ]
}
```

Plain JSON — diff it, sync it, put it in your dotfiles.

## License

[MIT](LICENSE) — do whatever you like, credit appreciated.
