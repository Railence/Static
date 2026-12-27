package dev.staticmod.ui;

/** The small menu that opens beside the ball, and the short messages under the top edge. */
public record BallMenu(int x, int y, boolean rightOfBall) {
    public static final int W = 140;
    private static final int ROW = 28;
    public static final int H = 2 * ROW;

    /** Beside the ball, on the side that has room. */
    public static BallMenu beside(int ballX, int ballY, int size, int width, int height) {
        boolean right = ballX + size + 8 + W <= width - 2;
        int x = right ? ballX + size + 8 : ballX - 8 - W;
        int y = ballY + size / 2 - H / 2;
        return new BallMenu(Math.max(2, Math.min(x, width - W - 2)), Math.max(2, Math.min(y, height - H - 2)), right);
    }

    /** 0 Screenshot, 1 Keybind, -1 outside. */
    public int hit(double px, double py) {
        if (px < x || px >= x + W || py < y || py >= y + H) {
            return -1;
        }
        return (int) ((py - y) / ROW);
    }

    /** open goes from 0 to 1 while the two buttons slide out of the ball, one after the other. */
    public void draw(Canvas c, String key, int pressed, double open) {
        String[] names = {"Screenshot", "Press " + key};
        for (int i = 0; i < names.length; i++) {
            double t = Math.max(0, Math.min(1, open * 1.35 - i * 0.35));
            double ease = 1 - (1 - t) * (1 - t) * (1 - t);
            if (ease <= 0) {
                continue;
            }
            int left = x + (int) Math.round((1 - ease) * (rightOfBall ? -22 : 22));
            int top = y + i * ROW + 2;
            c.alpha(ease);
            boolean on = pressed == i;
            // solid, because it opens over menus and their text
            Shapes.cutAcross(c, left, top, W, ROW - 4, 8, Shapes.LEAN,
                    on ? Theme.ACCENT : 0xFF000000 | Theme.PANEL_TOP, on ? Theme.ACCENT_2 : 0xFF000000 | Theme.PANEL_BOTTOM);
            Shapes.cutEdge(c, left, top, W, ROW - 4, 8, Shapes.LEAN, Theme.EDGE);
            Shapes.centered(c, Shapes.fit(c, names[i], W - 20), left + W / 2, top + 8,
                    on ? Theme.ON_ACCENT : Theme.TEXT);
        }
        c.alpha(1);
    }

    /** age and left are milliseconds since it appeared and until it goes. */
    public static void notice(Canvas c, String text, int width, long age, long left) {
        double t = Math.max(0, Math.min(1, Math.min(age / 160.0, left / 220.0)));
        double ease = 1 - (1 - t) * (1 - t);
        int w = c.textWidth(text) + 30;
        int x = (width - w) / 2;
        int y = 8 - (int) Math.round((1 - ease) * 10);
        c.alpha(ease);
        Shapes.cutAcross(c, x, y, w, 20, 7, Shapes.LEAN, 0xFF000000 | Theme.PANEL_TOP, 0xFF000000 | Theme.PANEL_BOTTOM);
        Shapes.cutEdge(c, x, y, w, 20, 7, Shapes.LEAN, Theme.EDGE);
        Shapes.cut(c, x + 9, y + 6, 6, 8, 4, Shapes.LEAN, Theme.ACCENT);
        c.text(text, x + 20, y + 7, Theme.TEXT);
        c.alpha(1);
    }
}
