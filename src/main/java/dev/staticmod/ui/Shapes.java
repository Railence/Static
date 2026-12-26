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

    /** Fades from the top colour to the bottom colour. */
    public static void round(Canvas c, int x, int y, int w, int h, int radius, int top, int bottom) {
        int s = c.scale();
        int left = x * s;
        int up = y * s;
        int width = w * s;
        int height = h * s;
        if (width <= 0 || height <= 0) {
            return;
        }
        int r = Math.min(radius * s, Math.min(width, height) / 2);
        for (int row = 0; row < height; row++) {
            // the straight middle part is one box when there is no fade
            if (top == bottom && row == r && height - 2 * r > 0) {
                c.pixels(left, up + r, left + width, up + height - r, top);
                row = height - r - 1;
                continue;
            }
            int color = top == bottom ? top : mix(top, bottom, (double) row / Math.max(1, height - 1));
            span(c, left, up + row, width, inset(row, height, r), color);
        }
    }

    /** Only the edge of a rounded box, one menu unit's half thick. */
    public static void outline(Canvas c, int x, int y, int w, int h, int radius, int color) {
        int s = c.scale();
        int t = Math.max(1, s / 2);
        int left = x * s;
        int up = y * s;
        int width = w * s;
        int height = h * s;
        int r = Math.min(radius * s, Math.min(width, height) / 2);
        for (int row = 0; row < height; row++) {
            int outer = (int) Math.round(inset(row, height, r));
            if (row < t || row >= height - t) {
                c.pixels(left + outer, up + row, left + width - outer, up + row + 1, color);
                continue;
            }
            int inner = t + (int) Math.round(inset(row - t, height - 2 * t, Math.max(0, r - t)));
            int end = Math.max(inner, outer + t);
            c.pixels(left + outer, up + row, left + end, up + row + 1, color);
            c.pixels(left + width - end, up + row, left + width - outer, up + row + 1, color);
        }
    }

    public static void circle(Canvas c, int x, int y, int size, int top, int bottom) {
        round(c, x, y, size, size, (size + 1) / 2, top, bottom);
    }

    public static void shadow(Canvas c, int x, int y, int w, int h, int radius) {
        for (int i = 4; i >= 1; i--) {
            outline(c, x - i, y - i + 2, w + 2 * i, h + 2 * i, radius + i, ((22 - i * 4) << 24) | 0x0B2A5C);
        }
    }

    /** A small picture; every '#' is one menu unit. */
    public static void icon(Canvas c, String[] rows, int x, int y, int color) {
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                if (rows[row].charAt(col) == '#') {
                    rect(c, x + col, y + row, 1, 1, color);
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

    private static double inset(int row, int height, int r) {
        double fromEdge = Math.min(row, height - 1 - row) + 0.5;
        if (fromEdge >= r) {
            return 0;
        }
        double d = r - fromEdge;
        return r - Math.sqrt(r * r - d * d);
    }

    /** One pixel row with a soft first and last pixel. */
    private static void span(Canvas c, int left, int y, int width, double inset, int color) {
        int whole = (int) Math.ceil(inset);
        c.pixels(left + whole, y, left + width - whole, y + 1, color);
        double part = whole - inset;
        if (part > 0.05) {
            int soft = ((int) ((color >>> 24) * part) << 24) | (color & 0xFFFFFF);
            c.pixels(left + whole - 1, y, left + whole, y + 1, soft);
            c.pixels(left + width - whole, y, left + width - whole + 1, y + 1, soft);
        }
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
