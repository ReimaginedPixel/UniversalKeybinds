package com.pixelgameyt.universalkeybinds.gui;

import com.pixelgameyt.universalkeybinds.core.UKText;
import com.mojang.blaze3d.platform.InputConstants;
import com.pixelgameyt.universalkeybinds.UKConfig;
import com.pixelgameyt.universalkeybinds.compat.UKNative;
import com.pixelgameyt.universalkeybinds.compat.UKScreenBase;
import com.pixelgameyt.universalkeybinds.compat.Vc;
import com.pixelgameyt.universalkeybinds.core.Conflicts;
import com.pixelgameyt.universalkeybinds.core.ModGroups;
import com.pixelgameyt.universalkeybinds.core.ModIcons;
import com.pixelgameyt.universalkeybinds.core.Profiles;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Universal Keybinds screen. Replaces the vanilla keybinds screen with:
 * search, a per-mod sidebar with icons, pixel-art key buttons, conflict
 * outlines (red = same category, yellow = cross-category), rich tooltips,
 * a conflict banner that jumps to problems, and export/import of profiles.
 */
public class UKKeybindsScreen extends UKScreenBase {
    private static final int SIDEBAR_X = 6;
    private static final int SIDEBAR_W = 108;
    private static final int TOP = 40;
    private static final int BOTTOM = 32;
    private static final int HEADER_H = 14;
    private static final int ROW_H = 22;
    private static final int COLOR_HARD = 0xFFFF5555;
    private static final int COLOR_SOFT = 0xFFFFFF55;

    private final Screen parent;
    private final UKConfig config = UKConfig.get();

    /** A list row: either a category header or a keybind entry. */
    private static final class Row {
        final Component header;
        final KeyMapping km;

        Row(Component header) { this.header = header; this.km = null; }
        Row(KeyMapping km) { this.km = km; this.header = null; }

        int height() { return km == null ? HEADER_H : ROW_H; }
    }

    private final List<Row> rows = new ArrayList<>();
    private int[] rowTop = new int[0];
    private int totalHeight;
    private double scroll;
    private double sideScroll;

    private List<ModGroups.Group> groups = List.of();
    private String selectedMod; // null = all
    private Conflicts conflicts = Conflicts.compute(new KeyMapping[0]);
    private final List<KeyMapping> attention = new ArrayList<>();
    private int attentionCycle;

    private KeyMapping listening;
    private String searchText = "";
    private EditBox searchBox;
    private final List<net.minecraft.client.gui.components.AbstractWidget> myWidgets = new ArrayList<>();

    private Component status;
    private long statusUntil;
    private KeyMapping flash;
    private long flashUntil;

    public UKKeybindsScreen(Screen parent) {
        super(UKText.tr("universalkeybinds.screen.title"));
        this.parent = parent;
    }

    private Minecraft mc() {
        return this.minecraft != null ? this.minecraft : Minecraft.getInstance();
    }

    // ------------------------------------------------------------------ init

    @Override
    protected void init() {
        myWidgets.clear();

        searchBox = new EditBox(this.font, this.width - 182, 6, 158, 16,
                UKText.tr("universalkeybinds.search.hint"));
        searchBox.setHint(UKText.tr("universalkeybinds.search.hint")
                .withStyle(ChatFormatting.DARK_GRAY));
        searchBox.setValue(searchText);
        searchBox.setResponder(t -> {
            searchText = t;
            rebuild();
        });
        addW(searchBox);

        Button gear = Button.builder(Component.literal("⚙"),
                        b -> mc().setScreen(new UKConfigScreen(this)))
                .bounds(this.width - 22, 5, 18, 18).build();
        addW(gear);

        int bw = 416;
        int x = (this.width - bw) / 2;
        int y = this.height - 26;
        addW(Button.builder(UKText.tr("universalkeybinds.button.export"), b -> doExport())
                .bounds(x, y, 80, 20).build());
        addW(Button.builder(UKText.tr("universalkeybinds.button.import"), b -> doImport())
                .bounds(x + 84, y, 80, 20).build());
        addW(Button.builder(UKText.tr("universalkeybinds.button.folder"), b -> doPickFolder())
                .bounds(x + 168, y, 70, 20).build());
        addW(Button.builder(UKText.tr("universalkeybinds.button.resetall"), b -> askResetAll())
                .bounds(x + 242, y, 90, 20).build());
        addW(Button.builder(UKText.tr("universalkeybinds.button.done"), b -> onClose())
                .bounds(x + 336, y, 80, 20).build());

        rebuild();
    }

