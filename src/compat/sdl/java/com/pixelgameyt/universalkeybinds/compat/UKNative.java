package com.pixelgameyt.universalkeybinds.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;

/**
 * Raw keys and native file dialogs for Minecraft 26.3+, which runs on SDL and
 * no longer ships tinyfd. SDL shows the dialog without blocking and answers
 * later, on any thread. Every dialog here answers on the render thread with
 * (path, error), path is null when the player cancelled.
 */
public final class UKNative {
    private record Request(Minecraft mc, BiConsumer<String, String> done) {}

    private static final Map<Long, Request> PENDING = new ConcurrentHashMap<>();
    private static final AtomicLong NEXT_ID = new AtomicLong(1);

    // SDL keeps using both until the player answers, so they live as long as the game.
    private static SDL_DialogFileCallback callback;
    private static SDL_DialogFileFilter.Buffer jsonFilter;

    private UKNative() {}

    /** On SDL the key code already is the physical key, the scancode is not needed. */
    public static InputConstants.Key physicalKey(int keyCode, int scanCode) {
        return InputConstants.Type.KEYBOARD.getOrCreate(keyCode);
    }

    public static void saveJson(Minecraft mc, String title, String start, BiConsumer<String, String> done) {
        show(mc, SDLDialog.SDL_FILEDIALOG_SAVEFILE, title, start, done);
    }

    public static void openJson(Minecraft mc, String title, String start, BiConsumer<String, String> done) {
        show(mc, SDLDialog.SDL_FILEDIALOG_OPENFILE, title, start, done);
    }

    public static void pickFolder(Minecraft mc, String title, String start, BiConsumer<String, String> done) {
        show(mc, SDLDialog.SDL_FILEDIALOG_OPENFOLDER, title, start, done);
    }

    /** Must run on the render thread, SDL opens dialogs from there only. */
    private static void show(Minecraft mc, int type, String title, String start, BiConsumer<String, String> done) {
        if (callback == null) {
            callback = SDL_DialogFileCallback.create(UKNative::answered);
            jsonFilter = SDL_DialogFileFilter.calloc(1);
            jsonFilter.get(0)
                    .name(MemoryUtil.memUTF8("Keybind profile (*.json)"))
                    .pattern(MemoryUtil.memUTF8("json"));
        }
        long id = NEXT_ID.getAndIncrement();
        PENDING.put(id, new Request(mc, done));
        int props = SDLProperties.SDL_CreateProperties();
        SDLProperties.SDL_SetPointerProperty(props, SDLDialog.SDL_PROP_FILE_DIALOG_WINDOW_POINTER, mc.getWindow().handle());
        SDLProperties.SDL_SetStringProperty(props, SDLDialog.SDL_PROP_FILE_DIALOG_TITLE_STRING, title);
        SDLProperties.SDL_SetStringProperty(props, SDLDialog.SDL_PROP_FILE_DIALOG_LOCATION_STRING, start);
        if (type != SDLDialog.SDL_FILEDIALOG_OPENFOLDER) {
            SDLProperties.SDL_SetPointerProperty(props, SDLDialog.SDL_PROP_FILE_DIALOG_FILTERS_POINTER, jsonFilter.address());
            SDLProperties.SDL_SetNumberProperty(props, SDLDialog.SDL_PROP_FILE_DIALOG_NFILTERS_NUMBER, 1);
        }
        SDLDialog.SDL_ShowFileDialogWithProperties(type, callback, id, props);
        SDLProperties.SDL_DestroyProperties(props);
    }

    /** files is a list of C strings that ends with NULL: no list at all is an error, an empty one a cancel. */
    private static void answered(long id, long files, int filter) {
        Request request = PENDING.remove(id);
        if (request == null) {
            return;
        }
        String error = files == MemoryUtil.NULL ? String.valueOf(SDLError.SDL_GetError()) : null;
        long first = files == MemoryUtil.NULL ? MemoryUtil.NULL : MemoryUtil.memGetAddress(files);
        String path = first == MemoryUtil.NULL ? null : MemoryUtil.memUTF8(first);
        request.mc().execute(() -> request.done().accept(path, error));
    }
}
