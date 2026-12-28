package dev.staticmod.ui;

/**
 * Decides what a tap means while the pop-up beside the ball is open. The pop-up is opened by a
 * finger that is still resting on the ball, and lifting that finger can reach the game as a
 * click. That click must not close what it has just opened.
 */
public final class PopupTaps {
    /** A tap away from the ball and the buttons. */
    public static final int CLOSE = -1;
    /** A tap that does nothing: on the ball, or the end of the opening hold. */
    public static final int IGNORE = -2;
    /** The same extra touch area the ball has when it is grabbed. */
    private static final int REACH = 10;
    /** The click for a lifted finger may arrive a moment after the finger is gone. */
    private static final long SETTLE_MS = 200;

    private boolean fingerDown;
    private long liftedAt = -SETTLE_MS;
    private int pressed = IGNORE;

    public PopupTaps(boolean openedByFinger) {
        fingerDown = openedByFinger;
    }

    /** A button's number, CLOSE, or IGNORE for the ball. */
    public static int target(BallMenu menu, int ballX, int ballY, int size, double px, double py) {
        int button = menu.hit(px, py);
        if (button >= 0) {
            return button;
        }
        boolean ball = px >= ballX - REACH && py >= ballY - REACH
                && px < ballX + size + REACH && py < ballY + size + REACH;
        return ball ? IGNORE : CLOSE;
    }

    /** Tell it whether the finger that opened the pop-up is still touching. */
    public void finger(boolean stillDown, long now) {
        if (fingerDown && !stillDown) {
            fingerDown = false;
            liftedAt = now;
        }
    }

    public void down(int target, long now) {
        pressed = fingerDown || now - liftedAt < SETTLE_MS ? IGNORE : target;
    }

    /** What the finished tap does. A release without its own press does nothing. */
    public int up(int target) {
        int chosen = target == pressed ? target : IGNORE;
        pressed = IGNORE;
        return chosen;
    }

    /** The button under the finger, or -1. */
    public int pressed() {
        return pressed >= 0 ? pressed : -1;
    }
}