    private void addW(net.minecraft.client.gui.components.AbstractWidget w) {
        myWidgets.add(w);
        this.addRenderableWidget(w);
    }

    @Override
    public void onClose() {
        mc().setScreen(parent);
    }

    // --------------------------------------------------------------- model

    private void rebuild() {
        KeyMapping[] all = mc().options.keyMappings;
        conflicts = Conflicts.compute(all);
        groups = ModGroups.build(all);

        attention.clear();
        attention.addAll(conflicts.all());
        for (KeyMapping km : all) {
            if (km.isUnbound() && !km.isDefault()) {
                attention.add(km);
            }
        }

        Map<String, List<KeyMapping>> byCategory = new LinkedHashMap<>();
        for (KeyMapping km : all) {
            byCategory.computeIfAbsent(Vc.categoryKey(km), k -> new ArrayList<>()).add(km);
        }

        String q = searchText == null ? "" : searchText.toLowerCase(Locale.ROOT).trim();
        rows.clear();
        for (ModGroups.Group group : groups) {
            if (selectedMod != null && !selectedMod.equals(group.modId)) {
                continue;
            }
            for (String cat : group.categories) {
                List<KeyMapping> kms = byCategory.get(cat);
                if (kms == null) {
                    continue;
                }
                List<Row> catRows = new ArrayList<>();
                for (KeyMapping km : kms) {
                    if (matches(km, group, q)) {
                        catRows.add(new Row(km));
                    }
                }
                if (!catRows.isEmpty()) {
                    rows.add(new Row(categoryTitle(kms.get(0))));
                    rows.addAll(catRows);
                }
            }
        }

        rowTop = new int[rows.size()];
        int yy = 0;
        for (int i = 0; i < rows.size(); i++) {
            rowTop[i] = yy;
            yy += rows.get(i).height();
        }
        totalHeight = yy;
        clampScroll();
    }

    private Component categoryTitle(KeyMapping sample) {
        Component base = Vc.categoryTitle(sample);
        if (config.fancyCategoryNames) {
            return Component.literal("· ").append(base).append(" ·");
        }
        return base;
    }

    private boolean matches(KeyMapping km, ModGroups.Group group, String q) {
        if (q.isEmpty()) {
            return true;
        }
        return Component.translatable(km.getName()).getString().toLowerCase(Locale.ROOT).contains(q)
                || km.getTranslatedKeyMessage().getString().toLowerCase(Locale.ROOT).contains(q)
                || Vc.categoryTitle(km).getString().toLowerCase(Locale.ROOT).contains(q)
                || group.displayName.toLowerCase(Locale.ROOT).contains(q);
    }

    private int listX() { return SIDEBAR_X + SIDEBAR_W + 10; }
    private int listW() { return this.width - listX() - 14; }
    private int listH() { return this.height - TOP - BOTTOM; }

    private void clampScroll() {
        scroll = Math.max(0, Math.min(scroll, Math.max(0, totalHeight - listH())));
        int sideTotal = (groups.size() + 1) * 20;
        sideScroll = Math.max(0, Math.min(sideScroll, Math.max(0, sideTotal - listH())));
    }

    // -------------------------------------------------------------- actions

    private void doExport() {
        Profiles.exportDialog(mc(), r -> {
            if (r.error() != null) {
                setStatus(UKText.tr("universalkeybinds.status.export_failed", r.error())
                        .withStyle(ChatFormatting.RED));
            } else {
                setStatus(UKText.tr("universalkeybinds.status.exported",
                        r.count(), shorten(r.path())).withStyle(ChatFormatting.GREEN));
            }
        });
    }

