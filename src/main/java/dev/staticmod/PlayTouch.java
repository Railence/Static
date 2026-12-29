package dev.staticmod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;

/**
 * Handles fingers while playing. Each finger gets one job when it lands and keeps it until
 * it lifts: move the ball (if it landed on the ball) or look around.
 */
public final class PlayTouch {
    private final FloatingBall ball;
    private final Set<Long> known = new HashSet<>();
    private long ballFinger = -1;
    private long lookFinger = -1;
    private final HotbarTouch hotbar = new HotbarTouch();
    /** A finger resting on a shortcut button, and where it was last. */
    private long buttonFinger = -1;
    private int button;
    private int fired = -1;
    private double buttonX;
    private double buttonY;
    private final TapGestures gestures = new TapGestures();
    private double lastX;
    private double lastY;
    private long lastTouch;
    private boolean tapped;
    private double moveX;
    private double moveY;

    PlayTouch(FloatingBall ball) {
        this.ball = ball;
    }

    /** True while Static steers the camera, so the launcher's mouse movement is ignored. */
    public boolean ownsCamera() {
        return Touch.droidBridge && Touch.connected && System.currentTimeMillis() - lastTouch < 150;
    }

    boolean takeTap() {
        boolean result = tapped;
        tapped = false;
        return result;
    }

    /** The shortcut button that was just tapped, or -1. */
    int takeButton() {
        int result = fired;
        fired = -1;
        return result;
    }

    private void dropButton() {
        buttonFinger = -1;
        GameHud.pressed = -1;
    }

    /** Whole pixels of looking since the last frame. The rest is kept for later. */
    public double takeMoveX() {
        double whole = (long) moveX;
        moveX -= whole;
        return whole;
    }

    public double takeMoveY() {
        double whole = (long) moveY;
        moveY -= whole;
        return whole;
    }

    /** Called once every frame. */
    public void frame(Minecraft client) {
        if (!Touch.connected) {
            // if finger input stops, nothing must stay held down
            gestures.cancel();
            ball.stopTouch();
            ballFinger = -1;
            lookFinger = -1;
            hotbar.cancel();
            dropButton();
            return;
        }
        LookSpeed.measure(client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight(),
                client.options.guiScale().get());
        if (known.isEmpty() && Touch.idle()) {
            return; // nothing is touching, so there is nothing to work out
        }
        List<Touch.Finger> fingers = Touch.fingers();
        if (!fingers.isEmpty()) {
            lastTouch = System.currentTimeMillis();
        }
        Set<Long> present = new HashSet<>();
        for (Touch.Finger finger : fingers) {
            present.add(finger.serial());
        }

        if (client.gui.screen() != null || client.player == null) {
            // fingers used in a menu get no job when the game comes back
            known.clear();
            known.addAll(present);
            ballFinger = -1;
            lookFinger = -1;
            gestures.cancel();
            hotbar.cancel();
            dropButton();
            moveX = 0;
            moveY = 0;
            ball.stopTouch();
            return;
        }

        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();

        if (ballFinger != -1 && !present.contains(ballFinger)) {
            ballFinger = -1;
            tapped |= ball.letGo();
        }
        if (lookFinger != -1 && !present.contains(lookFinger)) {
            lookFinger = -1;
            gestures.up(client);
        }
        hotbar.lift(present);
        if (buttonFinger != -1 && !present.contains(buttonFinger)) {
            // sliding off the button before lifting cancels it
            if (GameHud.buttonAt(buttonX, buttonY) == button) {
                fired = button;
            }
            dropButton();
        }

        for (Touch.Finger finger : fingers) {
            double px = finger.x() * width;
            double py = finger.y() * height;
            if (!known.contains(finger.serial())) {
                // a new finger: decide its job once
                if (ballFinger == -1 && ball.onBall(px, py, width, height)) {
                    ballFinger = finger.serial();
                    ball.grab(px, py, width, height);
                } else if (buttonFinger == -1 && GameHud.buttonAt(px, py) >= 0) {
                    buttonFinger = finger.serial();
                    button = GameHud.buttonAt(px, py);
                    GameHud.pressed = button;
                } else if (!Touch.droidBridge) {
                    // other launchers still handle tapping and looking themselves
                    continue;
                } else if (onHotbar(px, py, width, height)) {
                    // DroidBridge's own hotbar tapping is off in this mode, so do it here
                    hotbar.down(client, finger.serial(), slot(px, width));
                } else if (lookFinger == -1) {
                    lookFinger = finger.serial();
                    lastX = finger.x();
                    lastY = finger.y();
                    gestures.down(finger.x(), finger.y());
                }
            }
            if (finger.serial() == hotbar.finger() && onHotbar(px, py, width, height)) {
                hotbar.slide(client, slot(px, width));
            }
            if (finger.serial() == ballFinger) {
                ball.dragTo(px, py, width, height);
            } else if (finger.serial() == buttonFinger) {
                buttonX = px;
                buttonY = py;
            } else if (finger.serial() == lookFinger) {
                look(finger.x() - lastX, finger.y() - lastY);
                lastX = finger.x();
                lastY = finger.y();
                gestures.move(client, finger.x(), finger.y(), (double) width / height);
            }
        }
        known.clear();
        known.addAll(present);
    }

    /**
     * Called just before the ball is drawn: the finger may have moved since the start of the
     * frame, and this puts the ball at its newest place.
     */
    void followBall(int width, int height) {
        if (ballFinger == -1) {
            return;
        }
        Touch.Finger finger = Touch.finger(ballFinger);
        if (finger != null) {
            ball.dragTo(finger.x() * width, finger.y() * height, width, height);
        }
    }

    private static boolean onHotbar(double px, double py, int width, int height) {
        return px >= width / 2 - 91 && px < width / 2 + 91 && py >= height - 23;
    }

    private static int slot(double px, int width) {
        return Math.max(0, Math.min(8, (int) Math.floor((px - (width / 2 - 90)) / 20)));
    }

    /** Collects finger movement in screen pixels, the same unit a mouse reports. */
    private void look(double shareX, double shareY) {
        moveX += LookSpeed.moveX(shareX);
        moveY += LookSpeed.moveY(shareY);
    }
}
