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
    private double lastX;
    private double lastY;
    private long lastTouch;
    private boolean tapped;

    PlayTouch(FloatingBall ball) {
        this.ball = ball;
    }

    /** True while Static steers the camera, so the launcher's mouse movement is ignored. */
    public boolean ownsCamera() {
        return Touch.connected && System.currentTimeMillis() - lastTouch < 150;
    }

    boolean takeTap() {
        boolean result = tapped;
        tapped = false;
        return result;
    }

    /** Called once every frame. */
    public void frame(Minecraft client) {
        if (!Touch.connected) {
            return;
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
        }

        for (Touch.Finger finger : fingers) {
            double px = finger.x() * width;
            double py = finger.y() * height;
            if (!known.contains(finger.serial())) {
                // a new finger: decide its job once
                if (ballFinger == -1 && ball.onBall(px, py, width, height)) {
                    ballFinger = finger.serial();
                    ball.grab(px, py, width, height);
                } else if (lookFinger == -1) {
                    lookFinger = finger.serial();
                    lastX = finger.x();
                    lastY = finger.y();
                }
            }
            if (finger.serial() == ballFinger) {
                ball.dragTo(px, py, width, height);
            } else if (finger.serial() == lookFinger) {
                look(client, finger.x() - lastX, finger.y() - lastY);
                lastX = finger.x();
                lastY = finger.y();
            }
        }
        known.clear();
        known.addAll(present);
    }

    /** Turns the camera like a mouse would, using the game's sensitivity setting. */
    private void look(Minecraft client, double shareX, double shareY) {
        double s = client.options.sensitivity().get() * 0.6 + 0.2;
        double scale = s * s * s * 8.0;
        client.player.turn(shareX * client.getWindow().getScreenWidth() * scale,
                shareY * client.getWindow().getScreenHeight() * scale);
    }
}
