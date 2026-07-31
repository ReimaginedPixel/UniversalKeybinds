package com.pixelgameyt.universalkeybinds.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Small hand-rolled confirmation dialog (avoids vanilla ConfirmScreen API churn). */
public class UKConfirmScreen extends Screen {
    private final Screen parent;
    private final Component message;
    private final Component yesLabel;
    private final Component noLabel;
    private final Runnable onYes;

    public UKConfirmScreen(Screen parent, Component title, Component message,
                           Component yesLabel, Component noLabel, Runnable onYes) {
        super(title);
        this.parent = parent;
        this.message = message;
        this.yesLabel = yesLabel;
        this.noLabel = noLabel;
        this.onYes = onYes;
    }

    @Override
    protected void init() {
        int y = this.height / 2 + 24;
        this.addRenderableWidget(Button.builder(yesLabel, b -> {
            this.minecraft.setScreen(parent);
            onYes.run();
        }).bounds(this.width / 2 - 154, y, 150, 20).build());
        this.addRenderableWidget(Button.builder(noLabel,
                        b -> this.minecraft.setScreen(parent))
                .bounds(this.width / 2 + 4, y, 150, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, this.width, this.height, 0x9E101018);
        g.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 46, 0xFFFF5555);
        List<FormattedCharSequence> lines = this.font.split(message, 300);
        int y = this.height / 2 - 28;
        for (FormattedCharSequence line : lines) {
            g.drawCenteredString(this.font, line, this.width / 2, y, 0xFFC0C0C0);
            y += 11;
        }
        for (var w : this.children()) {
            if (w instanceof Button b) {
                b.render(g, mouseX, mouseY, delta);
            }
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }
}
