package dev.staticmod;

import dev.staticmod.ui.Hud;
import dev.staticmod.ui.Shapes;
import dev.staticmod.ui.Shortcuts;
import dev.staticmod.ui.Theme;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Sets up one shortcut. It uses the game's own text fields, so every launcher's keyboard works.
 * The fields sit near the top, where an on-screen keyboard does not cover them.
 */
class ShortcutEditScreen extends Screen {
    private static final int W = 240;
    private static final int TOP = 6;
    private static final int KEYS_PER_PAGE = 15;
    private final Screen parent;
    private final int slot;
    /** The page of the key list, or -1 while it is closed. */
    private int keyPage = -1;

    ShortcutEditScreen(Screen parent, int slot) {
        super(Component.literal("Static shortcut"));
        this.parent = parent;
        this.slot = slot;
    }

    private int left() {
        return (width - W) / 2;
    }

    private void button(String text, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 20).build());
    }

    private void field(String what, int y, int length) {
        EditBox box = new EditBox(font, left() + 50, y, W - 50, 18, Component.literal(what));
        box.setMaxLength(length);
        box.setValue(Settings.INSTANCE.text(Shortcuts.setting(slot, what), ""));
        box.setResponder(value -> Settings.INSTANCE.setText(Shortcuts.setting(slot, what), value));
        addRenderableWidget(box);
    }

    private void set(String what, double value) {
        Settings.INSTANCE.set(what, value);
        Settings.INSTANCE.save();
        rebuildWidgets();
    }

    @Override
    protected void init() {
        int x = left();
        if (keyPage >= 0) {
            keyList(x);
            return;
        }
        Settings settings = Settings.INSTANCE;
        int type = Shortcuts.type(settings, slot);
        button("Does: " + Shortcuts.TYPES[type], x, TOP + 16, W,
                () -> set(Shortcuts.setting(slot, "type"), (type + 1) % Shortcuts.TYPES.length));
        if (type != Shortcuts.EMPTY) {
            field("name", TOP + 40, 24);
            if (type == Shortcuts.KEY) {
                button("Key: " + settings.text(Shortcuts.setting(slot, "keylabel"), "Esc"), x, TOP + 62, W, () -> {
                    keyPage = 0;
                    rebuildWidgets();
                });
            } else {
                field("text", TOP + 63, Shortcuts.MAX_MESSAGE);
            }
            String hud = "hud." + Hud.KEYS[Hud.FIRST_SHORTCUT + slot] + ".";
            int color = Math.max(0, (int) settings.get(hud + "color", 0)) % Hud.COLOR_NAMES.length;
            button("Color: " + Hud.COLOR_NAMES[color], x, TOP + 100, W / 2 - 2,
                    () -> set(hud + "color", (color + 1) % Hud.COLOR_NAMES.length));
            boolean shown = settings.get(hud + "on", 0) > 0;
            button("On Screen: " + (shown ? "Yes" : "No"), x + W / 2 + 2, TOP + 100, W / 2 - 2,
                    () -> set(hud + "on", shown ? 0 : 1));
            button("Move Button", x, TOP + 124, W / 2 - 2,
                    () -> minecraft.gui.setScreen(new HudEditScreen(this)));
        }
        button("Done", x + W / 2 + 2, TOP + 124, W / 2 - 2, this::onClose);
    }

    private void keyList(int x) {
        List<String> names = KeyActions.labels(minecraft);
        List<String> ids = KeyActions.allIds(minecraft);
        int pages = (names.size() + KEYS_PER_PAGE - 1) / KEYS_PER_PAGE;
        keyPage = Math.floorMod(keyPage, pages);
        int each = (W - 4) / 3;
        for (int i = 0; i < KEYS_PER_PAGE && keyPage * KEYS_PER_PAGE + i < names.size(); i++) {
            int k = keyPage * KEYS_PER_PAGE + i;
            button(names.get(k), x + (i % 3) * (each + 2), TOP + 16 + (i / 3) * 22, each, () -> {
                Settings.INSTANCE.setText(Shortcuts.setting(slot, "key"), ids.get(k));
                Settings.INSTANCE.setText(Shortcuts.setting(slot, "keylabel"), names.get(k));
                Settings.INSTANCE.save();
                keyPage = -1;
                rebuildWidgets();
            });
        }
        button("<", x, TOP + 130, each, () -> {
            keyPage--;
            rebuildWidgets();
        });
        button("Back", x + each + 2, TOP + 130, each, () -> {
            keyPage = -1;
            rebuildWidgets();
        });
        button(">", x + 2 * (each + 2), TOP + 130, each, () -> {
            keyPage++;
            rebuildWidgets();
        });
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) {
            extractPanorama(g, delta);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        McCanvas c = new McCanvas(g);
        int x = left();
        Shapes.cut(c, x - 8, TOP - 4, W + 16, 158, 12, Shapes.TR | Shapes.BL, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        Shapes.cutEdge(c, x - 8, TOP - 4, W + 16, 158, 12, Shapes.TR | Shapes.BL, Theme.EDGE);
        Shapes.centered(c, keyPage >= 0 ? "Choose a Key" : "Shortcut " + (slot + 1), width / 2, TOP + 3, Theme.TEXT);
        if (keyPage < 0) {
            int type = Shortcuts.type(Settings.INSTANCE, slot);
            if (type != Shortcuts.EMPTY) {
                c.text("Name", x, TOP + 45, Theme.MUTED);
            }
            if (type == Shortcuts.SEND || type == Shortcuts.FILL) {
                c.text("Message", x, TOP + 68, Theme.MUTED);
                Shapes.centered(c, "{coords} becomes your X Y Z", width / 2, TOP + 86, Theme.FAINT);
            }
        }
        // the panel first, so the buttons and fields are on top of it
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    @Override
    public void removed() {
        Settings.INSTANCE.save();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
