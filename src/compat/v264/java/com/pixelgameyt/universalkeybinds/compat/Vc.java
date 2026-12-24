package com.pixelgameyt.universalkeybinds.compat;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * Version compat layer for MC 26.4.x (unobfuscated Minecraft).
 * Type renames vs 1.21.x: GuiGraphics → GuiGraphicsExtractor,
 * ResourceLocation → Identifier. Shared sources are rewritten to these
 * names at build time by the genV26Sources task.
 */
public final class Vc {
    private Vc() {}

    public static boolean isVanillaKeybindsScreen(Screen s) {
        return s instanceof KeyBindsScreen;
    }

    public static Identifier id(String ns, String path) {
        return Identifier.fromNamespaceAndPath(ns, path);
    }

    public static void blit(GuiGraphicsExtractor g, Identifier tex, int x, int y,
                            float u, float v, int w, int h, int texW, int texH) {
        g.blit(GuiPipeline.TEXTURED, tex, x, y, u, v, w, h, texW, texH);
    }

    public static String categoryKey(KeyMapping km) {
        return km.getCategory().id().toString();
    }

    public static Component categoryTitle(KeyMapping km) {
        return km.getCategory().label();
    }

    public static void registerTex(Identifier rl, NativeImage img) {
        // the upload copies the pixels, so the image is ours to close
        try (img) {
            Minecraft.getInstance().getTextureManager().registerProvider(rl,
                    new ExternalTextureProvider(TextureResources.from2dImage(rl::toString, img)));
        }
    }

    public static void tooltip(GuiGraphicsExtractor g, Font font, List<Component> lines, int x, int y) {
        g.setComponentTooltipForNextFrame(font, lines, x, y);
    }

    public static void scissor(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        g.enableScissor(x0, y0, x1, y1);
    }

    public static void pushScale(GuiGraphicsExtractor g, float sx, float sy) {
        g.pose().pushMatrix();
        g.pose().scale(sx, sy);
    }

    public static void pop(GuiGraphicsExtractor g) {
        g.pose().popMatrix();
    }

    public static void unscissor(GuiGraphicsExtractor g) {
        g.disableScissor();
    }
}
