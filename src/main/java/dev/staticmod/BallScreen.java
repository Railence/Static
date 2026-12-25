package dev.staticmod;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * An invisible screen over the game. While it is open the camera does not move, so the
 * finger can drag or tap the ball. The ball itself is drawn and handled by StaticClient.
 */
class BallScreen extends Screen {
    BallScreen() {
        super(Component.literal("Static ball"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // no blur or dimming: the game stays visible
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, "Drag or tap the ball. Tap elsewhere to play.", width / 2, 24, 0xFFFFFFFF);
    }

    /** Only reached when the touch was not on the ball. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        onClose();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (StaticClient.openKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
