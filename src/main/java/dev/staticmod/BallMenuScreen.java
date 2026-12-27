package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.staticmod.ui.BallMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The small menu beside the ball. A tap anywhere else closes it. */
class BallMenuScreen extends Screen {
    private final Screen parent;
    /** Where this press started; -2 until one does, so the lifting of the opening hold is ignored. */
    private int pressed = -2;

    BallMenuScreen(Screen parent) {
        super(Component.literal("Static ball menu"));
        this.parent = parent;
    }

    private BallMenu place() {
        return BallMenu.beside(StaticClient.ball.left(width), StaticClient.ball.top(height),
                FloatingBall.diameter(), width, height);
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
        StaticClient.ball.draw(g, width, height, false);
        place().draw(new McCanvas(g), KeyActions.label(minecraft), pressed);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            pressed = place().hit(event.x(), event.y());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || pressed == -2) {
            return true;
        }
        int chosen = place().hit(event.x(), event.y());
        if (chosen == pressed) {
            onClose();
            if (chosen >= 0) {
                StaticClient.comingSoon(minecraft, chosen + 1);
            }
        }
        pressed = -2;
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
