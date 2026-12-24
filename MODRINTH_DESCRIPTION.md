# ⌨ Universal Keybinds

**Your keybinds, everywhere.** Stop re-doing your controls on every new install, instance
and modpack — export them once, import them anywhere.

---

## Why you want this

You know the drill: new modpack, new instance, new PC — and twenty minutes of clicking
through the keybinds screen *again*. Universal Keybinds ends that:

- **Export** all your keybinds (vanilla **and** modded) to one JSON profile.
- **Import** it in any other install. Binds for mods you don't have there are **skipped
  safely** — nothing breaks, nothing is lost, and you see exactly how many were skipped.
- Saves to your `.minecraft` folder by default; pick any folder you like with a real
  native file dialog.

## A keybinds screen that doesn't suck

- 🎨 **Pixel-art keycaps** — your binds show as hand-drawn key sprites (`A`–`Z`, `F1`–`F12`,
  ↑ ↓ ← →, `SPACE`, `SHIFT`, `CNTRL`, mouse buttons). Left/right modifiers get `L-`/`R-`
  badges. Unknown keys fall back to clean text — no vanilla button texture anywhere.
- 🟥🟨 **Conflict outlines** — red = same key, same category (both fire!), yellow = same key,
  different category. A **⚠ banner** counts problems (including keys you unbound) and
  **click-scrolls you straight to them**.
- 🧩 **Mod sidebar with icons** — every mod that registers keybinds gets its own entry and
  icon; click to filter to just that mod.
- 🔎 **Live search** — by action name, bound key, category or mod.
- **· Fancy · category headers**, **Δ** markers on anything changed from default,
  **tooltips on everything** — hover a reset button and it tells you the exact key it
  restores. **Reset All** asks before nuking your setup.
- ⚙ Fully configurable in **ModMenu** (every feature can be toggled).

## Compatibility

- **Client-side only.** Requires [Fabric API](https://modrinth.com/mod/fabric-api). ModMenu optional (settings are also reachable from the gear button in the keybinds screen).
- **Minecraft 1.20 to 26.4.1** on Fabric: download the file matching your game version.
- Handles modded keybinds automatically — nothing for mod authors to do.

## License

Code is **MIT**. The icon and all keycap pixel art are **CC BY 4.0**: free to use and
adapt, but you **must credit ReimaginedPixel** (with a link back to this project) if you
use them outside of Universal Keybinds. Playing the mod or including it in modpacks
needs no extra credit.

---

*Found a bug? Report it on the [issue tracker](https://github.com/ReimaginedPixel/UniversalKeybinds/issues).*
