package dev.staticmod;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Smooth rounded shapes. They are drawn 4 times larger and shrunk, so edges look less blocky. */
final class Draw {
    private static final int S = 4;

    private Draw() {
    }

    /** A rounded box that fades from the top colour to the bottom colour. */
    static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int top, int bottom) {
        g.pose().pushMatrix();
        g.pose().scale(1f / S);
        int rows = h * S;
        int r = Math.min(radius * S, Math.min(w * S, rows) / 2);
        for (int row = 0; row < rows; row++) {
            int inset = 0;
            double fromEdge = Math.min(row, rows - 1 - row) + 0.5;
            if (fromEdge < r) {
                double d = r - fromEdge;
                inset = (int) Math.round(r - Math.sqrt(r * r - d * d));
            }
            int color = mix(top, bottom, (double) row / Math.max(1, rows - 1));
            g.fill(x * S + inset, y * S + row, (x + w) * S - inset, y * S + row + 1, color);
        }
        g.pose().popMatrix();
    }

    static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
        round(g, x, y, w, h, radius, color, color);
    }

    static void circle(GuiGraphicsExtractor g, int x, int y, int size, int top, int bottom) {
        round(g, x, y, size, size, size / 2, top, bottom);
    }

    private static int mix(int a, int b, double t) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int from = (a >>> shift) & 0xFF;
            int to = (b >>> shift) & 0xFF;
            result |= (int) Math.round(from + (to - from) * t) << shift;
        }
        return result;
    }
}
