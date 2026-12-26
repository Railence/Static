package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.staticmod.ui.BallArt;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

/** The draggable ball. Its place is stored as a share (0 to 1) of the screen. */
class FloatingBall {
    enum Release { NOT_OURS, DRAGGED, TAP }

    private static final int SIZE = 30;
    /** Extra touch area around the ball, on every side. */
    private static final int TOUCH_PADDING = 10;
    private static final int DRAG_START = 4;
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("static.properties");

    private double shareX = 0.0;
    private double shareY = 0.4;
    private boolean held;
    private boolean moved;
    private double startX;
    private double startY;
    private double offsetX;
    private double offsetY;

    FloatingBall() {
        shareX = clamp(Settings.INSTANCE.get("ballX", 0.0), 1);
        shareY = clamp(Settings.INSTANCE.get("ballY", 0.4), 1);
    }

    private static double clamp(double value, double max) {
        return Math.max(0, Math.min(value, max));
    }

    private int x(int width) {
        return (int) Math.round(shareX * (width - SIZE));
    }

    private int y(int height) {
        return (int) Math.round(shareY * (height - SIZE));
    }

    /** faded is used while playing, so the ball does not block the view. */
    void draw(GuiGraphicsExtractor graphics, int width, int height, boolean faded) {
        BallArt.draw(new McCanvas(graphics), x(width), y(height), SIZE, held || touched, faded);
    }

    private boolean touched;

    boolean onBall(double px, double py, int width, int height) {
        double insideX = px - x(width);
        double insideY = py - y(height);
        return insideX >= -TOUCH_PADDING && insideY >= -TOUCH_PADDING
                && insideX < SIZE + TOUCH_PADDING && insideY < SIZE + TOUCH_PADDING;
    }

    /** A finger landed on the ball while playing. */
    void grab(double px, double py, int width, int height) {
        touched = true;
        moved = false;
        startX = px;
        startY = py;
        offsetX = px - x(width);
        offsetY = py - y(height);
    }

    void dragTo(double px, double py, int width, int height) {
        move(px, py, width, height);
    }

    /** The finger left the ball. Returns true if it was a tap. */
    boolean letGo() {
        touched = false;
        if (!moved) {
            return true;
        }
        save();
        return false;
    }

    void stopTouch() {
        touched = false;
    }

    private void move(double px, double py, int width, int height) {
        if (Math.abs(px - startX) > DRAG_START || Math.abs(py - startY) > DRAG_START) {
            moved = true;
        }
        if (moved) {
            shareX = clamp((px - offsetX) / Math.max(1, width - SIZE), 1);
            shareY = clamp((py - offsetY) / Math.max(1, height - SIZE), 1);
        }
    }

    boolean press(MouseButtonEvent event, int width, int height) {
        held = false;
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        double insideX = event.x() - x(width);
        double insideY = event.y() - y(height);
        if (insideX < -TOUCH_PADDING || insideY < -TOUCH_PADDING
                || insideX >= SIZE + TOUCH_PADDING || insideY >= SIZE + TOUCH_PADDING) {
            return false;
        }
        held = true;
        moved = false;
        startX = event.x();
        startY = event.y();
        offsetX = insideX;
        offsetY = insideY;
        return true;
    }

    boolean drag(MouseButtonEvent event, int width, int height) {
        if (!held) {
            return false;
        }
        move(event.x(), event.y(), width, height);
        return true;
    }

    Release release(MouseButtonEvent event) {
        if (!held || event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return Release.NOT_OURS;
        }
        held = false;
        if (!moved) {
            return Release.TAP;
        }
        save();
        return Release.DRAGGED;
    }

    private void save() {
        Settings.INSTANCE.set("ballX", shareX);
        Settings.INSTANCE.set("ballY", shareY);
        Settings.INSTANCE.save();
    }
}
