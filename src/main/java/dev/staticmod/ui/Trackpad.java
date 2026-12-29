package dev.staticmod.ui;

/**
 * A virtual mouse worked by one finger, like a laptop's touchpad: slide to move the cursor,
 * tap to click where the cursor is, hold still and then slide to drag.
 */
public final class Trackpad {
    /** What the game's mouse has to do. */
    public interface Mouse {
        void move(double x, double y);

        void button(boolean down);
    }

    /** The launcher's (and Android's) usual long press time. */
    public static final long HOLD_MS = 400;
    /** How far a finger may wobble and still be tapping, as a part of the screen height. */
    private static final double SLOP = 0.022;

    private final Mouse mouse;
    private double width = 1;
    private double height = 1;
    private double speed = 1;
    private double x;
    private double y;
    private long finger = -1;
    private long since;
    private double downX;
    private double downY;
    private double lastX;
    private double lastY;
    private boolean moved;
    private boolean holding;

    public Trackpad(Mouse mouse) {
        this.mouse = mouse;
    }

    /** The screen's size in the units the cursor is counted in; speed 1 follows the finger. */
    public void size(double width, double height, double speed) {
        this.width = width;
        this.height = height;
        this.speed = speed;
        x = clamp(x, width);
        y = clamp(y, height);
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    /** Puts the cursor somewhere without the finger, for example in the middle of a new menu. */
    public void place(double toX, double toY) {
        x = clamp(toX, width);
        y = clamp(toY, height);
    }

    /** shareX and shareY are the finger's place as parts of the screen. */
    public void down(long id, double shareX, double shareY, long time) {
        if (finger != -1) {
            return; // one finger works the mouse
        }
        finger = id;
        since = time;
        downX = lastX = shareX;
        downY = lastY = shareY;
        moved = false;
        holding = false;
    }

    public void move(long id, double shareX, double shareY, long time) {
        if (id != finger) {
            return;
        }
        tick(time);
        if (!moved && Math.hypot((shareX - downX) * width / height, shareY - downY) > SLOP) {
            moved = true;
        }
        if (moved) {
            x = clamp(x + (shareX - lastX) * width * speed, width);
            y = clamp(y + (shareY - lastY) * height * speed, height);
            lastX = shareX;
            lastY = shareY;
            mouse.move(x, y);
        }
    }

    /** A finger resting long enough holds the button down, so things can be dragged. */
    public void tick(long time) {
        if (finger != -1 && !moved && !holding && time - since >= HOLD_MS) {
            holding = true;
            mouse.move(x, y);
            mouse.button(true);
        }
    }

    public void up(long id, long time) {
        if (id != finger) {
            return;
        }
        finger = -1;
        if (holding) {
            mouse.button(false);
        } else if (!moved) {
            mouse.move(x, y);
            mouse.button(true);
            mouse.button(false);
        }
    }

    /** Lets go without clicking. */
    public void cancel() {
        if (finger != -1 && holding) {
            mouse.button(false);
        }
        finger = -1;
    }

    private static double clamp(double value, double size) {
        return Math.max(0, Math.min(value, Math.max(0, size - 1)));
    }
}
