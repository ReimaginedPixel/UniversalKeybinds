package com.pixelgameyt.universalkeybinds.core;

import com.pixelgameyt.universalkeybinds.compat.Vc;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.KeyMapping;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Groups keybind categories by the mod that (most likely) registered them.
 * Vanilla categories are well known; modded ones are matched by looking for a
 * loaded mod id inside the category translation key.
 */
public final class ModGroups {

    public static final class Group {
        public final String modId;
        public final String displayName;
        public final List<String> categories = new ArrayList<>();

        Group(String modId, String displayName) {
            this.modId = modId;
            this.displayName = displayName;
        }
    }

    /** category key -> owning mod id */
    public static String modForCategory(String categoryKey) {
        String lc = categoryKey.toLowerCase(Locale.ROOT);
        if (lc.startsWith("key.categories.") || lc.startsWith("minecraft:")) {
            return "minecraft";
        }
        List<ModContainer> mods = new ArrayList<>(FabricLoader.getInstance().getAllMods());
        // longest ids first so "sodium-extra" wins over "sodium"
        mods.sort(Comparator.comparingInt((ModContainer m) -> m.getMetadata().getId().length()).reversed());
        String tokens = lc.replace(':', '.');
        for (ModContainer m : mods) {
            String id = m.getMetadata().getId().toLowerCase(Locale.ROOT);
            if (id.equals("minecraft") || id.equals("java") || id.length() < 3) {
                continue;
            }
            if (tokens.contains(id) || tokens.contains(id.replace("-", "_")) || tokens.contains(id.replace("_", ""))) {
                return m.getMetadata().getId();
            }
        }
        return "minecraft".equals(lc) ? "minecraft" : "?other";
    }

    public static String displayName(String modId) {
        if ("?other".equals(modId)) {
            return "Other";
        }
        return FabricLoader.getInstance().getModContainer(modId)
                .map(c -> c.getMetadata().getName())
                .orElse(modId);
    }

    /** Ordered groups: minecraft first, then mods alphabetically, then Other. */
    public static List<Group> build(KeyMapping[] all) {
        Map<String, Group> groups = new LinkedHashMap<>();
        Map<String, String> categoryOwner = new LinkedHashMap<>();
        for (KeyMapping km : all) {
            String cat = Vc.categoryKey(km);
            categoryOwner.computeIfAbsent(cat, ModGroups::modForCategory);
        }
        for (Map.Entry<String, String> e : categoryOwner.entrySet()) {
            Group group = groups.computeIfAbsent(e.getValue(), id -> new Group(id, displayName(id)));
            group.categories.add(e.getKey());
        }
        List<Group> out = new ArrayList<>(groups.values());
        out.sort(Comparator
                .comparing((Group g) -> !"minecraft".equals(g.modId))
                .thenComparing(g -> "?other".equals(g.modId))
                .thenComparing(g -> g.displayName, String.CASE_INSENSITIVE_ORDER));
        return out;
    }
}
