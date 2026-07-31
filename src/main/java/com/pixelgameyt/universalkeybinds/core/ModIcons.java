package com.pixelgameyt.universalkeybinds.core;

import com.mojang.blaze3d.platform.NativeImage;
import com.pixelgameyt.universalkeybinds.UniversalKeybinds;
import com.pixelgameyt.universalkeybinds.compat.Vc;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Loads mod icons (from each mod's fabric.mod.json) as GUI textures, cached. */
public final class ModIcons {
    public record IconTex(ResourceLocation rl, int w, int h) {}

    private static final Map<String, IconTex> CACHE = new HashMap<>();

    /** Returns the icon texture for a mod, or null when it has none. */
    public static IconTex get(String modId) {
        if (CACHE.containsKey(modId)) {
            return CACHE.get(modId);
        }
        IconTex rl = load(modId);
        CACHE.put(modId, rl);
        return rl;
    }

    private static IconTex load(String modId) {
        try {
            Optional<ModContainer> container = FabricLoader.getInstance().getModContainer(modId);
            if (container.isEmpty()) {
                return null;
            }
            Optional<String> iconPath = container.get().getMetadata().getIconPath(32);
            if (iconPath.isEmpty()) {
                return null;
            }
            Optional<Path> path = container.get().findPath(iconPath.get());
            if (path.isEmpty()) {
                return null;
            }
            try (InputStream in = Files.newInputStream(path.get())) {
                NativeImage img = NativeImage.read(in);
                ResourceLocation rl = Vc.id(UniversalKeybinds.MOD_ID,
                        "icons/" + modId.toLowerCase().replaceAll("[^a-z0-9_.-]", "_"));
                int w = img.getWidth();
                int h = img.getHeight();
                Vc.registerTex(rl, img);
                return new IconTex(rl, w, h);
            }
        } catch (Exception e) {
            UniversalKeybinds.LOGGER.debug("No usable icon for mod {}", modId, e);
            return null;
        }
    }
}
