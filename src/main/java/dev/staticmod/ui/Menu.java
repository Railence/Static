package dev.staticmod.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Layout, drawing and finger handling of the Static menu. */
public final class Menu {
    /** What the menu needs from the game. */
    public interface Host {
        int value(String id);

        void change(String id, int value);

        String info(String id);

        void press(String id);

        void tabChanged(int tab);

        void close();

        /** slot 0 is the primary colour, 1 the secondary one, as 0xRRGGBB. */
        int color(int slot);

        void color(int slot, int rgb);

        void saveColors();

        /** Names of everything the ball's Keybind action can press. */
        List<String> keys();

        int key();

        void key(int index);
    }

    private enum Drag { NONE, SLIDE, SCROLL, PICK }

    private static final int CLOSE = -1;
    private static final int TAB = 0;
    private static final int ROW = 1;
    private static final int FULL_SIZE = 2;
    private static final int PIN = 3;
    private static final int ARROW = 4;
    private static final int ARROW_W = 13;
    /** A locked slider moves on only after the finger passes this much of a step. */
    private static final double STICKY = 0.7;
    private static final String[] LEFT = {"..#", ".#.", "#..", ".#.", "..#"};
    private static final String[] RIGHT = {"#..", ".#.", "..#", ".#.", "#.."};
    private static final String[] STAR = {"...#...", "..###..", "#######", ".#####.", "..###..", ".##.##.", ".#...#."};

