package com.pixelgameyt.universalkeybinds.gui;

import com.pixelgameyt.universalkeybinds.UKConfig;
import com.pixelgameyt.universalkeybinds.core.Profiles;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** ModMenu / in-mod settings screen. Plain widgets only, so it compiles everywhere. */
public class UKConfigScreen extends Screen {
    private final Screen parent;
    private final UKConfig config = UKConfig.get();
    private final List<AbstractWidget> myWidgets = new ArrayList<>();
    private EditBox pathBox;

    public UKConfigScreen(Screen parent) {
        super(Component.translatable("universalkeybinds.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        myWidgets.clear();
        int x = this.width / 2 - 130;
        int y = 40;

        y = toggle(x, y, "universalkeybinds.config.replace",
                () -> config.replaceVanillaScreen, v -> config.replaceVanillaScreen = v);
        y = toggle(x, y, "universalkeybinds.config.sprites",
                () -> config.useSprites, v -> config.useSprites = v);
        y = toggle(x, y, "universalkeybinds.config.modicons",
                () -> config.modIcons, v -> config.modIcons = v);
        y = toggle(x, y, "universalkeybinds.config.fancynames",
                () -> config.fancyCategoryNames, v -> config.fancyCategoryNames = v);
        y = toggle(x, y, "universalkeybinds.config.delta",
                () -> config.showDeltaMarker, v -> config.showDeltaMarker = v);
        y = toggle(x, y, "universalkeybinds.config.confirmreset",
                () -> config.confirmResetAll, v -> config.confirmResetAll = v);

        y += 14;
        pathBox = new EditBox(this.font, x, y, 190, 18,
                Component.translatable("universalkeybinds.config.savepath"));
        pathBox.setMaxLength(260);
        pathBox.setValue(config.savePath == null ? "" : config.savePath);
        pathBox.setHint(Component.literal(".minecraft").withStyle(ChatFormatting.DARK_GRAY));
        pathBox.setResponder(t -> config.savePath = t);
        add(pathBox);
        add(Button.builder(Component.translatable("universalkeybinds.config.browse"), b ->
                        Profiles.folderDialog(Minecraft.getInstance(), p -> {
                            config.savePath = p;
                            pathBox.setValue(p);
                        }))
                .bounds(x + 196, y, 64, 18).build());

        add(Button.builder(Component.translatable("universalkeybinds.button.done"), b -> onClose())
                .bounds(this.width / 2 - 75, this.height - 28, 150, 20).build());
    }

    private int toggle(int x, int y, String key, BooleanSupplier get, Consumer<Boolean> set) {
        Button b = Button.builder(toggleLabel(key, get.getAsBoolean()), btn -> {
            boolean nv = !get.getAsBoolean();
            set.accept(nv);
            btn.setMessage(toggleLabel(key, nv));
        }).bounds(x, y, 260, 20).build();
        add(b);
        return y + 24;
    }

    private static Component toggleLabel(String key, boolean on) {
        return Component.translatable(key)
                .append(Component.literal(": "))
                .append(Component.translatable(on ? "universalkeybinds.config.on"
                                : "universalkeybinds.config.off")
                        .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    private void add(AbstractWidget w) {
        myWidgets.add(w);
        this.addRenderableWidget(w);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, this.width, this.height, 0xF0101014);
        g.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFFFFFFFF);
        if (pathBox != null) {
            g.drawString(this.font,
                    Component.translatable("universalkeybinds.config.savepath")
                            .withStyle(ChatFormatting.GRAY),
                    pathBox.getX(), pathBox.getY() - 11, 0xFF909090);
        }
        for (AbstractWidget w : myWidgets) {
            w.render(g, mouseX, mouseY, delta);
        }
    }

    @Override
    public void onClose() {
        config.save();
        this.minecraft.setScreen(parent);
    }
}
