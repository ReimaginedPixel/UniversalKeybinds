package com.pixelgameyt.universalkeybinds.clienttest;

import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.macosx.ObjCRuntime;

import java.util.function.Consumer;

/**
 * Keyboard and mouse from Minecraft 26.3 on: puts events into SDL's own queue, where a real key
 * press lands too. Everything here must run on the render thread.
 */
final class Hands {
    private static final int LEFT_DOWN = SDLEvents.SDL_EVENT_MOUSE_BUTTON_DOWN;

    private static double lastX;
    private static double lastY;

    private Hands() {}

    private static int window(Minecraft mc) {
        return SDLVideo.SDL_GetWindowID(mc.getWindow().handle());
    }

    private static void push(Consumer<SDL_Event> fill) {
        SDL_Event event = SDL_Event.calloc();
        try {
            fill.accept(event);
            if (!SDLEvents.SDL_PushEvent(event)) {
                throw new IllegalStateException("SDL did not take the event");
            }
        } finally {
            event.free();
        }
    }

    /** x and y are window points, not GUI points. */
    static void move(Minecraft mc, double x, double y) {
        push(e -> e.motion(m -> m.type(SDLEvents.SDL_EVENT_MOUSE_MOTION).windowID(window(mc))
                .x((float) x).y((float) y).xrel((float) (x - lastX)).yrel((float) (y - lastY))));
        lastX = x;
        lastY = y;
    }

    static void button(Minecraft mc, int button, boolean down) {
        push(e -> e.button(b -> b.type(down ? LEFT_DOWN : SDLEvents.SDL_EVENT_MOUSE_BUTTON_UP).windowID(window(mc))
                .button((byte) button).down(down).clicks((byte) 1).x((float) lastX).y((float) lastY)));
    }

    static void wheel(Minecraft mc, double notches) {
        push(e -> e.wheel(w -> w.type(SDLEvents.SDL_EVENT_MOUSE_WHEEL).windowID(window(mc)).y((float) notches)));
    }

    static void key(Minecraft mc, int key, boolean down) {
        push(e -> e.key(k -> k.type(down ? SDLEvents.SDL_EVENT_KEY_DOWN : SDLEvents.SDL_EVENT_KEY_UP).windowID(window(mc))
                .scancode(key).key(SDLKeyboard.SDL_GetKeyFromScancode(key, (short) 0, false)).down(down)));
    }

    static void text(Minecraft mc, String text) {
        // SDL reads the text when the game polls, so it is never freed.
        push(e -> e.text(t -> t.type(SDLEvents.SDL_EVENT_TEXT_INPUT).windowID(window(mc)).text(MemoryUtil.memUTF8(text))));
    }

    /** SDL only sends typed text while a text box asked for it. */
    static boolean typingOn(Minecraft mc) {
        return SDLKeyboard.SDL_TextInputActive(mc.getWindow().handle());
    }

    static boolean typingOff(Minecraft mc) {
        return !typingOn(mc);
    }

    // ---- the file dialog is a sheet on the game's window, macOS only ----

    private static long send(long target, String message) {
        return JNI.invokePPP(target, ObjCRuntime.sel_getUid(message), ObjCRuntime.getLibrary().getFunctionAddress("objc_msgSend"));
    }

    private static long cocoa(Minecraft mc) {
        return SDLProperties.SDL_GetPointerProperty(SDLVideo.SDL_GetWindowProperties(mc.getWindow().handle()),
                SDLVideo.SDL_PROP_WINDOW_COCOA_WINDOW_POINTER, 0L);
    }

    private static long sheet(Minecraft mc) {
        long window = cocoa(mc);
        return window == 0L ? 0L : send(window, "attachedSheet");
    }

    static boolean dialogOpen(Minecraft mc) {
        return sheet(mc) != 0L;
    }

    /** Ends the dialog the way its Save and Cancel buttons do. True when it could be answered as asked. */
    static boolean answerDialog(Minecraft mc, boolean ok) {
        JNI.invokePPPPV(cocoa(mc), ObjCRuntime.sel_getUid("endSheet:returnCode:"), sheet(mc), ok ? 1L : 0L,
                ObjCRuntime.getLibrary().getFunctionAddress("objc_msgSend"));
        return true;
    }
}
