package dev.staticmod.ui;

/** How the floating ball looks: the Static logo in a circle. */
public final class BallArt {
    private BallArt() {
    }

    public static void draw(Canvas c, int x, int y, int size, boolean active, boolean faded) {
        int alpha = faded && !active ? 0xA8 : 0xFF;
        if (active) {
            Shapes.circle(c, x - 3, y - 3, size + 6, 0x66FFFFFF, 0x66FFFFFF);
        }
        c.image("ball", x, y, size, alpha);
    }
}
