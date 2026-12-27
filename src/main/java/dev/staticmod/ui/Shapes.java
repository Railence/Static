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
        int t = Math.max(1, Math.min(thickness, Atlas.RINGS - 1));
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

    /** Which corners are cut off. */
    public static final int TL = 1;
    public static final int TR = 2;
    public static final int BL = 4;
    public static final int BR = 8;
    /** The two corners that make a shape lean like the logo. */
    public static final int LEAN = TL | BR;

    /** A box with 45 degree cut corners, fading from the top colour to the bottom colour. */
    public static void cut(Canvas c, int x, int y, int w, int h, int size, int corners, int top, int bottom) {
        cut(c, x, y, w, h, size, corners, top, bottom, false);
    }

    /** The same box, fading from the left colour to the right colour. */
    public static void cutAcross(Canvas c, int x, int y, int w, int h, int size, int corners, int left, int right) {
        cut(c, x, y, w, h, size, corners, left, right, true);
    }

    /** A plain box fading from left to right. */
    public static void across(Canvas c, int x, int y, int w, int h, int left, int right) {
        int s = c.scale();
        c.across(x * s, y * s, (x + w) * s, (y + h) * s, left, right);
    }

    private static void cut(Canvas c, int x, int y, int w, int h, int size, int corners, int from, int to,
            boolean sideways) {
        int s = c.scale();
        int left = x * s;
        int up = y * s;
        int width = w * s;
        int height = h * s;
        if (width <= 0 || height <= 0) {
            return;
        }
        int[] r = corners(s, width, height, size, corners);
        int tl = r[0], tr = r[1], bl = r[2], br = r[3];
        int l = Math.max(tl, bl);
        int rr = Math.max(tr, br);
        Fade fade = sideways ? new Fade(c, left, width, from, to, true) : new Fade(c, up, height, from, to, false);
        fade.box(left + l, up, left + width - rr, up + height);
        fade.box(left + tl, up, left + l, up + tl);
        fade.box(left, up + tl, left + l, up + height - bl);
        fade.box(left + bl, up + height - bl, left + l, up + height);
        fade.box(left + width - rr, up, left + width - tr, up + tr);
        fade.box(left + width - rr, up + tr, left + width, up + height - br);
        fade.box(left + width - rr, up + height - br, left + width - br, up + height);
        fade.corner(left, up, tl, 0);
        fade.corner(left + width - tr, up, tr, 1);
        fade.corner(left, up + height - bl, bl, 2);
        fade.corner(left + width - br, up + height - br, br, 3);
    }

    public static void cut(Canvas c, int x, int y, int w, int h, int size, int corners, int color) {
        cut(c, x, y, w, h, size, corners, color, color, false);
    }

    /** The thin line around a cut box. */
    public static void cutEdge(Canvas c, int x, int y, int w, int h, int size, int corners, int color) {
        int s = c.scale();
        int left = x * s;
        int up = y * s;
        int width = w * s;
        int height = h * s;
        int[] r = corners(s, width, height, size, corners);
        int t = s > 1 ? 2 : 1;
        box(c, left + r[0], up, left + width - r[1], up + t, color, color);
        box(c, left + r[2], up + height - t, left + width - r[3], up + height, color, color);
        box(c, left, up + r[0], left + t, up + height - r[2], color, color);
        box(c, left + width - t, up + r[1], left + width, up + height - r[3], color, color);
        int[][] at = {{left, up}, {left + width - r[1], up}, {left, up + height - r[2]},
            {left + width - r[3], up + height - r[3]}};
        for (int i = 0; i < 4; i++) {
            if (r[i] > 0) {
                c.corner(at[i][0], at[i][1], r[i], Atlas.CUT_EDGE, i, color);
            }
        }
    }

    /** Cut sizes in screen pixels for top left, top right, bottom left, bottom right. */
    private static int[] corners(int s, int width, int height, int size, int corners) {
        int cut = Math.min(size * s, Atlas.MAX_RADIUS);
        int[] r = new int[4];
        for (int i = 0; i < 4; i++) {
            r[i] = (corners & (1 << i)) != 0 ? Math.min(cut, Math.min(width, height)) : 0;
        }
        for (int[] pair : new int[][] {{0, 2, height}, {1, 3, height}, {0, 1, width}, {2, 3, width}}) {
            if (r[pair[0]] + r[pair[1]] > pair[2]) {
                r[pair[0]] = Math.min(r[pair[0]], pair[2] / 2);
                r[pair[1]] = Math.min(r[pair[1]], pair[2] / 2);
            }
        }
        return r;
    }

    /** One fade shared by all the pieces of a shape, top to bottom or left to right. */
    private record Fade(Canvas c, int start, int length, int from, int to, boolean sideways) {
        int at(int position) {
            return from == to ? from : mix(from, to, (position - start) / (double) length);
        }

        void box(int x1, int y1, int x2, int y2) {
            if (x2 <= x1 || y2 <= y1) {
                return;
            }
            if (sideways && from != to) {
                c.across(x1, y1, x2, y2, at(x1), at(x2));
            } else {
                Shapes.box(c, x1, y1, x2, y2, at(y1), at(y2));
            }
        }

        void corner(int x, int y, int size, int which) {
            if (size > 0) {
                c.corner(x, y, size, Atlas.CUT, which, at((sideways ? x : y) + size / 2));
            }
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