    private record Hit(int kind, int index, Row row, int x, int y, int w, int h) {
        boolean has(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private final Host host;
    private final HudEditor.Store store;
    private final ColorPicker picker = new ColorPicker();
    private int zone;
    private final List<Hit> hits = new ArrayList<>();
    private int tab;
    /** True while the list of keys covers the page. */
    private boolean picking;
    private double scrollBefore;
    private double scroll;
    private double maxScroll;
    private double sideScroll;
    private double sideMax;
    private double pressSide;
    private int sideLeft;
    private int sideRight;
    private int sideTop;
    private int sideBottom;
    private boolean inSide;
    private boolean sideShown;
    private int contentTop;
    private int contentBottom;
    private int contentLeft;
    private int contentRight;

    private Hit pressed;
    private boolean inContent;
    private Drag drag = Drag.NONE;
    private double pressX;
    private double pressY;
    private double pressScroll;
    private int slideValue;
    /** The last value the finger rested on, and when the value last changed. */
    private int heldValue;
    private boolean held;
    private long changedAt;
    /** Menu size, 0.25 to 1, and the point it shrinks towards. */
    private double zoom = 1;
    private double midX;
    private double midY;

    private long opened = -1;
    private long toastUntil;
    private String toast = "";
    private long now;
    private double marker = -1;
    private final Map<String, Double> moving = new HashMap<>();
    private long lastDraw = -1;
    private long switched = -1000;
    /** How far things move towards their place this frame, the same at any FPS. */
    private double glide = 1;

    public Menu(Host host, HudEditor.Store store, int tab) {
        this.host = host;
        this.store = store;
        this.tab = Math.max(0, Math.min(tab, Page.ALL.size() - 1));
    }

    /** 0 to 1 while the menu fades in. */
    public double opening(long time) {
        if (opened < 0) {
            opened = time;
        }
        double t = Math.min(1, (time - opened) / 140.0);
        return 1 - (1 - t) * (1 - t);
    }

    public int tab() {
        return tab;
    }

    public void draw(Canvas c, int width, int height, long time) {
        glide = lastDraw < 0 ? 1 : 1 - Math.exp(-Math.max(0, time - lastDraw) / 55.0);
        lastDraw = time;
        now = time;
        hits.clear();
        Shapes.rect(c, 0, 0, width, height, Theme.BACKDROP);

        int w = Math.min(width - 16, 430);
        int h = Math.min(height - 10, 256);
        int x = (width - w) / 2;
        int y = (height - h) / 2 + (int) Math.round((1 - opening(time)) * 8);
        zoom = Math.max(25, Math.min(100, store.get("menu.scale", 100))) / 100.0;
        midX = width / 2.0;
        midY = height / 2.0;

        c.zoom(zoom, midX, midY);
        Shapes.shadow(c, x, y, w, h, 14);
        Shapes.round(c, x, y, w, h, 14, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        Shapes.outline(c, x, y, w, h, 14, Theme.EDGE);

        header(c, x, y, w);
        int side = w >= 360 ? 100 : 86;
        sidebar(c, x + 6, y + 32, side - 6, h - 38);
        page(c, x + side + 6, y + 32, w - side - 12, h - 38);
        toast(c, x + side + 6, y + h - 24, w - side - 12);
        c.unzoom();

        // a tiny menu is hard to tap, so a normal sized way back sits above it
        if (zoom < 0.6) {
            int bw = c.textWidth("Full Size") + 20;
            int bx = (width - bw) / 2;
            Shapes.round(c, bx, 8, bw, 20, 10, Theme.ACCENT);
            Shapes.centered(c, "Full Size", width / 2, 14, Theme.ON_ACCENT);
            hits.add(new Hit(FULL_SIZE, 0, null, bx, 8, bw, 20));
        }
    }

    private void header(Canvas c, int x, int y, int w) {
        c.image("ball", x + 10, y + 8, 18, 0xFF);
        c.text("Static", x + 34, y + 13, Theme.TEXT);

        Shapes.circle(c, x + w - 28, y + 7, 20, Theme.CARD, Theme.CARD);
        Shapes.icon(c, new String[] {
            "#.....#", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#.....#"},
                x + w - 21, y + 14, Theme.MUTED);
        hits.add(new Hit(CLOSE, 0, null, x + w - 36, y, 36, 32));
    }

    private void sidebar(Canvas c, int x, int y, int w, int h) {
        Shapes.round(c, x, y, w, h, 10, Theme.GLASS);
        int step = Math.max(21, (h - 4) / Page.ALL.size());
        sideLeft = x;
        sideRight = x + w;
        sideTop = y + 2;
        sideBottom = y + h - 2;
        sideMax = Math.max(0, step * Page.ALL.size() - (sideBottom - sideTop));
        if (!sideShown) {
            sideScroll = step * (tab + 1) - (sideBottom - sideTop);
            sideShown = true;
        }
        sideScroll = Math.max(0, Math.min(sideScroll, sideMax));
        int top = sideTop - (int) Math.round(sideScroll);
        // the blue marker glides to the chosen tab
        marker = marker < 0 || Math.abs(marker - tab) < 0.03 ? tab : marker + (tab - marker) * glide;
        c.clip(sideLeft, sideTop, sideRight, sideBottom);
        Shapes.round(c, x + 3, top + (int) Math.round(marker * step) + 1, w - 6, step - 2, 8,
                Theme.ACCENT_LIGHT, Theme.ACCENT);
        for (int i = 0; i < Page.ALL.size(); i++) {
            int rowY = top + i * step;
            if (rowY + step <= sideTop || rowY >= sideBottom) {
                continue;
            }
            boolean on = i == tab;
            Page page = Page.ALL.get(i);
            Shapes.icon(c, page.icon(), x + 8, rowY + (step - 9) / 2, on ? Theme.ON_ACCENT : Theme.ACCENT);
            c.text(Shapes.fit(c, page.name(), w - 23), x + 21, rowY + (step - 8) / 2, on ? Theme.ON_ACCENT : Theme.TEXT);
            int from = Math.max(rowY, sideTop);
            hits.add(new Hit(TAB, i, null, x, from, w, Math.min(rowY + step, sideBottom) - from));
        }
        c.unclip();
    }

    /** A number that glides to its target instead of jumping. */
    private double glide(String key, double target) {
        Double from = moving.get(key);
        double value = from == null || Math.abs(target - from) < 0.005 ? target : from + (target - from) * glide;
        moving.put(key, value);
        return value;
    }

    private boolean pinned(Row row) {
        return store.get("fav." + row.id(), 0) > 0;
    }

    private static Row find(String id) {
        for (Page page : Page.ALL) {
            for (Row row : page.rows()) {
                if (row.id().equals(id)) {
                    return row;
                }
            }
        }
        throw new IllegalArgumentException(id);
    }

    /** The rows of the open tab. Home is the banner, two quick rows and whatever is pinned. */
    private List<Row> rows() {
        if (picking) {
            List<Row> list = new ArrayList<>();
            list.add(Row.section("Choose a Key"));
            list.add(Row.key(-1, "Back"));
            List<String> keys = host.keys();
            for (int i = 0; i < keys.size(); i++) {
                list.add(Row.key(i, keys.get(i)));
            }
            return list;
        }
        if (tab > 0) {
            return Page.ALL.get(tab).rows();
        }
        Row preset = find("preset");
        Row layout = find("edit_hud");
        List<Row> list = new ArrayList<>(List.of(Row.hero(), Row.section("Quick"), preset, layout,
                Row.section("Pinned")));
        int before = list.size();
        for (Page page : Page.ALL) {
            for (Row row : page.rows()) {
                if (row.canPin() && row != preset && row != layout && pinned(row)) {
                    list.add(row);
                }
            }
        }
        if (list.size() == before) {
            list.add(Row.hint("Tap a star to pin a setting here"));
        }
        return list;
    }

    private void page(Canvas c, int x, int y, int w, int h) {
        Page page = Page.ALL.get(tab);
        c.text(page.name(), x + 4, y + 2, Theme.TEXT);
        c.text(Shapes.fit(c, page.about(), w - 8), x + 4, y + 13, Theme.MUTED);

        contentLeft = x;
        contentRight = x + w;
        contentTop = y + 26;
        contentBottom = y + h;
        List<Row> rows = rows();

        int total = 0;
        for (Row row : rows) {
            total += row.height();
        }
        maxScroll = Math.max(0, total + 4 - (contentBottom - contentTop));
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        c.clip(contentLeft, contentTop, contentRight, contentBottom);
        int rowY = contentTop - (int) Math.round(scroll);
        int cardW = w - 6;
        double arrived = Math.max(0, Math.min(1, (now - switched) / 180.0));
        int slide = (int) Math.round((1 - arrived) * (1 - arrived) * 24);
        int still = x;
        x += slide;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (row.kind() == Row.Kind.SECTION) {
                c.text(row.name().toUpperCase(), x + 4, rowY + 5, Theme.ACCENT);
                // one white card behind all rows of this section
                int cardH = 0;
                for (int j = i + 1; j < rows.size() && rows.get(j).kind() != Row.Kind.SECTION; j++) {
                    cardH += rows.get(j).height();
                }
                Shapes.round(c, x, rowY + 16, cardW, cardH, 9, Theme.CARD);
            } else {
                if (rowY + row.height() > contentTop && rowY < contentBottom) {
                    row(c, row, x + 8, rowY, cardW - 16);
                    if (i + 1 < rows.size() && rows.get(i + 1).kind() != Row.Kind.SECTION) {
                        Shapes.rect(c, x + 8, rowY + row.height() - 1, cardW - 16, 1, Theme.LINE);
                    }
                    int top = Math.max(rowY, contentTop);
                    int bottom = Math.min(rowY + row.height(), contentBottom);
                    if (row.canPin() && rowY + 16 > contentTop && rowY < contentBottom) {
                        hits.add(new Hit(PIN, i, row, still + 4, Math.max(rowY, contentTop), 17,
                                Math.min(rowY + 16, contentBottom) - Math.max(rowY, contentTop)));
                    }
                    int arrowTop = Math.max(rowY + 22, contentTop);
                    int arrowH = Math.min(rowY + row.height(), contentBottom) - arrowTop;
                    if (row.kind() == Row.Kind.SLIDER && arrowH > 0) {
                        // before the row, so the arrows win over it
                        hits.add(new Hit(ARROW, -1, row, still + 2, arrowTop, ARROW_W + 6, arrowH));
                        hits.add(new Hit(ARROW, 1, row, still + cardW - ARROW_W - 8, arrowTop, ARROW_W + 6, arrowH));
                    }
                    hits.add(new Hit(ROW, i, row, still, top, cardW, bottom - top));
                }
            }
            rowY += row.height();
        }
        c.unclip();
        x = still;

        if (maxScroll > 0) {
            int track = contentBottom - contentTop;
            int thumb = (int) Math.max(18, track * track / (track + maxScroll));
            int thumbY = contentTop + (int) Math.round((track - thumb) * scroll / maxScroll);
            Shapes.round(c, x + w - 3, thumbY, 3, thumb, 2, Theme.FAINT);
        }
    }

    private void hero(Canvas c, int x, int y, int w) {
        Shapes.round(c, x, y + 2, w, 66, 11, Theme.ACCENT_LIGHT, Theme.ACCENT);
        c.image("ball", x + 8, y + 7, 24, 0xFF);
        c.text("Static", x + 38, y + 10, Theme.ON_ACCENT);
        c.text(Shapes.fit(c, "Quick settings", w - 46), x + 38, y + 21, Theme.ON_ACCENT & 0xCCFFFFFF);
        // a dot that breathes, so the page feels alive
        int glow = 0x40 + (int) (0xBF * (0.5 + 0.5 * Math.sin(now / 400.0)));
        Shapes.circle(c, x + w - 14, y + 10, 6, (glow << 24) | 0xFFFFFF, (glow << 24) | 0xFFFFFF);

        String[] ids = {"fps", "ping", "time"};
        String[] names = {"FPS", "Ping", "Time"};
        int each = (w - 16 - 8) / 3;
        for (int i = 0; i < 3; i++) {
            int tx = x + 8 + i * (each + 4);
            Shapes.round(c, tx, y + 36, each, 28, 7, Theme.CARD);
            Shapes.centered(c, Shapes.fit(c, host.info(ids[i]), each - 4), tx + each / 2, y + 41, Theme.TEXT);
            Shapes.centered(c, names[i], tx + each / 2, y + 52, Theme.MUTED);
        }
    }

    private void row(Canvas c, Row row, int x, int y, int w) {
        if (row.kind() == Row.Kind.HERO) {
            hero(c, x - 8, y, w + 16);
            return;
        }
        if (row.kind() == Row.Kind.KEY) {
            boolean chosen = row.min() == host.key();
            if (chosen) {
                Shapes.round(c, x - 4, y + 2, w + 8, row.height() - 4, 7, Theme.ACCENT_PALE);
            }
            c.text(Shapes.fit(c, row.name(), w - 50), x, y + 7, row.min() < 0 ? Theme.ACCENT : Theme.TEXT);
            if (chosen) {
                c.text("Selected", x + w - c.textWidth("Selected"), y + 7, Theme.ACCENT);
            }
            return;
        }
        if (row.kind() == Row.Kind.HINT) {
            Shapes.centered(c, Shapes.fit(c, row.name(), w), x + w / 2, y + 9, Theme.MUTED);
            return;
        }
        // lights up under the finger
        if (drag == Drag.NONE && pressed != null && pressed.kind() == ROW && pressed.row() == row
                && (row.kind() == Row.Kind.SWITCH || row.kind() == Row.Kind.BUTTON)) {
            Shapes.round(c, x - 4, y + 2, w + 8, row.height() - 4, 7, Theme.ACCENT_PALE);
        }
        if (row.kind() == Row.Kind.COLORS) {
            picker.draw(c, host, x, y, w);
            return;
        }
        int right = 0;
        int number = 0;
        String value = "";
        switch (row.kind()) {
            case SWITCH -> right = 26;
            case BUTTON -> right = c.textWidth(row.unit()) + 16;
            case INFO -> right = Math.min(c.textWidth(host.info(row.id())), w / 2);
            case CHOICE -> number = host.value(row.id());
            case SLIDER -> {
                number = drag == Drag.SLIDE && pressed != null && pressed.row() == row
                        ? slideValue : host.value(row.id());
                value = row.unit().equals(" s") ? number / 10.0 + " s" : number + row.unit();
            }
            default -> {
            }
        }
        int star = 0;
        if (row.canPin()) {
            star = 11;
            Shapes.icon(c, STAR, x, y + 5, pinned(row) ? Theme.ACCENT : Theme.TRACK);
        }
        int valueW = value.isEmpty() ? 0 : c.textWidth(value) + 6;
        int nameW = w - star - (right > 0 ? right + 6 : 0) - valueW;
        c.text(Shapes.fit(c, row.name(), nameW), x + star, y + 5, Theme.TEXT);
        int helpW = row.kind() == Row.Kind.SLIDER || row.kind() == Row.Kind.CHOICE ? w : w - right - 6;
        String help = row.id().equals("ball.key") ? "Presses: " + host.info(row.id()) : row.help();
        c.text(Shapes.fit(c, help, helpW), x, y + 16, Theme.FAINT);

        switch (row.kind()) {
            case SWITCH -> {
                double on = glide(row.id(), host.value(row.id()) > 0 ? 1 : 0);
                Shapes.round(c, x + w - 24, y + 7, 24, 13, 7, Shapes.mix(Theme.TRACK, Theme.ACCENT, on));
                Shapes.circle(c, x + w - 22 + (int) Math.round(11 * on), y + 9, 9, Theme.WHITE, Theme.WHITE);
            }
            case BUTTON -> {
                Shapes.round(c, x + w - right, y + 6, right, 15, 7, Theme.ACCENT);
                Shapes.centered(c, row.unit(), x + w - right / 2, y + 10, Theme.ON_ACCENT);
            }
            case INFO -> {
                String text = Shapes.fit(c, host.info(row.id()), w / 2);
                c.text(text, x + w - c.textWidth(text), y + 9, Theme.ACCENT);
            }
            case CHOICE -> {
                int each = w / row.choices().length;
                int chosen = Math.min(number, row.max()); // -1 means none
                Shapes.round(c, x, y + 26, each * row.choices().length, 13, 7, Theme.TRACK);
                if (chosen >= 0) {
                    int at = x + (int) Math.round(each * glide(row.id(), chosen));
                    Shapes.round(c, at, y + 26, each, 13, 7, Theme.ACCENT);
                }
                for (int i = 0; i < row.choices().length; i++) {
                    Shapes.centered(c, Shapes.fit(c, row.choices()[i], each - 4),
                            x + each * i + each / 2, y + 29, i == chosen ? Theme.ON_ACCENT : Theme.MUTED);
                }
            }
            case SLIDER -> {
                c.text(value, x + w - c.textWidth(value), y + 5, Theme.ACCENT);
                double share = Math.max(0, Math.min(1, (number - row.min()) / (double) (row.max() - row.min())));
                if (drag == Drag.SLIDE && pressed != null && pressed.row() == row) {
                    moving.put(row.id(), share); // under the finger, no delay
                } else {
                    share = glide(row.id(), share);
                }
                arrow(c, x, y + 26, LEFT);
                arrow(c, x + w - ARROW_W, y + 26, RIGHT);
                int tx = x + ARROW_W + 3;
                int tw = w - 2 * (ARROW_W + 3);
                int knob = tx + (int) Math.round(share * (tw - 11));
                Shapes.round(c, tx, y + 30, tw, 5, 3, Theme.TRACK);
                Shapes.round(c, tx, y + 30, knob - tx + 6, 5, 3, Theme.ACCENT);
                if (locks(row)) {
                    int stops = (row.max() - row.min()) / row.step();
                    for (int i = 0; i <= stops; i++) {
                        int at = tx + (int) Math.round(5.5 + i * (tw - 11) / (double) stops) - 1;
                        int dot = at < knob + 5 ? Theme.WHITE : Theme.ACCENT;
                        Shapes.circle(c, at, y + 31, 3, dot, dot);
                    }
                }
                Shapes.circle(c, knob - 1, y + 26, 13, Theme.ACCENT, Theme.ACCENT);
                Shapes.circle(c, knob + 1, y + 28, 9, Theme.WHITE, Theme.WHITE);
            }
            default -> {
            }
        }
    }

    private static void arrow(Canvas c, int x, int y, String[] picture) {
        Shapes.round(c, x, y, ARROW_W, ARROW_W, 4, Theme.ACCENT_PALE);
        Shapes.icon(c, picture, x + 5, y + 4, Theme.ACCENT);
    }

    /** Sliders that count things lock to their numbers; percent sliders move freely. */
    private static boolean locks(Row row) {
        return !row.unit().equals("%");
    }

    private void toast(Canvas c, int x, int y, int w) {
        if (now >= toastUntil) {
            return;
        }
        String text = Shapes.fit(c, toast, w - 16);
        int tw = c.textWidth(text) + 16;
        int tx = x + (w - tw) / 2;
        Shapes.round(c, tx, y, tw, 18, 9, 0xF217325C);
        c.text(text, tx + 8, y + 5, Theme.WHITE);
    }

    private Hit find(double x, double y) {
        for (Hit hit : hits) {
            if (hit.has(x, y)) {
                return hit;
            }
        }
        return null;
    }

    /** Where a finger is on the menu as drawn at full size. */
    private double menuX(double x) {
        return midX + (x - midX) / zoom;
    }

    private double menuY(double y) {
        return midY + (y - midY) / zoom;
    }

    public void down(double sx, double sy) {
        Hit full = find(sx, sy);
        if (full != null && full.kind() == FULL_SIZE) {
            pressed = full;
            drag = Drag.NONE;
            zone = 0;
            inContent = false;
            inSide = false;
            pressX = sx;
            pressY = sy;
            return;
        }
        double x = menuX(sx);
        double y = menuY(sy);
        pressed = find(x, y);
        if (pressed != null && pressed.kind() == FULL_SIZE) {
            pressed = null; // its place is in screen units, not menu units
        }
        inContent = x >= contentLeft && x < contentRight && y >= contentTop && y < contentBottom;
        drag = Drag.NONE;
        zone = 0;
        if (inContent && isColors(pressed)) {
            zone = ColorPicker.zone(x, y, rowX(pressed), rowTop(pressed), pressed.w() - 16);
        }
        pressX = x;
        pressY = y;
        pressScroll = scroll;
        pressSide = sideScroll;
        inSide = x >= sideLeft && x < sideRight && y >= sideTop && y < sideBottom;
    }

    /** Sideways on a slider slides it; anything else in the page scrolls. */
    public void move(double sx, double sy) {
        if (pressed != null && pressed.kind() == FULL_SIZE) {
            return;
        }
        double x = menuX(sx);
        double y = menuY(sy);
        double dx = x - pressX;
        double dy = y - pressY;
        if (drag == Drag.NONE && Math.hypot(dx, dy) * zoom > 3) {
            if (zone > 0) {
                drag = Drag.PICK;
            } else if (isSlider(pressed) && Math.abs(dx) > Math.abs(dy)) {
                drag = Drag.SLIDE;
                slideValue = host.value(pressed.row().id());
                held = false;
                changedAt = now;
            } else if (inContent || inSide) {
                drag = Drag.SCROLL;
            }
        }
        if (drag == Drag.PICK) {
            picker.drag(host, zone, x, y, rowX(pressed), rowTop(pressed), pressed.w() - 16);
        } else if (drag == Drag.SLIDE) {
            slide(x);
        } else if (drag == Drag.SCROLL) {
            if (inSide) {
                sideScroll = Math.max(0, Math.min(sideMax, pressSide - dy));
            } else {
                scroll = Math.max(0, Math.min(maxScroll, pressScroll - dy));
            }
        }
    }

    private void slide(double x) {
        Row row = pressed.row();
        int value = valueAt(pressed, x);
        if (locks(row) && (slideValue - row.min()) % row.step() == 0 && Math.abs(stopAt(pressed, x) - (slideValue - row.min()) / (double) row.step()) <= STICKY) {
            return;
        }
        if (value == slideValue) {
            return;
        }
        if (now - changedAt >= 200) {
            heldValue = slideValue;
            held = true;
        }
        slideValue = value;
        changedAt = now;
    }

    public void up(double sx, double sy) {
        Hit hit = pressed;
        double x = hit != null && hit.kind() == FULL_SIZE ? sx : menuX(sx);
        double y = hit != null && hit.kind() == FULL_SIZE ? sy : menuY(sy);
        if (drag == Drag.PICK) {
            host.saveColors();
        } else if (drag == Drag.SLIDE) {
            // a finger often rolls one step while lifting off; go back to where it rested
            if (locks(hit.row()) && held && now - changedAt < 90
                    && Math.abs(slideValue - heldValue) == hit.row().step()) {
                slideValue = heldValue;
            }
            host.change(hit.row().id(), slideValue);
        } else if (drag == Drag.NONE && hit != null && hit.has(x, y)) {
            tap(hit, x, y);
        }
        pressed = null;
        drag = Drag.NONE;
    }

    public void wheel(double amount) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - amount * 24));
    }

