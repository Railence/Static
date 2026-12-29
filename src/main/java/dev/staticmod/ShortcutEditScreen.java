package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.staticmod.ui.ShortcutEditor;
import dev.staticmod.ui.Shortcuts;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Connects the shortcut editor to the game. Only the typing uses the game's own text fields,
 * so every launcher's keyboard works. They are not drawn: the editor writes their text itself,
 * in Static's font.
 */
class ShortcutEditScreen extends Screen implements ShortcutEditor.Host {
    private final Screen parent;
    private final ShortcutEditor editor;
    private EditBox name;
    private EditBox message;

    ShortcutEditScreen(Screen parent, int slot) {
        super(Component.literal("Static shortcuts"));
        this.parent = parent;
        this.editor = new ShortcutEditor(Settings.INSTANCE, this, slot);
    }

    @Override
    protected void init() {
        editor.resize(width, height);
        name = field("name", 24);
        message = field("text", Shortcuts.MAX_MESSAGE);
    }

    private EditBox field(String what, int length) {
        ShortcutEditor.Area a = editor.field(what);
        if (a == null) {
            return null;
        }
        String key = Shortcuts.setting(editor.slot(), what);
        EditBox box = new EditBox(font, a.x() + 7, a.y() + 5, a.w() - 14, 10, Component.literal(what));
        box.setMaxLength(length);
        box.setValue(Settings.INSTANCE.text(key, ""));
        box.setResponder(value -> Settings.INSTANCE.setText(key, value));
        addWidget(box);
        return box;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) {
            extractPanorama(g, delta);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        String focused = name != null && name.isFocused() ? "name"
                : message != null && message.isFocused() ? "text" : null;
        McCanvas canvas = new McCanvas(g);
        editor.draw(canvas, focused);
        typing(canvas, "name", name);
        typing(canvas, "text", message);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void typing(McCanvas canvas, String what, EditBox box) {
        if (box != null) {
            boolean blink = System.currentTimeMillis() / 500 % 2 == 0;
            editor.typing(canvas, what, box.getValue(), box.getCursorPosition(), box.isFocused() && blink);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(event, doubleClick);
        }
        // the whole frame of a field picks it, not only the thin line of text
        for (String what : new String[] {"name", "text"}) {
            ShortcutEditor.Area a = editor.field(what);
            EditBox box = what.equals("name") ? name : message;
            if (a != null && box != null && a.has(event.x(), event.y())) {
                setFocused(box);
                return true;
            }
        }
        setFocused(null);
        editor.down(event.x(), event.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            editor.up(event.x(), event.y());
        }
        return true;
    }

    @Override
    public List<String> keyNames() {
        return KeyActions.labels(minecraft);
    }

    @Override
    public List<String> keyIds() {
        return KeyActions.allIds(minecraft);
    }

    @Override
    public void close() {
        onClose();
    }

    @Override
    public void moveButtons() {
        minecraft.gui.setScreen(new HudEditScreen(this));
    }

    @Override
    public void refresh() {
        setFocused(null);
        rebuildWidgets();
    }

    @Override
    public void sound(String sound) {
        Sounds.play(minecraft, sound);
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
