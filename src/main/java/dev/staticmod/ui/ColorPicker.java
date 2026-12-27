package dev.staticmod.ui;

/** Primary and secondary colour: ready-made squares, a colour wheel and a brightness bar. */
final class ColorPicker {
    static final int HEIGHT = 106;
    private static final int WHEEL = 72;
    private static final int[] PRESETS = {
        0xFFFFFF, 0x000000, 0xE4F0FF, Theme.DEFAULT_PRIMARY,
        Theme.DEFAULT_SECONDARY, 0x17C3D6, 0x22A865, 0x8B5CF6,
        0xF05AA6, 0xE5484D, 0xF59E0B, 0x6B7280};

    /** 0 while choosing the primary colour, 1 for the secondary one. */
    int slot;

    void draw(Canvas c, Menu.Host host, int x, int y, int w) {
        int half = w / 2;
        Shapes.cut(c, x, y + 4, w, 16, 7, Shapes.LEAN, Theme.TRACK);
        Shapes.cutAcross(c, x + slot * half, y + 4, half, 16, 7, Shapes.LEAN, Theme.ACCENT, Theme.ACCENT_2);
        Shapes.centered(c, "Primary", x + half / 2, y + 8, slot == 0 ? Theme.ON_ACCENT : Theme.MUTED);
        Shapes.centered(c, "Secondary", x + half + half / 2, y + 8, slot == 1 ? Theme.ON_ACCENT : Theme.MUTED);

        int color = host.color(slot);
        for (int i = 0; i < PRESETS.length; i++) {
            int sx = x + i % 4 * 19;
            int sy = y + 28 + i / 4 * 24;
            if (PRESETS[i] == color) {
                Shapes.cut(c, sx - 2, sy - 2, 20, 20, 7, Shapes.LEAN, Theme.TEXT);
            }
            Shapes.cut(c, sx, sy, 16, 16, 5, Shapes.LEAN, 0xFF000000 | PRESETS[i]);
            Shapes.cutEdge(c, sx, sy, 16, 16, 5, Shapes.LEAN, 0x66808890);
        }

        float[] hsv = hsv(color);
        int wx = wheelX(x, w);
        int wy = y + 27;
        c.image("wheel", wx, wy, WHEEL, 0xFF);
        double angle = hsv[0] * Math.PI * 2;
        int kx = wx + WHEEL / 2 + (int) Math.round(Math.cos(angle) * hsv[1] * (WHEEL / 2 - 3));
        int ky = wy + WHEEL / 2 + (int) Math.round(Math.sin(angle) * hsv[1] * (WHEEL / 2 - 3));
        Shapes.circle(c, kx - 4, ky - 4, 9, 0xFFFFFFFF, 0xFFFFFFFF);
        Shapes.circle(c, kx - 2, ky - 2, 5, 0xFF000000 | color, 0xFF000000 | color);

        int bx = x + w - 9;
        int s = c.scale();
        c.gradient(bx * s, wy * s, (bx + 8) * s, (wy + WHEEL) * s, rgb(hsv[0], hsv[1], 1) | 0xFF000000, 0xFF000000);
        int mark = wy + Math.round((1 - hsv[2]) * (WHEEL - 3));
        Shapes.rect(c, bx - 2, mark, 12, 3, 0xFFFFFFFF);
        Shapes.rect(c, bx - 2, mark + 1, 12, 1, 0xFF000000);
    }

    private static int wheelX(int x, int w) {
        return x + w - WHEEL - 14;
    }

    /** 1 for the wheel, 2 for the brightness bar, 0 for anything else. x, y is the row's corner. */
    static int zone(double px, double py, int x, int y, int w) {
        double wx = wheelX(x, w) + WHEEL / 2.0;
        double wy = y + 27 + WHEEL / 2.0;
        if (Math.hypot(px - wx, py - wy) <= WHEEL / 2.0 + 3) {
            return 1;
        }
        return px >= x + w - 12 && py >= y + 23 && py < y + 27 + WHEEL + 4 ? 2 : 0;
    }

    void drag(Menu.Host host, int zone, double px, double py, int x, int y, int w) {
        float[] hsv = hsv(host.color(slot));
        if (zone == 1) {
            double dx = px - (wheelX(x, w) + WHEEL / 2.0);
            double dy = py - (y + 27 + WHEEL / 2.0);
            float hue = (float) ((Math.atan2(dy, dx) / (Math.PI * 2) + 1) % 1);
            float strength = (float) Math.min(1, Math.hypot(dx, dy) / (WHEEL / 2.0 - 3));
            // picking on the wheel while black would change nothing, so turn the light up
            host.color(slot, rgb(hue, strength, hsv[2] < 0.15f ? 1 : hsv[2]));
        } else {
            float value = (float) Math.max(0, Math.min(1, 1 - (py - y - 27) / (WHEEL - 1)));
            host.color(slot, rgb(hsv[0], hsv[1], value));
        }
    }

    void tap(Menu.Host host, double px, double py, int x, int y, int w) {
        if (py >= y && py < y + 24) {
            slot = px < x + w / 2.0 ? 0 : 1;
            return;
        }
        for (int i = 0; i < PRESETS.length; i++) {
            int sx = x + i % 4 * 19;
            int sy = y + 28 + i / 4 * 24;
            if (px >= sx - 1 && px < sx + 18 && py >= sy - 4 && py < sy + 20) {
                host.color(slot, PRESETS[i]);
                host.saveColors();
                return;
            }
        }
        int zone = zone(px, py, x, y, w);
        if (zone > 0) {
            drag(host, zone, px, py, x, y, w);
            host.saveColors();
        }
    }

    static float[] hsv(int c) {
        float r = ((c >> 16) & 255) / 255f;
        float g = ((c >> 8) & 255) / 255f;
        float b = (c & 255) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float span = max - Math.min(r, Math.min(g, b));
        float h = 0;
        if (span > 0) {
            h = max == r ? (g - b) / span : max == g ? (b - r) / span + 2 : (r - g) / span + 4;
            h = (h / 6 + 1) % 1;
        }
        return new float[] {h, max == 0 ? 0 : span / max, max};
    }

    static int rgb(float h, float s, float v) {
        int out = 0;
        for (int n : new int[] {5, 3, 1}) {
            float k = (n + h * 6) % 6;
            float part = v - v * s * Math.max(0, Math.min(1, Math.min(k, 4 - k)));
            out = (out << 8) | Math.round(part * 255);
        }
        return out;
    }
}
