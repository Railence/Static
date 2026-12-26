package dev.staticmod.ui;

/** How the floating ball looks: a white glass ring around a blue centre. */
public final class BallArt {
    private BallArt() {
    }

    public static void draw(Canvas c, int x, int y, int size, boolean active, boolean faded) {
        int alpha = faded && !active ? 0xA8 : 0xFF;
        for (int i = 2; i >= 1; i--) {
            Shapes.circle(c, x - i, y - i + 1, size + 2 * i, color(alpha / 14, 0x0B2A5C), color(alpha / 14, 0x0B2A5C));
        }
        Shapes.circle(c, x, y, size, color(alpha * 9 / 10, 0xFFFFFF), color(alpha * 8 / 10, 0xD6E8FF));
        int inner = size - 8;
        Shapes.circle(c, x + 4, y + 4, inner, color(alpha, 0x56AEFF), color(alpha, 0x2F7DF0));
        int dot = active ? 12 : 8;
        Shapes.circle(c, x + (size - dot) / 2, y + (size - dot) / 2, dot, color(alpha, 0xFFFFFF), color(alpha, 0xDDEBFF));
    }

    private static int color(int alpha, int rgb) {
        return (alpha << 24) | rgb;
    }
}
