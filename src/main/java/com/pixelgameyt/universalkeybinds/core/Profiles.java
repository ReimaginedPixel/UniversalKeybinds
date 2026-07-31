package com.pixelgameyt.universalkeybinds.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import com.pixelgameyt.universalkeybinds.UKConfig;
import com.pixelgameyt.universalkeybinds.UniversalKeybinds;
import com.pixelgameyt.universalkeybinds.compat.Vc;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Keybind profile export/import. Profiles are plain JSON so they survive any
 * Minecraft or mod update. On import, binds for mods that are not installed in
 * this instance are skipped (and counted), never lost from the file.
 */
public final class Profiles {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final int FORMAT = 1;

    public record ImportResult(int applied, int skipped, String error) {}
    public record ExportResult(int count, String path, String error) {}

    public static JsonObject buildProfile(Minecraft mc) {
        JsonObject root = new JsonObject();
        root.addProperty("format", FORMAT);
        root.addProperty("mod", UniversalKeybinds.MOD_ID);
        root.addProperty("exported", LocalDate.now().toString());
        JsonArray binds = new JsonArray();
        for (KeyMapping km : mc.options.keyMappings) {
            JsonObject b = new JsonObject();
            b.addProperty("id", km.getName());
            b.addProperty("category", Vc.categoryKey(km));
            b.addProperty("mod", ModGroups.modForCategory(Vc.categoryKey(km)));
            b.addProperty("key", km.saveString());
            binds.add(b);
        }
        root.add("binds", binds);
        return root;
    }

    public static ExportResult exportTo(Minecraft mc, Path file) {
        try {
            JsonObject profile = buildProfile(mc);
            Files.writeString(file, GSON.toJson(profile));
            return new ExportResult(profile.getAsJsonArray("binds").size(), file.toString(), null);
        } catch (Exception e) {
            UniversalKeybinds.LOGGER.error("Export failed", e);
            return new ExportResult(0, null, e.getMessage());
        }
    }

    public static ImportResult importFrom(Minecraft mc, Path file) {
        try {
            JsonObject root = GSON.fromJson(Files.readString(file), JsonObject.class);
            JsonArray binds = root.getAsJsonArray("binds");
            Map<String, KeyMapping> byName = new HashMap<>();
            for (KeyMapping km : mc.options.keyMappings) {
                byName.put(km.getName(), km);
            }
            int applied = 0;
            int skipped = 0;
            for (JsonElement el : binds) {
                JsonObject b = el.getAsJsonObject();
                String id = b.get("id").getAsString();
                String key = b.get("key").getAsString();
                KeyMapping km = byName.get(id);
                if (km == null) {
                    // that mod isn't installed here — skip, don't fail
                    skipped++;
                    continue;
                }
                km.setKey(InputConstants.getKey(key));
                applied++;
            }
            KeyMapping.resetMapping();
            mc.options.save();
            return new ImportResult(applied, skipped, null);
        } catch (Exception e) {
            UniversalKeybinds.LOGGER.error("Import failed", e);
            return new ImportResult(0, 0, e.getMessage());
        }
    }

    // ---- native dialogs (run off the render thread, applied back on it) ----

    public static void exportDialog(Minecraft mc, Consumer<ExportResult> done) {
        String def = UKConfig.get().resolveSaveDir()
                .resolve("universal-keybinds-" + LocalDate.now() + ".json").toString();
        Thread t = new Thread(() -> {
            String chosen;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(1);
                filters.put(stack.UTF8("*.json"));
                filters.flip();
                chosen = TinyFileDialogs.tinyfd_saveFileDialog(
                        "Export keybinds", def, filters, "Keybind profile (*.json)");
            }
            String finalChosen = chosen;
            mc.execute(() -> {
                if (finalChosen == null) {
                    return; // cancelled
                }
                done.accept(exportTo(mc, Path.of(finalChosen)));
            });
        }, "UKB-export-dialog");
        t.setDaemon(true);
        t.start();
    }

    public static void importDialog(Minecraft mc, Consumer<ImportResult> done) {
        String def = UKConfig.get().resolveSaveDir().toString() + java.io.File.separator;
        Thread t = new Thread(() -> {
            String chosen;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(1);
                filters.put(stack.UTF8("*.json"));
                filters.flip();
                chosen = TinyFileDialogs.tinyfd_openFileDialog(
                        "Import keybinds", def, filters, "Keybind profile (*.json)", false);
            }
            String finalChosen = chosen;
            mc.execute(() -> {
                if (finalChosen == null) {
                    return;
                }
                done.accept(importFrom(mc, Path.of(finalChosen)));
            });
        }, "UKB-import-dialog");
        t.setDaemon(true);
        t.start();
    }

    public static void folderDialog(Minecraft mc, Consumer<String> done) {
        String def = UKConfig.get().resolveSaveDir().toString();
        Thread t = new Thread(() -> {
            String chosen = TinyFileDialogs.tinyfd_selectFolderDialog("Choose keybind save folder", def);
            mc.execute(() -> {
                if (chosen != null) {
                    done.accept(chosen);
                }
            });
        }, "UKB-folder-dialog");
        t.setDaemon(true);
        t.start();
    }
}