    private void doImport() {
        Profiles.importDialog(mc(), r -> {
            if (r.error() != null) {
                setStatus(UKText.tr("universalkeybinds.status.import_failed", r.error())
                        .withStyle(ChatFormatting.RED));
            } else {
                setStatus(UKText.tr("universalkeybinds.status.imported",
                        r.applied(), r.skipped()).withStyle(ChatFormatting.GREEN));
                rebuild();
            }
        });
    }

    private void doPickFolder() {
        Profiles.folderDialog(mc(), path -> {
            config.savePath = path;
            config.save();
            setStatus(UKText.tr("universalkeybinds.status.folder_set", shorten(path))
                    .withStyle(ChatFormatting.AQUA));
        });
    }

    private static String shorten(String path) {
        return path.length() > 48 ? "…" + path.substring(path.length() - 47) : path;
    }

    private void askResetAll() {
        if (config.confirmResetAll) {
            mc().setScreen(new UKConfirmScreen(this,
                    UKText.tr("universalkeybinds.resetall.title"),
                    UKText.tr("universalkeybinds.resetall.message"),
                    UKText.tr("universalkeybinds.resetall.yes"),
                    UKText.tr("universalkeybinds.resetall.no"),
                    this::doResetAll));
        } else {
            doResetAll();
        }
    }

    private void doResetAll() {
        for (KeyMapping km : mc().options.keyMappings) {
            km.setKey(km.getDefaultKey());
        }
        KeyMapping.resetMapping();
        mc().options.save();
        rebuild();
    }

    private void resetSingle(KeyMapping km) {
        km.setKey(km.getDefaultKey());
        KeyMapping.resetMapping();
        mc().options.save();
        playClick();
        rebuild();
    }

    private void setStatus(Component c) {
        status = c;
        statusUntil = System.currentTimeMillis() + 6000;
    }

