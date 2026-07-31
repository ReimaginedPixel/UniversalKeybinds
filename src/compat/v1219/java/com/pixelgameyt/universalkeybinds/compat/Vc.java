package com.pixelgameyt.universalkeybinds.compat;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Version compat layer for MC 1.21.9 – 1.21.10 (Mojang mappings, typed keybind categories). */
public final class Vc {
    private Vc() {}

    public static boolean isVanillaKeybindsScreen(Screen s) {
        return s instanceof KeyBindsScreen;
    }

    public static ResourceLocation id(String ns, String path) {
        return ResourceLocation.fromNamespaceAndPath(ns, path);
    }

    public static void blit(GuiGraphics g, ResourceLocation tex, int x, int y,
                            float u, float v, int w, int h, int texW, int texH) {
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, w, h, texW, texH);
    }

    public static String categoryKey(KeyMapping km) {
        return km.getCategory().id().toString();
    }

    public static Component categoryTitle(KeyMapping km) {
        return km.getCategory().label();
    }

    public static void registerTex(ResourceLocation rl, NativeImage img) {
        Minecraft.getInstance().getTextureManager().register(rl, new DynamicTexture(rl::toString, img));
    }

    public static void tooltip(GuiGraphics g, Font font, List<Component> lines, int x, int y) {
        g.setComponentTooltipForNextFrame(font, lines, x, y);
    }

    public static void scissor(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.enableScissor(x0, y0, x1, y1);
    }

    public static void pushScale(GuiGraphics g, float sx, float sy) {
        g.pose().pushMatrix();
        g.pose().scale(sx, sy);
    }

    public static void pop(GuiGraphics g) {
        g.pose().popMatrix();
    }

    public static void unscissor(GuiGraphics g) {
        g.disableScissor();
    }
}
