package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.staticmod.ui.BallMenu;
import dev.staticmod.ui.PopupTaps;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The small menu beside the ball. It stays open until a tap away from it and the ball. */
class BallMenuScreen extends Screen {
    private static final int SLIDE_MS = 200;
    /** If the launcher never says the opening finger lifted, stop waiting for it. */
    private static final long WAIT_MS = 10_000;
    private final Screen parent;
    /** The fingers touching when this opened, one of which is holding the ball. */
    private final List<Long> openers = new ArrayList<>();
    private final long created = System.currentTimeMillis();
    private final PopupTaps taps;
    private long opened;
    /** Looked up once, not every frame. */
    private String key = "";

    BallMenuScreen(Screen parent) {
        super(Component.literal("Static ball menu"));
        this.parent = parent;
        for (Touch.Finger finger : Touch.fingers()) {
            openers.add(finger.serial());
        }
        taps = new PopupTaps(!openers.isEmpty());
    }

    private void watchFingers(long now) {
        boolean down = false;
        for (long serial : openers) {
            down |= Touch.finger(serial) != null;
        }
        taps.finger(down && now - created < WAIT_MS, now);
    }

    private int target(MouseButtonEvent event) {
        return PopupTaps.target(place(), StaticClient.ball.left(width), StaticClient.ball.top(height),
                FloatingBall.diameter(), event.x(), event.y());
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
        watchFingers(now);
        boolean still = Settings.INSTANCE.get("ui.motion", 1) <= 0;
        double open = still ? 1 : Math.min(1, (now - opened) / (double) SLIDE_MS);
        place().draw(new McCanvas(g), key, taps.pressed(), open, still ? -1 : now - opened);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            long now = System.currentTimeMillis();
            watchFingers(now);
            taps.down(target(event), now);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return true;
        }
        int chosen = taps.up(target(event));
        if (chosen != PopupTaps.IGNORE) {
            Sounds.play(minecraft, chosen >= 0 ? "tap" : "close");
            onClose();
            if (chosen == 2) {
                minecraft.gui.setScreen(new ShortcutScreen(parent));
            } else if (chosen >= 0) {
                StaticClient.run(minecraft, chosen + 1);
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