    private void playClick() {
        mc().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void jumpToAttention() {
        if (attention.isEmpty()) {
            return;
        }
        KeyMapping target = attention.get(attentionCycle % attention.size());
        attentionCycle++;
        // make sure it is visible: clear filters that would hide it
        boolean visible = rows.stream().anyMatch(r -> r.km == target);
        if (!visible) {
            selectedMod = null;
            searchText = "";
            if (searchBox != null) {
                searchBox.setValue("");
            }
            rebuild();
        }
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).km == target) {
                scroll = rowTop[i] - listH() / 2.0 + ROW_H / 2.0;
                clampScroll();
                flash = target;
                flashUntil = System.currentTimeMillis() + 1400;
                playClick();
                return;
            }
        }
    }

    // ------------------------------------------------------------- render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, this.width, this.height, 0x9E101018);
        g.fill(SIDEBAR_X - 2, TOP - 2, SIDEBAR_X + SIDEBAR_W + 2, this.height - BOTTOM + 2, 0x40000000);
        g.fill(listX() - 4, TOP - 2, listX() + listW() + 8, this.height - BOTTOM + 2, 0x40000000);

        g.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);

        // the message sits on the end of the list: the buttons below take the whole width at the usual GUI scales
        List<FormattedCharSequence> message = status != null && System.currentTimeMillis() < statusUntil
                ? this.font.split(status, listW() + 4) : List.of();
        int messageTop = message.isEmpty() ? this.height - BOTTOM : this.height - BOTTOM - 5 - message.size() * 10;

        renderBanner(g, mouseX, mouseY);
        renderSidebar(g, mouseX, mouseY);
        renderList(g, mouseX, mouseY, messageTop);
        if (!message.isEmpty()) {
            renderMessage(g, message, messageTop);
        }

        for (net.minecraft.client.gui.components.AbstractWidget w : myWidgets) {
            w.render(g, mouseX, mouseY, delta);
        }

        renderTooltips(g, mouseX, mouseY);
    }

    private void renderMessage(GuiGraphics g, List<FormattedCharSequence> lines, int top) {
        g.fill(listX() - 4, top, listX() + listW() + 8, this.height - BOTTOM + 2, 0xF0101018);
        int y = top + 4;
        for (FormattedCharSequence line : lines) {
            g.drawString(this.font, line, listX(), y, 0xFFFFFFFF);
            y += 10;
        }
    }

    private Component bannerText() {
        return UKText.tr("universalkeybinds.conflicts.banner", attention.size());
    }

    private void renderBanner(GuiGraphics g, int mouseX, int mouseY) {
        if (attention.isEmpty()) {
            return;
        }
        boolean hard = attention.stream().anyMatch(km -> conflicts.level(km) == Conflicts.Level.HARD);
        int color = hard ? COLOR_HARD : COLOR_SOFT;
        Component text = bannerText();
        int tx = listX();
        int ty = 26;
        g.drawString(this.font, text, tx, ty, color);
        if (bannerHovered(mouseX, mouseY)) {
            int w = this.font.width(text);
            g.fill(tx, ty + 9, tx + w, ty + 10, color);
        }
    }

    private boolean bannerHovered(double mx, double my) {
        if (attention.isEmpty()) {
            return false;
        }
        int w = this.font.width(bannerText());
        return mx >= listX() && mx <= listX() + w && my >= 24 && my <= 36;
    }

    private void renderSidebar(GuiGraphics g, int mouseX, int mouseY) {
        int y0 = TOP;
        int y1 = this.height - BOTTOM;
        Vc.scissor(g, SIDEBAR_X - 2, y0 - 2, SIDEBAR_X + SIDEBAR_W + 2, y1 + 2);

        int y = y0 - (int) sideScroll;
        y = drawSideRow(g, null, UKText.tr("universalkeybinds.sidebar.all"),
                y, mouseX, mouseY);
        for (ModGroups.Group group : groups) {
            y = drawSideRow(g, group, Component.literal(group.displayName), y, mouseX, mouseY);
        }
        Vc.unscissor(g);
    }

    private int drawSideRow(GuiGraphics g, ModGroups.Group group, Component label,
                            int y, int mouseX, int mouseY) {
        String id = group == null ? null : group.modId;
        boolean selected = (selectedMod == null && id == null)
                || (selectedMod != null && selectedMod.equals(id));
        boolean hovered = mouseX >= SIDEBAR_X && mouseX < SIDEBAR_X + SIDEBAR_W
                && mouseY >= y && mouseY < y + 20
                && mouseY >= TOP && mouseY < this.height - BOTTOM;

        if (selected) {
            g.fill(SIDEBAR_X, y, SIDEBAR_X + SIDEBAR_W, y + 19, 0x50FFFFFF);
            outline(g, SIDEBAR_X, y, SIDEBAR_W, 19, 0xFFE0E0E0);
        } else if (hovered) {
            g.fill(SIDEBAR_X, y, SIDEBAR_X + SIDEBAR_W, y + 19, 0x30FFFFFF);
        }

        // icon: mod icon texture, else a letter keycap from the atlas
        int ix = SIDEBAR_X + 2;
        int iy = y + 1;
        boolean drew = false;
        String iconMod = id == null ? "universalkeybinds" : id;
        if (config.modIcons && !"?other".equals(iconMod)) {
            ModIcons.IconTex icon = ModIcons.get(iconMod);
            if (icon != null) {
                float s = 16f / Math.max(icon.w(), icon.h());
                Vc.pushScale(g, s, s);
                Vc.blit(g, icon.rl(), Math.round(ix / s), Math.round(iy / s),
                        0, 0, icon.w(), icon.h(), icon.w(), icon.h());
                Vc.pop(g);
                drew = true;
            }
        }
        if (!drew) {
            char c = Character.toLowerCase(label.getString().isEmpty() ? '?' : label.getString().charAt(0));
            KeyAtlas.Sprite cap = KeyAtlas.ui(c >= 'a' && c <= 'z' ? String.valueOf(c) : "unknown");
            if (cap != null) {
                KeyAtlas.drawSprite(g, cap, ix + 2, iy + 2);
            }
        }

        String name = this.font.plainSubstrByWidth(label.getString(), SIDEBAR_W - 26);
        g.drawString(this.font, name, SIDEBAR_X + 22, y + 6, selected ? 0xFFFFFFFF : 0xFFC0C0C0);
        return y + 20;
    }

    private void renderList(GuiGraphics g, int mouseX, int mouseY, int bottom) {
        int x0 = listX();
        int y0 = TOP;
        int w = listW();
        int h = listH();
        // cut off, not just covered: on 1.20 the text shines through a box drawn over it
        Vc.scissor(g, x0 - 2, y0, x0 + w + 6, bottom);

        long now = System.currentTimeMillis();
        for (int i = 0; i < rows.size(); i++) {
            int ry = y0 + rowTop[i] - (int) scroll;
            Row row = rows.get(i);
            if (ry + row.height() < y0 || ry > y0 + h) {
                continue;
            }
            if (row.km == null) {
                g.drawCenteredString(this.font, row.header, x0 + w / 2, ry + 3, 0xFF9E9E9E);
            } else {
                renderBindRow(g, row.km, x0, ry, w, mouseX, mouseY, now);
            }
        }
        Vc.unscissor(g);

        // scrollbar
        if (totalHeight > h) {
            int barH = Math.max(12, h * h / totalHeight);
            int barY = y0 + (int) ((h - barH) * (scroll / (totalHeight - h)));
            g.fill(x0 + w + 2, y0, x0 + w + 6, y0 + h, 0x40000000);
            g.fill(x0 + w + 2, barY, x0 + w + 6, barY + barH, 0xFF808080);
        }
    }

    private void renderBindRow(GuiGraphics g, KeyMapping km, int x0, int ry, int w,
                               int mouseX, int mouseY, long now) {
        if (flash == km && now < flashUntil) {
            int alpha = (int) (0x60 * ((flashUntil - now) / 1400.0));
            g.fill(x0 - 2, ry, x0 + w + 2, ry + ROW_H - 2, (alpha << 24) | 0xFFFF55);
        }

        boolean changed = !km.isDefault();
        String name = Component.translatable(km.getName()).getString();
        String shown = this.font.plainSubstrByWidth(name, w - 140);
        int tx = x0 + 4;
        if (changed && config.showDeltaMarker) {
            g.drawString(this.font, "Δ", tx, ry + 7, 0xFF55FFFF);
            tx += 10;
        }
        g.drawString(this.font, shown, tx, ry + 7, 0xFFE8E8E8);

        // key slot (right-aligned) ------------------------------------------
        int slotRight = x0 + w - 30;
        Conflicts.Level level = conflicts.level(km);

        if (listening == km) {
            boolean blink = (now / 400) % 2 == 0;
            Component t = Component.literal("> … <");
            int tw = this.font.width(t);
            g.drawString(this.font, t, slotRight - tw, ry + 7, blink ? 0xFFFFFF55 : 0xFFFFAA00);
            outline(g, slotRight - tw - 4, ry + 1, tw + 8, ROW_H - 4, blink ? 0xFFFFFF55 : 0xFFFFAA00);
        } else {
            List<KeyAtlas.Sprite> seq = (config.useSprites && !km.isUnbound())
                    ? KeyAtlas.resolve(km.saveString()) : null;
            int contentX;
            int contentW;
            int contentH;
            if (seq != null) {
                contentW = KeyAtlas.width(seq);
                contentH = KeyAtlas.height(seq);
                contentX = slotRight - contentW;
                KeyAtlas.draw(g, seq, contentX, ry + ROW_H / 2 - 1);
            } else {
                Component t = km.isUnbound() ? Component.literal("—")
                        : km.getTranslatedKeyMessage();
                contentW = this.font.width(t);
                contentH = 9;
                contentX = slotRight - contentW;
                int color = km.isUnbound() ? 0xFF808080
                        : (level == Conflicts.Level.HARD ? COLOR_HARD
                        : level == Conflicts.Level.SOFT ? COLOR_SOFT : 0xFFFFFFFF);
                g.drawString(this.font, t, contentX, ry + ROW_H / 2 - 5, color);
            }
            if (level != Conflicts.Level.NONE) {
                int oc = level == Conflicts.Level.HARD ? COLOR_HARD : COLOR_SOFT;
                int oy = ry + ROW_H / 2 - 1 - contentH / 2;
                outline(g, contentX - 2, oy - 2, contentW + 4, contentH + 4, oc);
            }
        }

        // reset button ------------------------------------------------------
        KeyAtlas.Sprite reset = KeyAtlas.ui("ui.reset");
        int rx = x0 + w - 22;
        int ryy = ry + ROW_H / 2 - 8;
        if (reset != null) {
            KeyAtlas.drawSprite(g, reset, rx, ryy);
            if (km.isDefault()) {
                g.fill(rx - 1, ryy - 1, rx + reset.w() + 1, ryy + reset.h() + 1, 0xA0101014);
            } else if (hoveredZone(mouseX, mouseY, rx - 2, ry, 20, ROW_H)) {
                outline(g, rx - 2, ryy - 2, reset.w() + 4, reset.h() + 4, 0xFFE0E0E0);
            }
        }
    }

    private static boolean hoveredZone(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    // ------------------------------------------------------------ tooltips

    private void renderTooltips(GuiGraphics g, int mouseX, int mouseY) {
        if (bannerHovered(mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>();
            int max = 10;
            for (KeyMapping km : attention) {
                if (lines.size() >= max) {
                    lines.add(Component.literal("…"));
                    break;
                }
                Conflicts.Level level = conflicts.level(km);
                ChatFormatting cf = level == Conflicts.Level.HARD ? ChatFormatting.RED
                        : level == Conflicts.Level.NONE ? ChatFormatting.GRAY : ChatFormatting.YELLOW;
                Component what = level == Conflicts.Level.NONE
                        ? UKText.tr("universalkeybinds.tooltip.unbound")
                        : km.getTranslatedKeyMessage();
                lines.add(Component.translatable(km.getName()).copy().withStyle(cf)
                        .append(Component.literal(" — ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(what.copy().withStyle(ChatFormatting.GRAY)));
            }
            Vc.tooltip(g, this.font, lines, mouseX, mouseY);
            return;
        }

        RowHit hit = hitTest(mouseX, mouseY);
        if (hit == null || hit.row.km == null) {
            return;
        }
        KeyMapping km = hit.row.km;
        List<Component> lines = new ArrayList<>();

        if (hit.zone == Zone.RESET) {
            Component def = km.getDefaultKey().getDisplayName();
            lines.add(UKText.tr("universalkeybinds.tooltip.reset", def)
                    .withStyle(km.isDefault() ? ChatFormatting.DARK_GRAY : ChatFormatting.YELLOW));
            Vc.tooltip(g, this.font, lines, mouseX, mouseY);
            return;
        }

        lines.add(Component.translatable(km.getName()).copy().withStyle(ChatFormatting.WHITE));
        lines.add(UKText.tr("universalkeybinds.tooltip.category",
                Vc.categoryTitle(km)).withStyle(ChatFormatting.GRAY));
        String modId = ModGroups.modForCategory(Vc.categoryKey(km));
        lines.add(UKText.tr("universalkeybinds.tooltip.mod",
                ModGroups.displayName(modId)).withStyle(ChatFormatting.GRAY));
        if (km.isUnbound()) {
            lines.add(UKText.tr("universalkeybinds.tooltip.unbound")
                    .withStyle(ChatFormatting.RED));
        } else {
            lines.add(UKText.tr("universalkeybinds.tooltip.bound",
                    km.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY));
        }
        lines.add(UKText.tr("universalkeybinds.tooltip.default",
                km.getDefaultKey().getDisplayName()).withStyle(ChatFormatting.DARK_GRAY));
        if (!km.isDefault()) {
            lines.add(UKText.tr("universalkeybinds.tooltip.changed")
                    .withStyle(ChatFormatting.AQUA));
        }
        Conflicts.Info info = conflicts.get(km);
        if (info != null) {
            for (KeyMapping other : info.others()) {
                boolean sameCat = Vc.categoryKey(other).equals(Vc.categoryKey(km));
                lines.add(UKText.tr(
                                sameCat ? "universalkeybinds.conflicts.hard" : "universalkeybinds.conflicts.soft",
                                Component.translatable(other.getName()))
                        .withStyle(sameCat ? ChatFormatting.RED : ChatFormatting.YELLOW));
            }
        }
        if (hit.zone == Zone.SLOT) {
            lines.add(UKText.tr(listening == km
                            ? "universalkeybinds.tooltip.listening"
                            : "universalkeybinds.tooltip.clicktobind")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        Vc.tooltip(g, this.font, lines, mouseX, mouseY);
    }

    // ------------------------------------------------------------ hit test

    private enum Zone { NAME, SLOT, RESET }

    private record RowHit(Row row, Zone zone) {}

    private RowHit hitTest(double mx, double my) {
        int x0 = listX();
        int w = listW();
        if (mx < x0 || mx > x0 + w || my < TOP || my > TOP + listH()) {
            return null;
        }
        double vy = my - TOP + scroll;
        for (int i = 0; i < rows.size(); i++) {
            if (vy >= rowTop[i] && vy < rowTop[i] + rows.get(i).height()) {
                Row row = rows.get(i);
                if (row.km == null) {
                    return null;
                }
                if (mx >= x0 + w - 30 - 96 && mx <= x0 + w - 26) {
                    return new RowHit(row, Zone.SLOT);
                }
                if (mx > x0 + w - 26) {
                    return new RowHit(row, Zone.RESET);
                }
                return new RowHit(row, Zone.NAME);
            }
        }
        return null;
    }

    // ------------------------------------------------------------- input

    @Override
    protected boolean uMouseClicked(double mx, double my, int button) {
        if (listening != null) {
            bind(listening, InputConstants.Type.MOUSE.getOrCreate(button));
            return true;
        }
        if (bannerHovered(mx, my)) {
            jumpToAttention();
            return true;
        }
        // sidebar
        if (mx >= SIDEBAR_X && mx < SIDEBAR_X + SIDEBAR_W && my >= TOP && my < this.height - BOTTOM) {
            int idx = (int) ((my - TOP + sideScroll) / 20);
            if (idx == 0) {
                selectedMod = null;
                playClick();
                rebuild();
            } else if (idx - 1 < groups.size()) {
                selectedMod = groups.get(idx - 1).modId;
                playClick();
                rebuild();
            }
            scroll = 0;
            return true;
        }
        RowHit hit = hitTest(mx, my);
        if (hit != null && hit.row.km != null) {
            if (hit.zone == Zone.RESET) {
                if (!hit.row.km.isDefault()) {
                    resetSingle(hit.row.km);
                }
                return true;
            }
            if (hit.zone == Zone.SLOT) {
                listening = hit.row.km;
                searchBox.setFocused(false);
                playClick();
                return true;
            }
        }
        return false;
    }

    private void bind(KeyMapping km, InputConstants.Key key) {
        km.setKey(key);
        KeyMapping.resetMapping();
        mc().options.save();
        listening = null;
        playClick();
        rebuild();
    }

    @Override
    protected boolean uKeyPressed(int keyCode, int scanCode, int modifiers) {
        if (listening != null) {
            InputConstants.Key key = UKNative.physicalKey(keyCode, scanCode);
            if (keyCode == InputConstants.KEY_ESCAPE) {
                bind(listening, InputConstants.UNKNOWN);
            } else if (!key.equals(InputConstants.UNKNOWN)) {
                // a key the system has no code for is ignored, same as vanilla
                bind(listening, key);
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean uScrolled(double mx, double my, double dy) {
        if (mx >= SIDEBAR_X && mx < SIDEBAR_X + SIDEBAR_W) {
            sideScroll -= dy * 12;
        } else {
            scroll -= dy * 14;
        }
        clampScroll();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}
