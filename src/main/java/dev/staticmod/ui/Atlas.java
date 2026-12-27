package dev.staticmod.ui;

/**
 * Where each smooth circle sits inside textures/gui/shapes.png. Drawing corners from a
 * picture takes a few steps per shape; drawing them pixel by pixel made the game lag.
 * After changing this file run tools/MakeAtlas.java to rebuild the picture.
 */
public final class Atlas {
    public static final int MAX_RADIUS = 48;
    public static final int WIDTH = 1024;
    public static final int HEIGHT = 1152;
    /** Kind 0 is a filled circle, 1 and 2 are rings that many pixels wide. */
    public static final int RINGS = 3;
    /** A filled cut corner (45 degrees), and the two pixel wide line along one. */
    public static final int CUT = 3;
    public static final int CUT_EDGE = 4;
    public static final int KINDS = 5;

    private static final int[][][] PLACES = new int[KINDS][MAX_RADIUS + 1][];

    static {
        int x = 0;
        int y = 0;
        int shelf = 0;
        for (int radius = MAX_RADIUS; radius >= 1; radius--) {
            for (int kind = 0; kind < KINDS; kind++) {
                int size = 2 * radius + 2;
                if (x + size > WIDTH) {
                    x = 0;
                    y += shelf;
                    shelf = 0;
                }
                PLACES[kind][radius] = new int[] {x + 1, y + 1};
                x += size;
                shelf = Math.max(shelf, size);
            }
        }
        if (y + shelf > HEIGHT) {
            throw new IllegalStateException("shape picture is too small");
        }
    }

    private Atlas() {
    }

    /** Top left of the circle of this radius and thickness. */
    public static int[] at(int radius, int thickness) {
        return PLACES[thickness][radius];
    }

    /** How much of the pixel (px, py) inside the circle's box is painted, 0 to 1. */
    public static double coverage(int radius, int thickness, int px, int py) {
        int inside = 0;
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                double dx = px + (i + 0.5) / 4 - radius;
                double dy = py + (j + 0.5) / 4 - radius;
                boolean paint;
                if (thickness >= CUT) {
                    // a diamond: each quarter of it is one cut corner
                    double distance = Math.abs(dx) + Math.abs(dy);
                    paint = distance <= radius && (thickness == CUT || distance > radius - 2.83);
                } else {
                    double distance = Math.hypot(dx, dy);
                    paint = distance <= radius && (thickness == 0 || distance > radius - thickness);
                }
                if (paint) {
                    inside++;
                }
            }
        }
        return inside / 16.0;
    }
}