    private void tap(Hit hit, double x, double y) {
        if (hit.kind() == CLOSE) {
            host.close();
        } else if (hit.kind() == FULL_SIZE) {
            host.change("menu.scale", 100);
        } else if (hit.kind() == ARROW) {
            Row row = hit.row();
            // FOV locks to fives when dragged; the arrows still reach every number
            int by = row.id().equals("fov") ? 1 : row.step();
            int value = host.value(row.id()) + hit.index() * by;
            host.change(row.id(), Math.max(row.min(), Math.min(row.max(), value)));
        } else if (isColors(hit)) {
            picker.tap(host, x, y, rowX(hit), rowTop(hit), hit.w() - 16);
        } else if (hit.kind() == TAB) {
            if (tab != hit.index() || picking) {
                picking = false;
                tab = hit.index();
                switched = now;
                moving.clear();
                scroll = 0;
                toastUntil = 0;
                host.tabChanged(tab);
            }
        } else if (hit.kind() == PIN) {
            store.set("fav." + hit.row().id(), pinned(hit.row()) ? 0 : 1);
            store.save();
        } else if (hit.row().kind() == Row.Kind.KEY) {
            if (hit.row().min() >= 0) {
                host.key(hit.row().min());
            }
            picking = false;
            scroll = scrollBefore;
        } else if (hit.row().id().equals("ball.key")) {
            picking = true;
            scrollBefore = scroll;
            scroll = 0;
        } else if (hit.row().kind() == Row.Kind.BUTTON) {
            host.press(hit.row().id());
            if (hit.row().id().startsWith("preset") || hit.row().id().endsWith("reset")
                    || hit.row().id().startsWith("reset")) {
                toast = "Done";
                toastUntil = now + 1200;
            }
        } else if (hit.row().kind() == Row.Kind.SWITCH) {
            host.change(hit.row().id(), host.value(hit.row().id()) > 0 ? 0 : 1);
        } else if (hit.row().kind() == Row.Kind.CHOICE && y >= rowTop(hit) + 22) {
            int each = (hit.w() - 16) / hit.row().choices().length;
            int index = (int) Math.floor((x - rowX(hit)) / each);
            host.change(hit.row().id(), Math.max(0, Math.min(index, hit.row().max())));
        } else if (isSlider(hit) && y >= rowTop(hit) + 22) {
            host.change(hit.row().id(), valueAt(hit, x));
        }
    }

