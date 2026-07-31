package com.pixelgameyt.universalkeybinds.compat;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Input adapter base for screens: pre-1.21.9 Minecraft delivers input as raw
 * coordinates/codes. Subclasses implement the u* hooks and never touch the
 * version-specific Screen input API directly.
 */
public abstract class UKScreenBase extends Screen {
    protected UKScreenBase(Component title) {
        super(title);
    }

    protected boolean uMouseClicked(double x, double y, int button) { return false; }
    protected boolean uKeyPressed(int key, int scancode, int modifiers) { return false; }
    protected boolean uScrolled(double x, double y, double dy) { return false; }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (uMouseClicked(x, y, button)) {
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (uKeyPressed(key, scancode, modifiers)) {
            return true;
        }
        return super.keyPressed(key, scancode, modifiers);
    }

    // both signatures so the same source compiles on 1.20.1 (3-arg) and
    // 1.20.2+ (4-arg); the non-matching one is dead code on each version
    public boolean mouseScrolled(double x, double y, double amount) {
        return uScrolled(x, y, amount);
    }

    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        return uScrolled(x, y, dy);
    }
}
