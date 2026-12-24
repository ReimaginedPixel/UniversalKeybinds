package com.pixelgameyt.universalkeybinds.compat;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Input adapter base for screens: 1.21.9+ Minecraft delivers input as event
 * records, and SDL (26.3+) calls the scancode keycode. Subclasses implement the u* hooks and never touch the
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (uMouseClicked(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (uKeyPressed(event.key(), event.keycode(), event.modifiers())) {
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (uScrolled(x, y, dy)) {
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }
}
