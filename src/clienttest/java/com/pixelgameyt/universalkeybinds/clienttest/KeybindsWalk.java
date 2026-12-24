package com.pixelgameyt.universalkeybinds.clienttest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.pixelgameyt.universalkeybinds.UKConfig;
import com.pixelgameyt.universalkeybinds.compat.Vc;
import com.pixelgameyt.universalkeybinds.core.Conflicts;
import com.pixelgameyt.universalkeybinds.core.ModGroups;
import com.pixelgameyt.universalkeybinds.core.Profiles;
import com.pixelgameyt.universalkeybinds.gui.UKConfigScreen;
import com.pixelgameyt.universalkeybinds.gui.UKConfirmScreen;
import com.pixelgameyt.universalkeybinds.gui.UKKeybindsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Plays through the mod like a player: new world, pause menu, Options, Controls, Key Binds, then
 * search, sidebar, binding keys and mouse buttons, conflicts, export, reset, import, settings, and
 * at the end the new key in the world. Keys and clicks go in where the real ones do (see Hands), so
 * a wrong key number or a covered button fails here. Runs on its own thread and hands every step to
 * the render thread. Writes result.txt (PASS or FAIL) and screenshots into the game folder.
 */
public class KeybindsWalk implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("UKB client test");

    private static final String OWN_MOD = "universalkeybinds-clienttest";

    private final List<String> notes = new ArrayList<>();
    private final Path dir = FabricLoader.getInstance().getGameDir();
    private Minecraft mc;

    @Override
    public void onInitializeClient() {
        registerOwnKey();
        Thread t = new Thread(() -> {
            String result;
            try {
                walk();
                result = "PASS";
            } catch (Throwable e) {
                LOGGER.error("Client test failed", e);
                result = "FAIL " + e;
                try {
                    shot("99-failed");
                } catch (Throwable ignored) {
                    // the first problem is the one that counts
                }
            }
            try {
                Files.writeString(dir.resolve("result.txt"), result + "\n" + String.join("\n", notes) + "\n");
            } catch (Exception e) {
                LOGGER.error("Could not write the result", e);
            }
            mc.execute(mc::stop);
        }, "UKB client test");
        t.setDaemon(true);
        t.start();
    }

    /**
     * A key in a category of this test mod, so the sidebar has a mod to show. The category is a plain
     * name up to 1.21.8 and a type of its own after that, and Fabric API renamed its helper in 26.1.
     */
    private static void registerOwnKey() {
        try {
            KeyMapping own = null;
            for (Constructor<?> c : KeyMapping.class.getConstructors()) {
                Class<?>[] p = c.getParameterTypes();
                if (p.length != 3 || p[0] != String.class || p[1] != int.class) {
                    continue;
                }
                Object category = "key.categories." + OWN_MOD;
                if (p[2] != String.class) {
                    for (Method m : p[2].getDeclaredMethods()) {
                        if (Modifier.isPublic(m.getModifiers()) && Modifier.isStatic(m.getModifiers()) && m.getReturnType() == p[2]
                                && m.getParameterCount() == 1 && m.getParameterTypes()[0] != String.class) {
                            category = m.invoke(null, Vc.id(OWN_MOD, "test"));
                        }
                    }
                }
                own = (KeyMapping) c.newInstance("key." + OWN_MOD + ".wave", InputConstants.KEY_J, category);
            }
            Class<?> helper;
            try {
                helper = Class.forName("net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper");
            } catch (ClassNotFoundException e) {
                helper = Class.forName("net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper");
            }
            for (Method m : helper.getMethods()) {
                if (m.getName().startsWith("registerKey") && m.getParameterCount() == 1) {
                    m.invoke(null, own);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not register the test key", e);
        }
    }

    private void walk() throws Exception {
        until("the title screen", 180, () -> {
            mc = Minecraft.getInstance();
            return mc != null && on(() -> mc.screen instanceof TitleScreen && mc.getOverlay() == null);
        });
        pause(1500);

        // ---- a new world through the menus
        long end = System.currentTimeMillis() + 180_000;
        while (!on(() -> mc.player != null && mc.screen == null)) {
            for (String label : new String[] {"menu.singleplayer", "selectWorld.create"}) {
                if (on(() -> mc.screen != null && find(mc.screen, text(label)) != null)) {
                    press(text(label));
                }
            }
            pause(1500);
            check(System.currentTimeMillis() < end, "no world after three minutes, the screen is " + screenName());
        }
        pause(3000);
        key(InputConstants.KEY_E);
        until("E opens the inventory", 10, () -> on(() -> mc.screen instanceof InventoryScreen));
        key(InputConstants.KEY_ESCAPE);
        until("Esc closes the inventory", 10, () -> on(() -> mc.screen == null));

        // ---- to the keybinds screen the way a player goes
        openKeybinds();
        shot("01-keybinds");
        int all = shownBinds();
        int registered = on(() -> mc.options.keyMappings.length);
        check(all == registered, "the list shows " + all + " of " + registered + " keys");
        note(registered + " keys, sidebar " + groups());
        note("a fresh game shows " + ((List<?>) field("attention")).size() + " conflicting keys");

        // ---- search
        int[] box = on(() -> middle(searchBox()));
        click(box[0], box[1], InputConstants.MOUSE_BUTTON_LEFT);
        until("typing is on in the search box", 5, () -> on(() -> Hands.typingOn(mc)));
        type("inventory");
        until("the search text", 5, () -> field("searchText").equals("inventory"));
        List<String> found = binds();
        check(found.contains("key.inventory") && found.size() < all, "search for inventory finds " + found);
        shot("02-search");
        type(" zzz");
        until("nothing found", 5, () -> shownBinds() == 0);
        clearSearch();
        check(shownBinds() == all, "an empty search shows " + shownBinds() + " keys");

        // ---- sidebar: all, Minecraft, then the mods with keys
        List<String> mods = groups();
        check(mods.get(0).equals("minecraft") && mods.contains(OWN_MOD), "the sidebar shows " + mods);
        click(40, 40 + (mods.indexOf(OWN_MOD) + 1) * 20 + 10, InputConstants.MOUSE_BUTTON_LEFT);
        until("the sidebar filter", 5, () -> OWN_MOD.equals(field("selectedMod")));
        check(binds().equals(List.of("key." + OWN_MOD + ".wave")), "the test mod shows " + binds());
        pause(300);
        shot("03-sidebar-mod");
        click(40, 40 + 20 + 10, InputConstants.MOUSE_BUTTON_LEFT);
        until("the Minecraft filter", 5, () -> "minecraft".equals(field("selectedMod")));
        check(!binds().contains("key." + OWN_MOD + ".wave") && binds().contains("key.jump"), "Minecraft shows " + binds());
        click(40, 40 + 10, InputConstants.MOUSE_BUTTON_LEFT);
        until("all mods again", 5, () -> field("selectedMod") == null && shownBinds() == all);

        // ---- bind a letter, an arrow, every mouse button, unbind
        bindKey("key.inventory", InputConstants.KEY_K, "key.keyboard.k");
        bindKey("key.drop", InputConstants.KEY_UP, "key.keyboard.up");
        bindKey("key.swapOffhand", InputConstants.KEY_LSHIFT, "key.keyboard.left.shift");
        bindMouse("key.hotbar.7", InputConstants.MOUSE_BUTTON_LEFT, "key.mouse.left");
        bindMouse("key.hotbar.8", InputConstants.MOUSE_BUTTON_RIGHT, "key.mouse.right");
        bindMouse("key.hotbar.9", InputConstants.MOUSE_BUTTON_MIDDLE, "key.mouse.middle");
        bindKey("key.chat", InputConstants.KEY_ESCAPE, "key.keyboard.unknown");
        bindKey("key.command", InputConstants.KEY_W, "key.keyboard.w");
        bindKey("key.hotbar.2", InputConstants.KEY_1, "key.keyboard.1");
        String options = Files.readString(dir.resolve("options.txt"));
        check(options.contains("key_key.inventory:key.keyboard.k"), "options.txt does not hold the new inventory key");
        // Typing while a slot waits for a key must not land in the search box.
        check("".equals(field("searchText")), "the search box took \"" + field("searchText") + "\" while binding");

        // ---- conflicts: 1 twice in one category is red, W in two categories is yellow
        check(level("key.hotbar.1") == Conflicts.Level.HARD && level("key.hotbar.2") == Conflicts.Level.HARD, "1 twice is not red");
        check(level("key.command") == Conflicts.Level.SOFT, "W for command is " + level("key.command") + ", not yellow");
        check(level("key.jump") == Conflicts.Level.NONE, "jump is in a conflict");
        double before = (double) field("scroll");
        click(130, 30, InputConstants.MOUSE_BUTTON_LEFT);
        until("the banner jumps to a key", 5, () -> field("flash") != null);
        shot("04-conflict-jump");
        note("banner jump scrolled from " + before + " to " + field("scroll"));
        int[] row = bring("key.hotbar.2");
        move(row[0] - 150, row[1]);
        pause(400);
        shot("05-conflict-tooltip");
        move(5, 5);

        // ---- the same through the native save dialog
        Path file = dir.resolve("profile.json");
        Files.deleteIfExists(file);
        Profiles.ExportResult out = on(() -> Profiles.exportTo(mc, file));
        check(out.error() == null && out.count() == registered, "export wrote " + out);
        dialogs(registered);

        // ---- reset all, with the question
        press(ours("universalkeybinds.button.resetall"));
        until("the question before Reset All", 5, () -> on(() -> mc.screen instanceof UKConfirmScreen));
        pause(400);
        shot("06-reset-question");
        press(ours("universalkeybinds.resetall.yes"));
        until("the list after Reset All", 5, () -> on(() -> mc.screen instanceof UKKeybindsScreen));
        check(on(() -> Stream.of(mc.options.keyMappings).allMatch(KeyMapping::isDefault)), "Reset All left changed keys");

        // ---- import brings everything back
        Profiles.ImportResult in = on(() -> Profiles.importFrom(mc, file));
        check(in.error() == null && in.applied() == registered && in.skipped() == 0, "import says " + in);
        for (JsonElement e : JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonArray("binds")) {
            JsonObject b = e.getAsJsonObject();
            check(key(b.get("id").getAsString()).equals(b.get("key").getAsString()), "import changed " + b);
        }
        check(key("key.inventory").equals("key.keyboard.k") && key("key.hotbar.8").equals("key.mouse.right"), "import lost the new keys");
        foreignProfiles();

        // ---- settings: plain text instead of pixel art, and back
        press("\u2699");
        until("the settings", 5, () -> on(() -> mc.screen instanceof UKConfigScreen));
        pause(400);
        shot("07-settings");
        String sprites = ours("universalkeybinds.config.sprites") + ": ";
        press(sprites + ours("universalkeybinds.config.on"));
        check(!UKConfig.get().useSprites, "the pixel art switch did nothing");
        press(ours("universalkeybinds.button.done"));
        until("back from the settings", 5, () -> on(() -> mc.screen instanceof UKKeybindsScreen));
        bring("key.hotbar.8");
        pause(400);
        shot("08-text-keys");
        on(() -> {
            UKConfig.get().useSprites = true;
            UKConfig.get().save();
            return null;
        });
        // a message long enough for two lines, which only the picture can judge
        say(Component.literal(ours("universalkeybinds.status.exported").formatted(registered, file.toAbsolutePath() + " " + file)));
        shot("09-message");

        // ---- back to the world: K is the inventory now, E is not
        press(ours("universalkeybinds.button.done"));
        until("the controls screen", 5, () -> on(() -> !(mc.screen instanceof UKKeybindsScreen)));
        for (int i = 0; i < 6 && !on(() -> mc.screen == null); i++) {
            key(InputConstants.KEY_ESCAPE);
            pause(400);
        }
        check(on(() -> mc.screen == null), "still in " + screenName());
        key(InputConstants.KEY_E);
        pause(600);
        check(on(() -> mc.screen == null), "E still opens " + screenName());
        key(InputConstants.KEY_K);
        until("K opens the inventory", 5, () -> on(() -> mc.screen instanceof InventoryScreen));
        shot("10-inventory-with-k");
        key(InputConstants.KEY_K);
        until("K closes the inventory", 5, () -> on(() -> mc.screen == null));
    }

    // -------------------------------------------------------------------- parts of the walk

    private void openKeybinds() throws Exception {
        key(InputConstants.KEY_ESCAPE);
        until("the pause menu", 10, () -> on(() -> mc.screen instanceof PauseScreen));
        pause(500);
        for (String label : new String[] {"menu.options", "options.controls", "controls.keybinds"}) {
            until("the button " + text(label), 5, () -> on(() -> mc.screen != null && find(mc.screen, text(label)) != null));
            press(text(label));
            pause(500);
        }
        until("the keybinds screen of the mod", 5, () -> on(() -> mc.screen instanceof UKKeybindsScreen));
        pause(500);
    }

    /** Opens the three native dialogs. Where the test can press Save, the file must be there after it. */
    private void dialogs(int registered) throws Exception {
        if (!Boolean.getBoolean("ukb.dialogs")) {
            return;
        }
        Path folder = Files.createDirectories(dir.resolve("saved"));
        try (Stream<Path> old = Files.list(folder)) {
            for (Path p : old.toList()) {
                Files.delete(p);
            }
        }
        UKConfig.get().savePath = folder.toAbsolutePath().toString();
        press(ours("universalkeybinds.button.export"));
        until("the save dialog", 15, () -> on(() -> Hands.dialogOpen(mc)));
        pause(1500);
        boolean saved = on(() -> Hands.answerDialog(mc, true));
        until("the save dialog closes", 15, () -> on(() -> !Hands.dialogOpen(mc)));
        if (saved) {
            until("the file from the save dialog", 10, () -> on(() -> field("status") != null));
            try (Stream<Path> now = Files.list(folder)) {
                List<Path> files = now.toList();
                check(files.size() == 1 && files.get(0).toString().endsWith(".json"), "the save dialog left " + files);
                int count = JsonParser.parseString(Files.readString(files.get(0))).getAsJsonObject().getAsJsonArray("binds").size();
                check(count == registered, "the saved file holds " + count + " keys");
                note("save dialog wrote " + files.get(0).getFileName() + " with " + count + " keys");
            }
            shot("05b-exported");
        } else {
            pause(500);
            check(field("status") == null, "a cancelled save dialog says " + field("status"));
            note("save dialog opened and cancelled");
        }
        for (String button : new String[] {"universalkeybinds.button.import", "universalkeybinds.button.folder"}) {
            press(ours(button));
            until("the dialog of " + ours(button), 15, () -> on(() -> Hands.dialogOpen(mc)));
            pause(1000);
            on(() -> Hands.answerDialog(mc, false));
            until("the dialog of " + ours(button) + " closes", 15, () -> on(() -> !Hands.dialogOpen(mc)));
            pause(500);
            note(ours(button) + " dialog opened and cancelled");
        }
        check(key("key.inventory").equals("key.keyboard.k"), "a cancelled import changed a key");
        UKConfig.get().savePath = "";
    }

    /** Profiles from other game versions: keys and mods this one does not know are skipped, the rest arrives. */
    private void foreignProfiles() throws Exception {
        JsonObject root = new JsonObject();
        JsonArray list = new JsonArray();
        root.add("binds", list);
        for (String[] b : new String[][] {{"key.sneak", "key.keyboard.nosuchkey"}, {"key.sprint", "nonsense"},
                {"key.notinstalled.thing", "key.keyboard.p"}, {"key.jump", "key.keyboard.j"}}) {
            JsonObject o = new JsonObject();
            o.addProperty("id", b[0]);
            o.addProperty("key", b[1]);
            list.add(o);
        }
        String sneak = key("key.sneak");
        Path odd = dir.resolve("odd.json");
        Files.writeString(odd, root.toString());
        Profiles.ImportResult in = on(() -> Profiles.importFrom(mc, odd));
        check(in.error() == null && in.applied() == 1 && in.skipped() == 3, "a profile with unknown keys says " + in);
        check(key("key.jump").equals("key.keyboard.j") && key("key.sneak").equals(sneak), "a profile with unknown keys was not applied right");

        String other = System.getProperty("ukb.profile", "");
        if (!other.isEmpty()) {
            Profiles.ImportResult r = on(() -> Profiles.importFrom(mc, Path.of(other)));
            check(r.error() == null, "import of " + other + " says " + r);
            check(key("key.inventory").equals("key.keyboard.k") && key("key.hotbar.8").equals("key.mouse.right")
                    && key("key.hotbar.7").equals("key.mouse.left") && key("key.swapOffhand").equals("key.keyboard.left.shift")
                    && key("key.chat").equals("key.keyboard.unknown"), "keys from " + other + " are wrong");
            note("profile from " + Path.of(other).getParent().getFileName() + ": " + r);
        }
    }

    private void bindKey(String id, int key, String want) throws Exception {
        int[] slot = listen(id);
        key(key);
        pause(150);
        bound(id, want);
    }

    private void bindMouse(String id, int button, String want) throws Exception {
        int[] slot = listen(id);
        click(slot[0], slot[1], button);
        bound(id, want);
    }

    private int[] listen(String id) throws Exception {
        int[] slot = bring(id);
        click(slot[0], slot[1], InputConstants.MOUSE_BUTTON_LEFT);
        until(id + " waits for a key", 5, () -> field("listening") != null);
        check(((KeyMapping) field("listening")).getName().equals(id), "clicked " + id + ", got another key");
        until("typing is off while a slot waits", 5, () -> on(() -> Hands.typingOff(mc)));
        return slot;
    }

    private void bound(String id, String want) throws Exception {
        until(id + " got its key", 5, () -> field("listening") == null);
        check(key(id).equals(want), id + " is " + key(id) + ", not " + want);
        check(on(() -> mc.screen instanceof UKKeybindsScreen), "binding " + id + " left the screen");
    }

    private void clearSearch() throws Exception {
        for (int i = 0; i < 30 && !"".equals(field("searchText")); i++) {
            key(InputConstants.KEY_BACKSPACE);
            pause(30);
        }
        check("".equals(field("searchText")), "the search box still holds " + field("searchText"));
    }

    // -------------------------------------------------------------------- looking at the screen

    private Object field(String name) {
        return on(() -> {
            if (!(mc.screen instanceof UKKeybindsScreen)) {
                throw new IllegalStateException("not on the keybinds screen but " + mc.screen);
            }
            return get(UKKeybindsScreen.class, mc.screen, name);
        });
    }

    private void say(Component message) {
        on(() -> {
            try {
                Method m = UKKeybindsScreen.class.getDeclaredMethod("setStatus", Component.class);
                m.setAccessible(true);
                return m.invoke(mc.screen, message);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private static Object get(Class<?> owner, Object target, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(owner.getSimpleName() + " has no " + name, e);
        }
    }

    private AbstractWidget searchBox() {
        return (EditBox) get(UKKeybindsScreen.class, mc.screen, "searchBox");
    }

    /** The ids of the keys in the list, from top to bottom. */
    private List<String> binds() {
        return on(() -> {
            List<String> out = new ArrayList<>();
            for (Object row : (List<?>) get(UKKeybindsScreen.class, mc.screen, "rows")) {
                KeyMapping km = (KeyMapping) get(row.getClass(), row, "km");
                if (km != null) {
                    out.add(km.getName());
                }
            }
            return out;
        });
    }

    private int shownBinds() {
        return binds().size();
    }

    private List<String> groups() {
        return ((List<?>) field("groups")).stream().map(g -> ((ModGroups.Group) g).modId).toList();
    }

    private Conflicts.Level level(String id) {
        return ((Conflicts) field("conflicts")).level(mapping(id));
    }

    private KeyMapping mapping(String id) {
        return on(() -> Stream.of(mc.options.keyMappings).filter(k -> k.getName().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalStateException("no key called " + id)));
    }

    private String key(String id) {
        return mapping(id).saveString();
    }

    /** Turns the wheel until the key can be clicked and returns the middle of its slot in GUI points. */
    private int[] bring(String id) throws Exception {
        int width = on(() -> mc.screen.width);
        int height = on(() -> mc.screen.height);
        for (int i = 0; i < 200; i++) {
            int index = -1;
            int at = 0;
            for (Object row : (List<?>) field("rows")) {
                KeyMapping km = (KeyMapping) get(row.getClass(), row, "km");
                if (km != null && km.getName().equals(id)) {
                    index = at;
                }
                at++;
            }
            check(index >= 0, id + " is not in the list");
            int y = 40 + ((int[]) field("rowTop"))[index] - (int) (double) (Double) field("scroll") + 10;
            if (y > 50 && y < height - 45) {
                return new int[] {width - 14 - 50, y};
            }
            move(width / 2.0, height / 2.0);
            on(() -> {
                Hands.wheel(mc, y <= 50 ? 1 : -1);
                return null;
            });
            pause(40);
        }
        throw new IllegalStateException("could not scroll to " + id);
    }

    private static AbstractWidget find(ContainerEventHandler in, String label) {
        for (GuiEventListener l : in.children()) {
            if (l instanceof AbstractWidget w && w.visible && w.active && w.getMessage().getString().equals(label)) {
                return w;
            }
            if (l instanceof ContainerEventHandler c) {
                AbstractWidget w = find(c, label);
                if (w != null) {
                    return w;
                }
            }
        }
        return null;
    }

    private static String labels(ContainerEventHandler in) {
        StringBuilder out = new StringBuilder();
        for (GuiEventListener l : in.children()) {
            if (l instanceof AbstractWidget w) {
                out.append('[').append(w.getMessage().getString()).append(']');
            }
            if (l instanceof ContainerEventHandler c) {
                out.append(labels(c));
            }
        }
        return out.toString();
    }

    private static int[] middle(AbstractWidget w) {
        return new int[] {w.getX() + w.getWidth() / 2, w.getY() + w.getHeight() / 2};
    }

    private String screenName() {
        return on(() -> mc.screen == null ? "no screen" : mc.screen.getClass().getSimpleName() + " " + labels(mc.screen));
    }

    private static String text(String key) {
        return Component.translatable(key).getString();
    }

    private static String ours(String key) {
        return com.pixelgameyt.universalkeybinds.core.UKText.tr(key).getString();
    }

    // -------------------------------------------------------------------- hands

    private void press(String label) throws Exception {
        int[] at = on(() -> {
            AbstractWidget w = mc.screen == null ? null : find(mc.screen, label);
            return w == null ? null : middle(w);
        });
        check(at != null, "no button \"" + label + "\" on " + screenName());
        click(at[0], at[1], InputConstants.MOUSE_BUTTON_LEFT);
    }

    private void move(double guiX, double guiY) throws Exception {
        on(() -> {
            var win = mc.getWindow();
            Hands.move(mc, guiX * win.getScreenWidth() / win.getGuiScaledWidth(), guiY * win.getScreenHeight() / win.getGuiScaledHeight());
            return null;
        });
        pause(60);
    }

    private void click(double guiX, double guiY, int button) throws Exception {
        move(guiX, guiY);
        on(() -> {
            Hands.button(mc, button, true);
            return null;
        });
        pause(60);
        on(() -> {
            Hands.button(mc, button, false);
            return null;
        });
        pause(150);
    }

    private void key(int key) throws Exception {
        on(() -> {
            Hands.key(mc, key, true);
            return null;
        });
        pause(60);
        on(() -> {
            Hands.key(mc, key, false);
            return null;
        });
        pause(60);
    }

    private void type(String text) {
        on(() -> {
            Hands.text(mc, text);
            return null;
        });
    }

    /** Takes a screenshot with the game's own key and gives the file a name. */
    private void shot(String name) throws Exception {
        Path folder = Files.createDirectories(dir.resolve("screenshots"));
        Set<Path> before = list(folder);
        key(InputConstants.KEY_F2);
        Path[] made = new Path[1];
        until("the screenshot " + name, 15, () -> {
            for (Path p : list(folder)) {
                if (!before.contains(p)) {
                    made[0] = p;
                }
            }
            return made[0] != null;
        });
        pause(700);
        Files.move(made[0], folder.resolve(name + ".png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private static Set<Path> list(Path folder) {
        try (Stream<Path> s = Files.list(folder)) {
            return new HashSet<>(s.toList());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    // -------------------------------------------------------------------- waiting

    /** Runs a step on the render thread and waits for it. */
    private <T> T on(Supplier<T> step) {
        if (mc.isSameThread()) {
            return step.get();
        }
        try {
            return mc.submit(step).get(60, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e.getCause() == null ? e.toString() : e.getCause().toString(), e);
        }
    }

    private void until(String what, int seconds, Supplier<Boolean> done) throws Exception {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (!done.get()) {
            check(System.currentTimeMillis() < end, "waited " + seconds + " seconds for " + what
                    + (mc == null ? "" : ", the screen is " + screenName()));
            pause(100);
        }
    }

    private static void pause(long millis) throws InterruptedException {
        Thread.sleep(millis);
    }

    private static void check(boolean ok, String problem) {
        if (!ok) {
            throw new IllegalStateException(problem);
        }
    }

    private void note(String line) {
        LOGGER.info(line);
        notes.add(line);
    }
}
