package dev.staticmod.ui;

/** The small menu that opens beside the ball, and the short messages under the top edge. */
public record BallMenu(int x, int y) {
    public static final int W = 136;
    private static final int ROW = 22;
    public static final int H = 2 * ROW + 8;

    /** Beside the ball, on the side that has room. */
    public static BallMenu beside(int ballX, int ballY, int size, int width, int height) {
        int x = ballX + size + 4 + W <= width - 2 ? ballX + size + 4 : ballX - 4 - W;
        int y = ballY + size / 2 - H / 2;
        return new BallMenu(Math.max(2, Math.min(x, width - W - 2)), Math.max(2, Math.min(y, height - H - 2)));
    }

    /** 0 Screenshot, 1 Keybind, -1 outside. */
    public int hit(double px, double py) {
        if (px < x || px >= x + W || py < y + 4 || py >= y + 4 + 2 * ROW) {
            return -1;
        }
        return (int) ((py - y - 4) / ROW);
    }

    public void draw(Canvas c, String key, int pressed) {
        Shapes.shadow(c, x, y, W, H, 10);
        Shapes.round(c, x, y, W, H, 10, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        String[] names = {"Screenshot", "Press " + key};
        for (int i = 0; i < names.length; i++) {
            int top = y + 4 + i * ROW;
            Shapes.round(c, x + 4, top + 1, W - 8, ROW - 2, 7, pressed == i ? Theme.ACCENT_PALE : Theme.CARD);
            Shapes.centered(c, Shapes.fit(c, names[i], W - 16), x + W / 2, top + 7, Theme.TEXT);
        }
    }

    public static void notice(Canvas c, String text, int width) {
        int w = c.textWidth(text) + 20;
        Shapes.round(c, (width - w) / 2, 8, w, 18, 9, 0xF217325C);
        Shapes.centered(c, text, width / 2, 13, Theme.WHITE);
    }
}
