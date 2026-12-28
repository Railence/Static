package dev.staticmod.ui;

/** The small menu that opens beside the ball, and the short messages under the top edge. */
public record BallMenu(int x, int y, boolean rightOfBall) {
    public static final int W = 136;
    private static final int ROW = 32;
    public static final int H = 3 * ROW;
    private static final String[] CAMERA = {
        "..####.....", "###########", "#...###...#", "#..#...#..#",
        "#..#...#..#", "#...###...#", "###########"};
    private static final String[] KEYBOARD = {
        "###########", "#.........#", "#.#.#.#.#.#", "#.........#",
        "#.#.#.#.#.#", "#.........#", "#..#####..#", "###########"};

    private static final String[] LIST = {
        "##.########", "##.########", "...........", "##.########", "##.########", "...........",
        "##.########", "##.########"};

    /** Beside the ball, on the side that has room. */
    public static BallMenu beside(int ballX, int ballY, int size, int width, int height) {
        boolean right = ballX + size + 8 + W <= width - 2;
        int x = right ? ballX + size + 8 : ballX - 8 - W;
        int y = ballY + size / 2 - H / 2;
        return new BallMenu(Math.max(2, Math.min(x, width - W - 2)), Math.max(2, Math.min(y, height - H - 2)), right);
    }

    /** 0 Screenshot, 1 Keybind, 2 Shortcuts, -1 outside. */
    public int hit(double px, double py) {
        if (px < x || px >= x + W || py < y || py >= y + H) {
            return -1;
        }
        return (int) ((py - y) / ROW);
    }

    /**
     * open goes from 0 to 1 while the two buttons slide out of the ball, one after the other.
     * moving is the time the light has been playing over them, or -1 with animations off.
     */
    public void draw(Canvas c, String key, int pressed, double open, long moving) {
        String[] names = {"Screenshot", "Press " + key, "Shortcuts"};
        for (int i = 0; i < names.length; i++) {
            double t = Math.max(0, Math.min(1, open * 1.35 - i * 0.35));
            double ease = 1 - (1 - t) * (1 - t) * (1 - t);
            if (ease <= 0) {
                continue;
            }
            int left = x + (int) Math.round((1 - ease) * (rightOfBall ? -22 : 22));
            int top = y + i * ROW + 2;
            int h = ROW - 4;
            boolean on = pressed == i;
            c.alpha(ease);
            double breathe = moving < 0 ? 0 : Math.sin(moving / 500.0 + i * 2);
            int light = on ? 0xD0 : (int) (0x70 + 0x28 * breathe);
            c.glow(left + W / 2.0, top + h / 2.0, W + 44, h + 30, 0, (light << 24) | (Theme.POP_TO & 0xFFFFFF));
            // solid, because it opens over menus and their text
            Shapes.cutAcross(c, left, top, W, h, 10, Shapes.LEAN,
                    on ? Theme.POP_VIVID : Theme.POP_FROM, on ? Theme.POP_LIGHT : Theme.POP_TO);
            double way = moving < 0 ? 1 : ((moving + i * 350) % 2400) / 700.0;
            if (way < 1) {
                c.clip(left + 8, top, left + W - 8, top + h);
                c.glow(left + (W + 30) * way - 15, top + h / 2.0, 26, h * 2.4, 25, 0x80FFFFFF);
                c.unclip();
            }
            Shapes.cutEdge(c, left, top, W, h, 10, Shapes.LEAN, on ? 0xFFFFFFFF : 0x90FFFFFF);
            // the icon sits in its own darker slanted tile
            Shapes.cut(c, left + 5, top + 5, 21, h - 10, 6, Shapes.LEAN, 0x66000000);
            String[] icon = i == 0 ? CAMERA : i == 1 ? KEYBOARD : LIST;
            Shapes.icon(c, icon, left + 10, top + (h - icon.length) / 2, Theme.WHITE);
            c.text(Shapes.fit(c, names[i], W - 40), left + 33, top + 10, Theme.WHITE);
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
