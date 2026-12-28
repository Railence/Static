package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.staticmod.ui.ShortcutGrid;
import dev.staticmod.ui.Shortcuts;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** All shortcuts at once: tap one to use it, or switch to editing. */
class ShortcutScreen extends Screen {
    private final Screen parent;
    private boolean editing;
    private int pressed = ShortcutGrid.NOTHING;

    ShortcutScreen(Screen parent) {
        super(Component.literal("Static shortcuts"));
        this.parent = parent;
    }

    private ShortcutGrid grid() {
        return ShortcutGrid.centred(width, height);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) {
            extractPanorama(g, delta);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        grid().draw(new McCanvas(g), Settings.INSTANCE, editing, pressed);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            pressed = grid().hit(event.x(), event.y());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        int hit = grid().hit(event.x(), event.y());
        int chosen = hit == pressed ? hit : ShortcutGrid.NOTHING;
        pressed = ShortcutGrid.NOTHING;
        if (chosen == ShortcutGrid.OUTSIDE || chosen == ShortcutGrid.CLOSE) {
            Sounds.play(minecraft, "close");
            onClose();
        } else if (chosen == ShortcutGrid.EDIT) {
            editing = !editing;
            Sounds.play(minecraft, "tap");
        } else if (chosen >= 0) {
            if (editing || Shortcuts.type(Settings.INSTANCE, chosen) == Shortcuts.EMPTY) {
                Sounds.play(minecraft, "tap");
                minecraft.gui.setScreen(new ShortcutEditScreen(this, chosen));
            } else {
                // in a world everything closes, so the shortcut acts on the game
                minecraft.gui.setScreen(minecraft.player == null ? parent : null);
                ShortcutActions.run(minecraft, chosen);
            }
        }
        return true;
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
