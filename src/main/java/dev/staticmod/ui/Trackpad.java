package dev.staticmod.ui;

/**
 * A virtual mouse worked by one finger, the way DroidBridge's works: the cursor follows every
 * movement, and a tap that stayed in place clicks where the cursor is. As there, dragging needs
 * the launcher's own mouse button.
 */
public final class Trackpad {
    /** What the game's mouse has to do. */
    public interface Mouse {
        void move(double x, double y);

        void button(boolean down);
    }

    /** How far a finger may wobble and still be tapping, as a part of the screen height. */
    private static final double SLOP = 0.022;

    private final Mouse mouse;
    private double width = 1;
    private double height = 1;
    private double speed = 1;
    private double x;
    private double y;
    private long finger = -1;
    private double downX;
    private double downY;
    private double lastX;
    private double lastY;
    private boolean moved;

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
    public void down(long id, double shareX, double shareY) {
        if (finger != -1) {
            return; // one finger works the mouse
        }
        finger = id;
        downX = lastX = shareX;
        downY = lastY = shareY;
        moved = false;
    }

    public void move(long id, double shareX, double shareY) {
        if (id != finger) {
            return;
        }
        if (Math.hypot((shareX - downX) * width / height, shareY - downY) > SLOP) {
            moved = true;
        }
        x = clamp(x + (shareX - lastX) * width * speed, width);
        y = clamp(y + (shareY - lastY) * height * speed, height);
        lastX = shareX;
        lastY = shareY;
        mouse.move(x, y);
    }

    public void up(long id) {
        if (id != finger) {
            return;
        }
        finger = -1;
        if (!moved) {
            mouse.move(x, y);
            mouse.button(true);
            mouse.button(false);
        }
    }

    /** Lets go without clicking. */
    public void cancel() {
        finger = -1;
    }

    private static double clamp(double value, double size) {
        return Math.max(0, Math.min(value, Math.max(0, size - 1)));
    }
}
