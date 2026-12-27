package dev.staticmod.ui;

/** Rounded shapes with smooth edges, drawn pixel by pixel. All sizes are in menu units. */
public final class Shapes {
    private Shapes() {
    }

    public static void rect(Canvas c, int x, int y, int w, int h, int color) {
        int s = c.scale();
        c.pixels(x * s, y * s, (x + w) * s, (y + h) * s, color);
    }

    public static void round(Canvas c, int x, int y, int w, int h, int radius, int color) {
        round(c, x, y, w, h, radius, color, color);
    }

    /** Fades from the top colour to the bottom colour. Small shapes get the middle colour. */
    public static void round(Canvas c, int x, int y, int w, int h, int radius, int top, int bottom) {
        int s = c.scale();
        int left = x * s;
        int up = y * s;
        int width = w * s;
        int height = h * s;
        if (width <= 0 || height <= 0) {
            return;
        }
        if (top != bottom && height <= 2 * Atlas.MAX_RADIUS) {
            top = bottom = mix(top, bottom, 0.5);
        }
        int r = Math.min(radius * s, Math.min(Math.min(width, height) / 2, Atlas.MAX_RADIUS));
        int upper = mix(top, bottom, r / 2.0 / height);
        int lower = mix(top, bottom, 1 - r / 2.0 / height);
        box(c, left + r, up, left + width - r, up + height, top, bottom);
        int sideTop = mix(top, bottom, (double) r / height);
        int sideBottom = mix(top, bottom, 1 - (double) r / height);
        box(c, left, up + r, left + r, up + height - r, sideTop, sideBottom);
        box(c, left + width - r, up + r, left + width, up + height - r, sideTop, sideBottom);
        if (r > 0) {
            c.corner(left, up, r, 0, 0, upper);
            c.corner(left + width - r, up, r, 0, 1, upper);
            c.corner(left, up + height - r, r, 0, 2, lower);
            c.corner(left + width - r, up + height - r, r, 0, 3, lower);
        }
    }

    /** Only the edge of a rounded box, one or two screen pixels thick. */
    public static void outline(Canvas c, int x, int y, int w, int h, int radius, int color) {
        ring(c, x, y, w, h, radius, c.scale() / 2, color);
    }

    private static void ring(Canvas c, int x, int y, int w, int h, int radius, int thickness, int color) {
        int s = c.scale();
        int t = Math.max(1, Math.min(thickness, Atlas.KINDS - 1));
        int left = x * s;
        int up = y * s;
        int width = w * s;
        int height = h * s;
        int r = Math.min(radius * s, Math.min(Math.min(width, height) / 2, Atlas.MAX_RADIUS));
        box(c, left + r, up, left + width - r, up + t, color, color);
        box(c, left + r, up + height - t, left + width - r, up + height, color, color);
        box(c, left, up + r, left + t, up + height - r, color, color);
        box(c, left + width - t, up + r, left + width, up + height - r, color, color);
        if (r > 0) {
            c.corner(left, up, r, t, 0, color);
            c.corner(left + width - r, up, r, t, 1, color);
            c.corner(left, up + height - r, r, t, 2, color);
            c.corner(left + width - r, up + height - r, r, t, 3, color);
        }
    }

    private static void box(Canvas c, int x1, int y1, int x2, int y2, int top, int bottom) {
        if (x2 <= x1 || y2 <= y1) {
            return;
        }
        if (top == bottom) {
            c.pixels(x1, y1, x2, y2, top);
        } else {
            c.gradient(x1, y1, x2, y2, top, bottom);
        }
    }

    public static void circle(Canvas c, int x, int y, int size, int top, int bottom) {
        round(c, x, y, size, size, (size + 1) / 2, top, bottom);
    }

    public static void shadow(Canvas c, int x, int y, int w, int h, int radius) {
        for (int i = 4; i >= 1; i--) {
            ring(c, x - i, y - i + 2, w + 2 * i, h + 2 * i, radius + i, 2, ((22 - i * 4) << 24) | 0x0B2A5C);
        }
    }

    /** A small picture; every '#' is one menu unit. Neighbours in a line are drawn together. */
    public static void icon(Canvas c, String[] rows, int x, int y, int color) {
        for (int row = 0; row < rows.length; row++) {
            int from = -1;
            for (int col = 0; col <= rows[row].length(); col++) {
                boolean on = col < rows[row].length() && rows[row].charAt(col) == '#';
                if (on && from < 0) {
                    from = col;
                } else if (!on && from >= 0) {
                    rect(c, x + from, y + row, col - from, 1, color);
                    from = -1;
                }
            }
        }
    }

    public static String fit(Canvas c, String text, int width) {
        if (c.textWidth(text) <= width) {
            return text;
        }
        while (!text.isEmpty() && c.textWidth(text + "..") > width) {
            text = text.substring(0, text.length() - 1);
        }
        return text + "..";
    }

    public static void centered(Canvas c, String text, int middle, int y, int color) {
        c.text(text, middle - c.textWidth(text) / 2, y, color);
    }

    public static int mix(int a, int b, double t) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int from = (a >>> shift) & 0xFF;
            int to = (b >>> shift) & 0xFF;
            result |= (int) Math.round(from + (to - from) * t) << shift;
        }
        return result;
    }
}
