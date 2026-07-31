package com.pixelgameyt.universalkeybinds.gui;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.blaze3d.platform.NativeImage;
import com.pixelgameyt.universalkeybinds.UniversalKeybinds;
import com.pixelgameyt.universalkeybinds.compat.Vc;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The pixel-art keycap atlas. Maps key names ("key.keyboard.left.shift") to
 * sprite sequences (badge + cap). Keys without a sprite fall back to plain text.
 */
public final class KeyAtlas {
    public static final int TEX_W = 256;
    public static final int TEX_H = 128;

    public record Sprite(int x, int y, int w, int h) {}

    private static Map<String, Sprite> sprites;
    private static ResourceLocation texture;

    private static void ensureLoaded() {
        if (sprites != null) {
            return;
        }
        sprites = new HashMap<>();
        // Register the atlas as a dynamic texture read straight from our jar.
        // Mod jars are only served through the resource system when Fabric API's
        // resource loader is installed; this path works with bare Fabric Loader.
        texture = Vc.id(UniversalKeybinds.MOD_ID, "keys_atlas");
        try (InputStream in = KeyAtlas.class.getResourceAsStream(
                "/assets/universalkeybinds/textures/gui/keys.png")) {
            Vc.registerTex(texture, NativeImage.read(in));
        } catch (Exception e) {
            UniversalKeybinds.LOGGER.error("Failed to load key atlas texture", e);
        }
        try (InputStream in = KeyAtlas.class.getResourceAsStream("/assets/universalkeybinds/keys.json")) {
            Map<String, List<Integer>> raw = new Gson().fromJson(
                    new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<Map<String, List<Integer>>>() {}.getType());
            for (Map.Entry<String, List<Integer>> e : raw.entrySet()) {
                List<Integer> r = e.getValue();
                sprites.put(e.getKey(), new Sprite(r.get(0), r.get(1), r.get(2), r.get(3)));
            }
        } catch (Exception e) {
            UniversalKeybinds.LOGGER.error("Failed to load key atlas", e);
        }
    }

    public static Sprite ui(String name) {
        ensureLoaded();
        return sprites.get(name);
    }

    /**
     * Resolve a key name (e.g. "key.keyboard.left.shift") to its sprite sequence,
     * or null when this key has no pixel-art cap (caller falls back to text).
     */
    public static List<Sprite> resolve(String keyName) {
        ensureLoaded();
        if (keyName == null) {
            return null;
        }
        String n;
        if (keyName.startsWith("key.mouse.")) {
            n = keyName.substring("key.mouse.".length());
            Sprite s = sprites.get("mouse." + n);
            return s == null ? null : List.of(s);
        }
        if (!keyName.startsWith("key.keyboard.")) {
            return null;
        }
        n = keyName.substring("key.keyboard.".length());

        // left/right modifier keys: badge + cap
        String badge = null;
        if (n.startsWith("left.")) {
            badge = "badge.l";
            n = n.substring(5);
        } else if (n.startsWith("right.")) {
            badge = "badge.r";
            n = n.substring(6);
        }

        String spriteName = switch (n) {
            case "caps.lock" -> "caps";
            case "grave.accent" -> "grave";
            case "equal" -> "equals";
            case "escape" -> "escape";
            default -> n;
        };
        if (spriteName.startsWith("keypad.")) {
            String kp = spriteName.substring(7);
            spriteName = kp.length() == 1 && Character.isDigit(kp.charAt(0)) ? kp : null;
        }
        if (spriteName == null) {
            return null;
        }
        Sprite cap = sprites.get(spriteName);
        if (cap == null) {
            return null;
        }
        if (badge != null) {
            Sprite b = sprites.get(badge);
            List<Sprite> seq = new ArrayList<>(2);
            if (b != null) {
                seq.add(b);
            }
            seq.add(cap);
            return seq;
        }
        return List.of(cap);
    }

    public static int width(List<Sprite> seq) {
        int w = 0;
        for (Sprite s : seq) {
            w += s.w();
        }
        return w + (seq.size() - 1);
    }

    public static int height(List<Sprite> seq) {
        int h = 0;
        for (Sprite s : seq) {
            h = Math.max(h, s.h());
        }
        return h;
    }

    /** Draw a sprite sequence left-aligned at x, vertically centered on cy. */
    public static void draw(GuiGraphics g, List<Sprite> seq, int x, int cy) {
        ensureLoaded();
        for (Sprite s : seq) {
            g_blit(g, s, x, cy - s.h() / 2);
            x += s.w() + 1;
        }
    }

    public static void drawSprite(GuiGraphics g, Sprite s, int x, int y) {
        ensureLoaded();
        g_blit(g, s, x, y);
    }

    private static void g_blit(GuiGraphics g, Sprite s, int x, int y) {
        Vc.blit(g, texture, x, y, s.x(), s.y(), s.w(), s.h(), TEX_W, TEX_H);
    }
}
