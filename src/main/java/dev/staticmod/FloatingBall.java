package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The draggable ball. Its place is stored as a share (0 to 1) of the screen. */
class FloatingBall {
    enum Release { NOT_OURS, DRAGGED, TAP }

    /** Small, Normal, Large, Huge; tools/make_logo.py makes a picture for each. */
    private static final int[] SIZES = {24, 30, 36, 44};
    /** Extra touch area around the ball, on every side. */
    private static final int TOUCH_PADDING = 10;
    /** A finger that stays this close to where it landed was tapping, not dragging. */
    private static final int TAP_SLOP = 4;
    /** One picture per size and GUI scale, made once so drawing creates nothing. */
    private static final Identifier[][] PICTURES = new Identifier[SIZES.length][4];

    static {
        for (int i = 0; i < SIZES.length; i++) {
            for (int scale = 1; scale <= 4; scale++) {
                PICTURES[i][scale - 1] = Identifier.fromNamespaceAndPath("static",
                        "textures/gui/ball_" + SIZES[i] * scale + ".png");
            }
        }
    }

    private double shareX = 0.0;
    private double shareY = 0.4;
    private boolean held;
    private boolean moved;
    private double startX;
    private double startY;
    private double offsetX;
    private double offsetY;
    private double startShareX;
    private double startShareY;

    FloatingBall() {
        shareX = clamp(Settings.INSTANCE.get("ballX", 0.0), 1);
        shareY = clamp(Settings.INSTANCE.get("ballY", 0.4), 1);
    }

    private static double clamp(double value, double max) {
        return Math.max(0, Math.min(value, max));
    }

    private static int sizeIndex() {
        int index = (int) Settings.INSTANCE.get("ball.size", 1);
        return Math.max(0, Math.min(index, SIZES.length - 1));
    }

    private static int size() {
        return SIZES[sizeIndex()];
    }

    private static boolean is(String key) {
        return Settings.INSTANCE.get(key, 0) > 0;
    }

    void resetPosition() {
        shareX = 0.0;
        shareY = 0.4;
        save();
    }

    private int x(int width) {
        return (int) Math.round(shareX * (width - size()));
    }

    private int y(int height) {
        return (int) Math.round(shareY * (height - size()));
    }

    /** faded is used while playing, so the ball does not block the view. */
    void draw(GuiGraphicsExtractor graphics, int width, int height, boolean faded) {
        if (faded && is("ball.hide")) {
            return;
        }
        int opacity = held || touched ? 100
                : (int) Settings.INSTANCE.get(faded ? "ball.opacity" : "ball.menuOpacity", faded ? 65 : 100);
        int scale = Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
        int index = sizeIndex();
        int size = SIZES[index];
        int picture = size * Math.min(scale, 4);
        int pixels = size * scale;
        // placed in real screen pixels, so it glides instead of stepping by GUI pixels
        graphics.pose().pushMatrix();
        graphics.pose().scale(1f / scale);
        graphics.blit(RenderPipelines.GUI_TEXTURED, PICTURES[index][Math.min(scale, 4) - 1],
                (int) Math.round(shareX * (width - size) * scale),
                (int) Math.round(shareY * (height - size) * scale),
                0, 0, pixels, pixels, picture, picture, picture, picture, (opacity * 255 / 100) << 24 | 0xFFFFFF);
        graphics.pose().popMatrix();
    }

    private boolean touched;

    boolean onBall(double px, double py, int width, int height) {
        if (is("ball.hide")) {
            return false;
        }
        double insideX = px - x(width);
        double insideY = py - y(height);
        return insideX >= -TOUCH_PADDING && insideY >= -TOUCH_PADDING
                && insideX < size() + TOUCH_PADDING && insideY < size() + TOUCH_PADDING;
    }

    /** A finger landed on the ball while playing. */
    void grab(double px, double py, int width, int height) {
        touched = true;
        moved = false;
        startX = px;
        startY = py;
        startShareX = shareX;
        startShareY = shareY;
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
            putBack();
            return true;
        }
        save();
        return false;
    }

    void stopTouch() {
        touched = false;
    }

    /** The ball follows from the very first movement. */
    private void move(double px, double py, int width, int height) {
        if (Math.abs(px - startX) > TAP_SLOP || Math.abs(py - startY) > TAP_SLOP) {
            moved = true;
        }
        if (!is("ball.lock")) {
            shareX = clamp((px - offsetX) / Math.max(1, width - size()), 1);
            shareY = clamp((py - offsetY) / Math.max(1, height - size()), 1);
        }
    }

    /** A tap must not nudge the ball. */
    private void putBack() {
        shareX = startShareX;
        shareY = startShareY;
    }

    boolean press(MouseButtonEvent event, int width, int height) {
        held = false;
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        double insideX = event.x() - x(width);
        double insideY = event.y() - y(height);
        if (insideX < -TOUCH_PADDING || insideY < -TOUCH_PADDING
                || insideX >= size() + TOUCH_PADDING || insideY >= size() + TOUCH_PADDING) {
            return false;
        }
        held = true;
        moved = false;
        startX = event.x();
        startY = event.y();
        startShareX = shareX;
        startShareY = shareY;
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
            putBack();
            return Release.TAP;
        }
        save();
        return Release.DRAGGED;
    }

    private void save() {
        if (is("ball.snap")) {
            shareX = shareX < 0.5 ? 0 : 1;
        }
        Settings.INSTANCE.set("ballX", shareX);
        Settings.INSTANCE.set("ballY", shareY);
        Settings.INSTANCE.save();
    }
}
