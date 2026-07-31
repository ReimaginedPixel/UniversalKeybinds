package com.pixelgameyt.universalkeybinds.core;

import com.pixelgameyt.universalkeybinds.compat.Vc;
import net.minecraft.client.KeyMapping;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Conflict detection. Two bindings sharing a key in the SAME category is a hard
 * conflict (red) — both fire together. The same key across different categories
 * is a soft conflict (yellow) — possibly intentional, but worth checking.
 */
public final class Conflicts {
    public enum Level { NONE, SOFT, HARD }

    public record Info(Level level, List<KeyMapping> others) {}

    private final Map<KeyMapping, Info> byMapping = new HashMap<>();
    private final List<KeyMapping> conflicting = new ArrayList<>();

    public static Conflicts compute(KeyMapping[] all) {
        Conflicts c = new Conflicts();
        Map<String, List<KeyMapping>> byKey = new LinkedHashMap<>();
        for (KeyMapping km : all) {
            if (km.isUnbound()) {
                continue;
            }
            byKey.computeIfAbsent(km.saveString(), k -> new ArrayList<>()).add(km);
        }
        for (List<KeyMapping> group : byKey.values()) {
            if (group.size() < 2) {
                continue;
            }
            for (KeyMapping km : group) {
                Level level = Level.SOFT;
                List<KeyMapping> others = new ArrayList<>();
                for (KeyMapping other : group) {
                    if (other == km) {
                        continue;
                    }
                    others.add(other);
                    if (Vc.categoryKey(other).equals(Vc.categoryKey(km))) {
                        level = Level.HARD;
                    }
                }
                c.byMapping.put(km, new Info(level, others));
                c.conflicting.add(km);
            }
        }
        return c;
    }

    public Info get(KeyMapping km) {
        return byMapping.get(km);
    }

    public Level level(KeyMapping km) {
        Info i = byMapping.get(km);
        return i == null ? Level.NONE : i.level();
    }

    /** All conflicting mappings, in keybind registration order. */
    public List<KeyMapping> all() {
        return conflicting;
    }

    public int count() {
        return conflicting.size();
    }
}
