package com.pixelgameyt.universalkeybinds.core;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.pixelgameyt.universalkeybinds.UniversalKeybinds;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Self-contained translations for this mod's own strings. Mod lang files are
 * only served through the resource system when Fabric API's resource loader is
 * installed; this shim reads our bundled lang JSONs straight from the jar so
 * the mod stays dependency-free. Falls back to en_us, then to the raw key.
 */
public final class UKText {
    private static Map<String, String> table;
    private static String loadedLang;

    private UKText() {}

    public static MutableComponent tr(String key, Object... args) {
        ensure();
        String pattern = table.getOrDefault(key, key);
        if (args.length == 0) {
            return Component.literal(pattern);
        }
        StringBuilder out = new StringBuilder(pattern.length() + 16);
        int argIdx = 0;
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '%' && i + 1 < pattern.length() && pattern.charAt(i + 1) == 's') {
                out.append(argIdx < args.length ? stringify(args[argIdx++]) : "%s");
                i++;
            } else {
                out.append(c);
            }
        }
        return Component.literal(out.toString());
    }

    private static String stringify(Object arg) {
        return arg instanceof Component c ? c.getString() : String.valueOf(arg);
    }

    private static synchronized void ensure() {
        String selected = selectedLang();
        if (table != null && selected.equals(loadedLang)) {
            return;
        }
        Map<String, String> t = new HashMap<>();
        merge(t, "en_us");
        if (!"en_us".equals(selected)) {
            merge(t, selected);
        }
        table = t;
        loadedLang = selected;
    }

    private static String selectedLang() {
        try {
            return Minecraft.getInstance().getLanguageManager().getSelected().toLowerCase();
        } catch (Exception e) {
            return "en_us";
        }
    }

    private static void merge(Map<String, String> into, String lang) {
        String path = "/assets/universalkeybinds/lang/" + lang + ".json";
        try (InputStream in = UKText.class.getResourceAsStream(path)) {
            if (in == null) {
                return;
            }
            Map<String, String> raw = new Gson().fromJson(
                    new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<Map<String, String>>() {}.getType());
            if (raw != null) {
                into.putAll(raw);
            }
        } catch (Exception e) {
            UniversalKeybinds.LOGGER.warn("Could not read bundled lang {}", lang, e);
        }
    }
}
