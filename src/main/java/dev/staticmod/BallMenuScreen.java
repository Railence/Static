package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.staticmod.ui.BallMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The small menu beside the ball. A tap anywhere else closes it. */
class BallMenuScreen extends Screen {
    private static final int SLIDE_MS = 200;
    private final Screen parent;
    /** Where this press started; -2 until one does, so the lifting of the opening hold is ignored. */
    private int pressed = -2;
    private long opened;
    /** Looked up once, not every frame. */
    private String key = "";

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
        long now = System.currentTimeMillis();
        if (opened == 0) {
            opened = now;
            key = KeyActions.label(minecraft);
            Sounds.play(minecraft, "open");
        }
        boolean still = Settings.INSTANCE.get("ui.motion", 1) <= 0;
        double open = still ? 1 : Math.min(1, (now - opened) / (double) SLIDE_MS);
        place().draw(new McCanvas(g), key, pressed, open);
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
            Sounds.play(minecraft, chosen >= 0 ? "tap" : "close");
            onClose();
            if (chosen >= 0) {
                StaticClient.run(minecraft, chosen + 1);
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
