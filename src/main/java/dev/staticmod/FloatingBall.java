package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.staticmod.ui.Hold;
import dev.staticmod.ui.Theme;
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
    private static final int TAP_SLOP = 6;
    /** One picture per size and GUI scale, made once so drawing creates nothing. */
    private static final Identifier[][] PICTURES = new Identifier[SIZES.length][4];

    /** The dots of the ring that fills while the ball is held, clockwise from the top. */
    private static final int DOTS = 20;
    private static final double[] DOT_X = new double[DOTS];
    private static final double[] DOT_Y = new double[DOTS];

    static {
        for (int i = 0; i < DOTS; i++) {
            double angle = Math.PI * 2 * i / DOTS - Math.PI / 2;
            DOT_X[i] = Math.cos(angle);
            DOT_Y[i] = Math.sin(angle);
        }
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
    private final Hold hold = new Hold();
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
        double progress = holdProgress();
        if (progress > 0) {
            ring(graphics, width, height, scale, progress);
        }
    }

    /** Beside a screen edge only the dots that fit are used, so the ring still fills fully. */
    private void ring(GuiGraphicsExtractor graphics, int width, int height, int scale, double progress) {
        int size = size();
        double middleX = (shareX * (width - size) + size / 2.0) * scale;
        double middleY = (shareY * (height - size) + size / 2.0) * scale;
        double radius = (size / 2.0 + 5) * scale;
        int dot = Math.max(1, (3 * scale) / 2);
        int fits = 0;
        for (int i = 0; i < DOTS; i++) {
            if (onScreen(middleX + DOT_X[i] * radius, middleY + DOT_Y[i] * radius, dot, width * scale, height * scale)) {
                fits++;
            }
        }
        int lit = (int) Math.ceil(progress * fits);
        graphics.pose().pushMatrix();
        graphics.pose().scale(1f / scale);
        for (int i = 0; i < DOTS; i++) {
            double x = middleX + DOT_X[i] * radius;
            double y = middleY + DOT_Y[i] * radius;
            if (!onScreen(x, y, dot, width * scale, height * scale)) {
                continue;
            }
            int left = (int) Math.round(x - dot / 2.0);
            int top = (int) Math.round(y - dot / 2.0);
            graphics.fill(left, top, left + dot, top + dot, lit-- > 0 ? Theme.ACCENT : 0x80000000);
        }
        graphics.pose().popMatrix();
    }

    private static boolean onScreen(double x, double y, int dot, int width, int height) {
        return x >= dot / 2.0 && y >= dot / 2.0 && x <= width - dot / 2.0 && y <= height - dot / 2.0;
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
        hold.start(System.currentTimeMillis());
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
        if (hold.fired()) {
            return false; // the hold already did its job
        }
        if (!hold.hasMoved()) {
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
        if (hold.fired()) {
            return;
        }
        if (Math.abs(px - startX) > TAP_SLOP || Math.abs(py - startY) > TAP_SLOP) {
            hold.moved();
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

    private static long holdMillis() {
        return 100L * Math.max(5, Math.min(50, (int) Settings.INSTANCE.get("ball.holdTime", 10)));
    }

    /** True once, when a finger has rested on the ball long enough and an action is chosen. */
    boolean holdDue() {
        if (!(held || touched) || !is("ball.hold") || !hold.due(System.currentTimeMillis(), holdMillis())) {
            return false;
        }
        putBack();
        return true;
    }

    /** How full the ring around the ball is, 0 to 1. */
    double holdProgress() {
        return (held || touched) && is("ball.hold")
                ? hold.progress(System.currentTimeMillis(), holdMillis()) : 0;
    }

    /** The screen under a press went away, so its release will never come. */
    void cancelPress() {
        held = false;
    }

    int left(int width) {
        return x(width);
    }

    int top(int height) {
        return y(height);
    }

    static int diameter() {
        return size();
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
        hold.start(System.currentTimeMillis());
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
        if (hold.fired()) {
            return Release.DRAGGED;
        }
        if (!hold.hasMoved()) {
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
