package com.pixelgameyt.universalkeybinds.clienttest;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCharCallback;
import org.lwjgl.glfw.GLFWCharModsCallback;
import org.lwjgl.glfw.GLFWCursorPosCallback;
import org.lwjgl.glfw.GLFWKeyCallback;
import org.lwjgl.glfw.GLFWMouseButtonCallback;
import org.lwjgl.glfw.GLFWScrollCallback;

import java.util.List;

/**
 * Keyboard and mouse up to Minecraft 26.2: calls the callbacks the game gave to GLFW, the same ones
 * a real key press calls. Everything here must run on the render thread.
 */
final class Hands {
    private Hands() {}

    private static long window(Minecraft mc) {
        return GLFW.glfwGetCurrentContext();
    }

    /** x and y are window points, not GUI points. */
    static void move(Minecraft mc, double x, double y) {
        long w = window(mc);
        GLFWCursorPosCallback cb = GLFW.glfwSetCursorPosCallback(w, null);
        GLFW.glfwSetCursorPosCallback(w, cb);
        cb.invoke(w, x, y);
    }

    static void button(Minecraft mc, int button, boolean down) {
        long w = window(mc);
        GLFWMouseButtonCallback cb = GLFW.glfwSetMouseButtonCallback(w, null);
        GLFW.glfwSetMouseButtonCallback(w, cb);
        cb.invoke(w, button, down ? 1 : 0, 0);
    }

    static void wheel(Minecraft mc, double notches) {
        long w = window(mc);
        GLFWScrollCallback cb = GLFW.glfwSetScrollCallback(w, null);
        GLFW.glfwSetScrollCallback(w, cb);
        cb.invoke(w, 0, notches);
    }

    static void key(Minecraft mc, int key, boolean down) {
        long w = window(mc);
        GLFWKeyCallback cb = GLFW.glfwSetKeyCallback(w, null);
        GLFW.glfwSetKeyCallback(w, cb);
        cb.invoke(w, key, GLFW.glfwGetKeyScancode(key), down ? 1 : 0, 0);
    }

    static void text(Minecraft mc, String text) {
        long w = window(mc);
        GLFWCharModsCallback mods = GLFW.glfwSetCharModsCallback(w, null);
        GLFWCharCallback plain = GLFW.glfwSetCharCallback(w, null);
        GLFW.glfwSetCharModsCallback(w, mods);
        GLFW.glfwSetCharCallback(w, plain);
        for (char c : text.toCharArray()) {
            if (plain != null) {
                plain.invoke(w, c);
            } else {
                mods.invoke(w, c, 0);
            }
        }
    }

    /** GLFW always sends typed text. */
    static boolean typingOn(Minecraft mc) {
        return true;
    }

    static boolean typingOff(Minecraft mc) {
        return true;
    }

    /** tinyfd asks through a helper program on macOS and Linux, a running one is an open dialog. */
    private static List<ProcessHandle> dialogs() {
        return ProcessHandle.current().descendants()
                .filter(p -> p.info().command().map(c -> c.contains("osascript") || c.contains("zenity") || c.contains("kdialog")).orElse(false))
                .toList();
    }

    static boolean dialogOpen(Minecraft mc) {
        return !dialogs().isEmpty();
    }

    /** Only cancelling works from outside: true when the dialog could be answered as asked. */
    static boolean answerDialog(Minecraft mc, boolean ok) {
        dialogs().forEach(ProcessHandle::destroy);
        return !ok;
    }
}
