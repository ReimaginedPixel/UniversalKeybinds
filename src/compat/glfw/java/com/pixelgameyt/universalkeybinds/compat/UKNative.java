package com.pixelgameyt.universalkeybinds.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Raw keys and native file dialogs for Minecraft up to 26.2, which runs on GLFW
 * and ships tinyfd. The dialogs block, so they run off the render thread.
 * Every dialog answers on the render thread with (path, error), path is null
 * when the player cancelled.
 */
public final class UKNative {
    private UKNative() {}

    /** Same logic vanilla uses; InputConstants.getKey(int,int) vanished in 1.21.9. */
    public static InputConstants.Key physicalKey(int keyCode, int scanCode) {
        return keyCode == -1
                ? InputConstants.Type.SCANCODE.getOrCreate(scanCode)
                : InputConstants.Type.KEYSYM.getOrCreate(keyCode);
    }

    public static void saveJson(Minecraft mc, String title, String start, BiConsumer<String, String> done) {
        ask(mc, "UKB-export-dialog", done, () -> {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                return TinyFileDialogs.tinyfd_saveFileDialog(title, start, jsonFilter(stack), "Keybind profile (*.json)");
            }
        });
    }

    public static void openJson(Minecraft mc, String title, String start, BiConsumer<String, String> done) {
        ask(mc, "UKB-import-dialog", done, () -> {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                return TinyFileDialogs.tinyfd_openFileDialog(title, start, jsonFilter(stack), "Keybind profile (*.json)", false);
            }
        });
    }

    public static void pickFolder(Minecraft mc, String title, String start, BiConsumer<String, String> done) {
        ask(mc, "UKB-folder-dialog", done, () -> TinyFileDialogs.tinyfd_selectFolderDialog(title, start));
    }

    private static PointerBuffer jsonFilter(MemoryStack stack) {
        PointerBuffer filters = stack.mallocPointer(1);
        filters.put(stack.UTF8("*.json"));
        filters.flip();
        return filters;
    }

    private static void ask(Minecraft mc, String threadName, BiConsumer<String, String> done, Supplier<String> dialog) {
        Thread t = new Thread(() -> {
            String chosen = dialog.get();
            mc.execute(() -> done.accept(chosen, null));
        }, threadName);
        t.setDaemon(true);
        t.start();
    }
}