    private static boolean isColors(Hit hit) {
        return hit != null && hit.kind() == ROW && hit.row().kind() == Row.Kind.COLORS;
    }

    private static int rowX(Hit hit) {
        return hit.x() + 8;
    }

    /** The row's own top, even when part of it is scrolled out of sight. */
    private int rowTop(Hit hit) {
        int y = contentTop - (int) Math.round(scroll);
        for (Row row : rows()) {
            if (row == hit.row()) {
                break;
            }
            y += row.height();
        }
        return y;
    }

    private static boolean isSlider(Hit hit) {
        return hit != null && hit.kind() == ROW && hit.row().kind() == Row.Kind.SLIDER;
    }

    /** How many steps along the track the finger is, not rounded. */
    private static double stopAt(Hit hit, double x) {
        int trackX = hit.x() + 8 + ARROW_W + 3;
        int trackW = hit.w() - 16 - 2 * (ARROW_W + 3);
        double share = Math.max(0, Math.min(1, (x - trackX - 5) / (trackW - 11)));
        Row row = hit.row();
        return share * (row.max() - row.min()) / row.step();
    }

    private static int valueAt(Hit hit, double x) {
        Row row = hit.row();
        return Math.min(row.max(), row.min() + (int) Math.round(stopAt(hit, x)) * row.step());
    }
}
