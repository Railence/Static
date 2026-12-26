package dev.staticmod.ui;

/** How the floating ball looks: the Static logo in a circle. */
public final class BallArt {
    private BallArt() {
    }

    /** opacity is 0 to 100. */
    public static void draw(Canvas c, int x, int y, int size, boolean active, int opacity) {
        if (active) {
            Shapes.circle(c, x - 3, y - 3, size + 6, 0x66FFFFFF, 0x66FFFFFF);
        }
        c.image("ball", x, y, size, active ? 0xFF : opacity * 255 / 100);
    }
}
