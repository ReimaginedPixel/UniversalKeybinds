# Uploading Universal Keybinds to Modrinth — step by step

Everything you need is in this folder. Total time: ~10 minutes.

## 1. Create the project

1. Go to <https://modrinth.com> → log in → **＋ Create a project**.
2. Fill in:
   - **Name:** `Universal Keybinds`
   - **URL slug:** `universal-keybinds`
   - **Summary (short):** `Save, export & import your keybinds across every install — with pixel-art key buttons, conflict highlighting and per-mod categories.`
   - **Visibility:** start with *Draft*, publish when ready.
3. **Icon:** upload `icon.png` from this folder (your keycap icon).

## 2. Project settings

- **Description tab:** paste the contents of `DESCRIPTION.md` (it's Modrinth-flavored Markdown).
- **Links:** Source / Issues → your GitHub repo:
  `https://github.com/ReimaginedPixel/UniversalKeybinds`
- **License:** pick **Custom** and enter SPDX `MIT AND CC-BY-4.0` with a link to
  `https://github.com/ReimaginedPixel/UniversalKeybinds/blob/main/LICENSE`
  (code is MIT; the pixel-art assets are CC BY 4.0 and require credit to
  ReimaginedPixel when used outside the project). If you prefer a dropdown
  option, choose MIT; the description already spells out the asset terms.
- **Tags:** `Utility`, `Game Mechanics` (client-side). Set **Client-side: required**, **Server-side: unsupported**.

## 3. Upload versions (the jars)

Upload each jar from `jars/` as its **own version**. For every file:

| File (in `jars/`) | Version name | Game versions to tick | Loader |
|---|---|---|---|
| `universalkeybinds-1.0.2+mc1.20.1.jar` | 1.0.2 (1.20–1.20.2) | 1.20, 1.20.1, 1.20.2 | Fabric |
| `universalkeybinds-1.0.2+mc1.20.4.jar` | 1.0.2 (1.20.3–1.20.4) | 1.20.3, 1.20.4 | Fabric |
| `universalkeybinds-1.0.2+mc1.20.6.jar` | 1.0.2 (1.20.5–1.20.6) | 1.20.5, 1.20.6 | Fabric |
| `universalkeybinds-1.0.2+mc1.21.1.jar` | 1.0.2 (1.21–1.21.1) | 1.21, 1.21.1 | Fabric |
| `universalkeybinds-1.0.2+mc1.21.5.jar` | 1.0.2 (1.21.2–1.21.5) | 1.21.2, 1.21.3, 1.21.4, 1.21.5 | Fabric |
| `universalkeybinds-1.0.2+mc1.21.8.jar` | 1.0.2 (1.21.6–1.21.8) | 1.21.6, 1.21.7, 1.21.8 | Fabric |
| `universalkeybinds-1.0.2+mc1.21.10.jar` | 1.0.2 (1.21.9–1.21.11) | 1.21.9, 1.21.10, 1.21.11 | Fabric |
| `universalkeybinds-1.0.2+mc26.1.2.jar` | 1.0.2 (26.1.x) | 26.1, 26.1.1, 26.1.2 | Fabric |
| `universalkeybinds-1.0.2+mc26.2.jar` | 1.0.2 (26.2) | 26.2 | Fabric |
| `universalkeybinds-1.0.2+mc26.3.jar` | 1.0.2 (26.3) | 26.3 | Fabric |
| `universalkeybinds-1.0.2+mc26.4.1.jar` | 1.0.2 (26.4 to 26.4.1) | 26.4, 26.4.1 | Fabric |

For each version: **Channel:** Release · **Version number:** `1.0.2+mc<version>` (pre-filled from the jar) · **Changelog:** `Minecraft 26.3, 26.4 and 26.4.1. Mods show up under their own name in the sidebar again (1.20 to 1.21.8). Import no longer stops at a key your version does not know. Export and import messages are no longer hidden behind the buttons.`

> Tip: Modrinth reads `fabric.mod.json` from the jar and pre-fills most of this —
> double-check the game-version list matches the table.

## 4. Optional but recommended

- **Gallery:** add in-game screenshots of the keybinds screen (open Options → Controls → Key Binds with the mod installed, press F2).
- **Dependencies tab:** add **Fabric API** as *required* and **ModMenu** as *optional*.
- Publish 🎉

## Files in this folder

- `jars/`: the 11 release jars (one per Minecraft version range)
- `icon.png` — project icon
- `DESCRIPTION.md` — ready-to-paste project description
