package dev.staticmod.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Layout, drawing and finger handling of the Static menu: a dark rail of tabs on the left and
 * the open page beside it. Shapes are cut at 45 degrees, like the logo.
 */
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

        /** One of Static's sounds: tap, on, off, open, close, step, confirm, error, notify. */
        default void sound(String name) {
        }
    }

    private enum Drag { NONE, SLIDE, SCROLL, PICK }

    private static final int CLOSE = -1;
    private static final int TAB = 0;
    private static final int ROW = 1;
    private static final int FULL_SIZE = 2;
    private static final int PIN = 3;
    private static final int ARROW = 4;
    /** Space left and right of what is inside a row. */
    private static final int PAD = 6;
    private static final int ARROW_W = 15;
    private static final int ARROW_GAP = 4;
    private static final int OPEN_MS = 230;
    private static final int CLOSE_MS = 110;
    private static final int PAGE_MS = 280;
    /** A locked slider moves on only after the finger passes this much of a step. */
    private static final double STICKY = 0.7;
    private static final String[] STAR = {"...#...", "..###..", "#######", ".#####.", "..###..", ".##.##.", ".#...#."};
    private static final String[] LEFT = {"..#", ".#.", "#..", ".#.", "..#"};
    private static final String[] RIGHT = {"#..", ".#.", "..#", ".#.", "#.."};
    private static final String[] CROSS = {"#.....#", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#.....#"};
    private static final Row HERO = Row.hero();
    private static final Row PINNED = Row.section("Pinned");
    private static final Row HINT = Row.hint("Tap a star to pin a setting here");

    private record Hit(int kind, int index, Row row, int x, int y, int w, int h) {
        boolean has(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private final Host host;
    private final HudEditor.Store store;
    private final ColorPicker picker = new ColorPicker();
    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Double> moving = new HashMap<>();
    private int zone;
    private int tab;
    /** The list of keys, only while it covers the page. */
    private List<Row> keyRows;
    private int keyChosen;
    /** Looked up once, not every frame. */
    private String keyName;
    private double scrollBefore;
    private double scroll;
    private double maxScroll;
    private double lastScroll;
    /** Menu units per millisecond the page keeps moving after a flick. */
    private double fling;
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
    /** Menu size as drawn, and the point it shrinks towards. */
    private double zoom = 1;
    private double midX;
    private double midY;

    private boolean motion = true;
    private long opened = -1;
    private long closing = -1;
    private long toastUntil;
    private long now;
    private double marker = -1;
    private long lastDraw = -1;
    private long switched = -1000;
    /** How solid the whole menu is while it opens or closes, 0 to 1. */
    private double solid = 1;
    /** How far things move towards their place this frame, the same at any FPS. */
    private double glide = 1;

    public Menu(Host host, HudEditor.Store store, int tab) {
        this.host = host;
        this.store = store;
        this.tab = Math.max(0, Math.min(tab, Page.ALL.size() - 1));
    }

    public int tab() {
        return tab;
    }

    /** Starts the closing animation; closeDue turns true when it is over. */
    public void requestClose() {
        if (closing < 0) {
            closing = now;
            host.sound("close");
        }
    }

    public boolean closing() {
        return closing >= 0;
    }

    public boolean closeDue(long time) {
        return closing >= 0 && (!motion || time - closing >= CLOSE_MS);
    }

    private static double ease(double t) {
        double left = 1 - Math.max(0, Math.min(1, t));
        return 1 - left * left * left;
    }

    private static double overshoot(double t) {
        double left = Math.max(0, Math.min(1, t)) - 1;
        return 1 + 2.6 * left * left * left + 1.6 * left * left;
    }

    private static int tint(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
    }

    /** The time the moving decorations run on; it stands still when animations are off. */
    private double clock() {
        return motion ? now % 3_600_000 : 1234;
    }

    /** Drifting lights and streaks behind everything on the panel. */
    private void backdrop(Canvas c, int x, int y, int w, int h) {
        double t = clock();
        c.clip(x + 1, y + 1, x + w - 1, y + h - 1);
        c.glow(x + w * 0.45 + Math.sin(t / 1900) * 70, y + 8 + Math.cos(t / 2600) * 30, 340, 230, 0,
                tint(Theme.ACCENT, 0x70));
        c.glow(x + w - 80 + Math.cos(t / 2300) * 60, y + h - 10 + Math.sin(t / 1700) * 45, 310, 250, 0,
                tint(Theme.ACCENT_2, 0x55));
        // streaks of light cross the panel the way the lines cross the logo
        for (int i = 0; i < 4; i++) {
            double way = (t / (2600.0 + i * 700) + i * 0.29) % 1;
            double along = way * 520 - 260;
            double cx = x + w * (0.22 + i * 0.22) + along * 0.788;
            double cy = y + h * 0.5 - along * 0.616;
            int strength = (int) (Math.sin(way * Math.PI) * (i % 2 == 0 ? 0xC0 : 0x80));
            if (Theme.light(Theme.TEXT) < 0.5) {
                strength /= 3; // on a light panel strong streaks look like scratches
            }
            c.glow(cx, cy, 130 + i * 20, i % 2 == 0 ? 5 : 3, -38, tint(Theme.ACCENT_2, strength));
        }
        c.unclip();
        // and a light runs along the top edge, stopping where the corner is cut
        c.clip(x + 1, y, x + w - 16, y + 5);
        c.glow(x + (t % 3800) / 3800 * (w + 200) - 100, y + 1, 180, 6, 0, tint(Theme.ACCENT_2, 0xFF));
        c.unclip();
    }

    /** A flash of light that sweeps over a coloured shape every few seconds. */
    private void shine(Canvas c, int x, int y, int w, int h, int later) {
        double way = ((now + later) % 2800) / 650.0;
        if (!motion || way >= 1) {
            return;
        }
        c.clip(x + 3, y, x + w - 3, y + h);
        c.glow(x - 12 + (w + 24) * way, y + h / 2.0, 22, h * 2.4, 25, 0x90FFFFFF);
        c.unclip();
    }

    private void card(Canvas c, int x, int y, int w, int h, double lit) {
        Shapes.cutAcross(c, x, y, w, h, 8, Shapes.LEAN,
                Shapes.mix(Theme.CARD_FROM, tint(Theme.ACCENT, 0x70), lit),
                Shapes.mix(Theme.CARD_TO, tint(Theme.ACCENT_2, 0x1C), lit));
    }

    public void draw(Canvas c, int width, int height, long time) {
        motion = store.get("ui.motion", 1) > 0;
        long passed = lastDraw < 0 ? 0 : Math.max(0, Math.min(100, time - lastDraw));
        glide = !motion || lastDraw < 0 ? 1 : 1 - Math.exp(-passed / 55.0);
        lastDraw = time;
        now = time;
        if (opened < 0) {
            opened = time;
            switched = time;
            host.sound("open");
        }
        coast(passed);
        hits.clear();

        double shown = !motion ? 1 : ease((time - opened) / (double) OPEN_MS);
        if (closing >= 0) {
            shown = !motion ? 0 : 1 - ease((time - closing) / (double) CLOSE_MS);
        }
        solid = shown;
        c.alpha(solid);
        Shapes.rect(c, 0, 0, width, height, Theme.BACKDROP);

        int w = Math.min(width - 16, 440);
        int h = Math.min(height - 10, 256);
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        double size = Math.max(25, Math.min(100, store.get("menu.scale", 100))) / 100.0;
        // springs into place, a touch past full size and back
        double spring = !motion || closing >= 0 ? shown : overshoot((time - opened) / (double) OPEN_MS);
        zoom = size * (0.9 + 0.1 * spring);
        midX = width / 2.0;
        midY = height / 2.0;

        c.zoom(zoom, midX, midY);
        int corners = Shapes.TR | Shapes.BL;
        Shapes.cut(c, x + 3, y + 5, w, h, 16, corners, 0x55000000);
        Shapes.cut(c, x, y, w, h, 16, corners, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        int rail = w >= 360 ? 98 : 86;
        Shapes.cut(c, x, y, rail, h, 16, Shapes.BL, Theme.RAIL,
                Shapes.mix(Theme.RAIL, 0xF6000000 | (Theme.ACCENT & 0xFFFFFF), 0.14));
        backdrop(c, x, y, w, h);
        rail(c, x, y, rail, h);
        page(c, x + rail + 8, y, w - rail - 14, h);
        Shapes.cutEdge(c, x, y, w, h, 16, corners, Theme.EDGE);
        toast(c, x + rail + 8, y + h - 28, w - rail - 14);
        c.unzoom();

        // a tiny menu is hard to tap, so a normal sized way back sits above it
        if (size < 0.6) {
            int bw = c.textWidth("Full Size") + 30;
            int bx = (width - bw) / 2;
            Shapes.cutAcross(c, bx, 8, bw, 22, 8, Shapes.LEAN, Theme.ACCENT, Theme.ACCENT_2);
            Shapes.centered(c, "Full Size", width / 2, 16, Theme.ON_ACCENT);
            hits.add(new Hit(FULL_SIZE, 0, null, bx, 8, bw, 22));
        }
        c.alpha(1);
    }

    private void rail(Canvas c, int x, int y, int w, int h) {
        double t = clock();
        c.glow(x + 20, y + 19, 60, 60, 0, tint(Theme.ACCENT, (int) (0x70 + 0x30 * Math.sin(t / 700))));
        c.image("ball", x + 8, y + 7, 24, 0xFF);
        c.wave("Static", x + 37, y + 14, Theme.TEXT, Theme.ACCENT_2, t / 450);
        Shapes.rect(c, x + 8, y + 36, w - 16, 1, Theme.LINE);

        int count = Page.ALL.size();
        sideLeft = x;
        sideRight = x + w;
        sideTop = y + 39;
        sideBottom = y + h - 4;
        int step = Math.max(24, (sideBottom - sideTop) / count);
        sideMax = Math.max(0, step * count - (sideBottom - sideTop));
        if (!sideShown) {
            sideScroll = step * (tab + 1) - (sideBottom - sideTop);
            sideShown = true;
        }
        sideScroll = Math.max(0, Math.min(sideScroll, sideMax));
        int top = sideTop - (int) Math.round(sideScroll);
        // the blade glides to the chosen tab and stretches a little on the way
        marker = !motion || marker < 0 || Math.abs(marker - tab) < 0.02 ? tab : marker + (tab - marker) * glide;
        double behind = Math.min(1, Math.abs(tab - marker));
        c.clip(sideLeft, sideTop, sideRight, sideBottom);
        int markerY = top + (int) Math.round(marker * step) + 2;
        int stretch = (int) Math.round(behind * 6);
        int bladeY = markerY - (tab < marker ? stretch : 0);
        int bladeH = step - 4 + stretch;
        c.glow(x + w / 2.0, bladeY + bladeH / 2.0, w * 1.5, bladeH * 2.4, 0, tint(Theme.ACCENT, 0x60));
        Shapes.cutAcross(c, x + 5, bladeY, w - 10, bladeH, 9, Shapes.LEAN, Theme.ACCENT, Theme.ACCENT_2);
        shine(c, x + 5, bladeY, w - 10, bladeH, 0);
        for (int i = 0; i < count; i++) {
            int rowY = top + i * step;
            if (rowY + step <= sideTop || rowY >= sideBottom) {
                continue;
            }
            boolean on = i == tab;
            Page page = Page.ALL.get(i);
            Shapes.icon(c, page.icon(), x + 13, rowY + (step - 9) / 2, on ? Theme.ON_ACCENT : Theme.ACCENT);
            c.text(Shapes.fit(c, page.name(), w - 34), x + 28, rowY + (step - 7) / 2, on ? Theme.ON_ACCENT : Theme.MUTED);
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

    /** The rows of the open tab. Home is the banner, two quick rows and whatever is pinned. It fits unscrolled. */
    private List<Row> rows() {
        if (keyRows != null) {
            return keyRows;
        }
        if (tab > 0) {
            return Page.ALL.get(tab).rows();
        }
        Row preset = find("preset");
        Row layout = find("edit_hud");
        List<Row> list = new ArrayList<>(List.of(HERO, preset, layout, PINNED));
        int before = list.size();
        for (Page page : Page.ALL) {
            for (Row row : page.rows()) {
                if (row.canPin() && row != preset && row != layout && pinned(row)) {
                    list.add(row);
                }
            }
        }
        if (list.size() == before) {
            list.add(HINT);
        }
        return list;
    }

    private void openKeys() {
        List<Row> list = new ArrayList<>();
        list.add(Row.section("Choose a Key"));
        list.add(Row.key(-1, "Back"));
        List<String> keys = host.keys();
        for (int i = 0; i < keys.size(); i++) {
            list.add(Row.key(i, keys.get(i)));
        }
        keyChosen = host.key();
        keyRows = list;
        scrollBefore = scroll;
        scroll = 0;
        switched = now;
    }

    private void page(Canvas c, int x, int y, int w, int h) {
        Page page = Page.ALL.get(tab);
        double arrived = !motion ? 1 : ease((now - switched) / (double) PAGE_MS);

        c.title(page.name(), x + 6, y + 10, Theme.TEXT);
        c.text(Shapes.fit(c, page.about(), w - 76), x + 6, y + 26, Theme.FAINT);
        int closeX = x + w - 24;
        Shapes.cut(c, closeX, y + 10, 22, 22, 7, Shapes.LEAN, Theme.RAISED);
        Shapes.icon(c, CROSS, closeX + 8, y + 18, Theme.TEXT);
        hits.add(new Hit(CLOSE, 0, null, closeX - 8, y, 36, 40));
        // a short line under the title that breathes
        int line = (int) (c.titleWidth(page.name()) * (0.75 + 0.25 * Math.sin(clock() / 600)));
        Shapes.across(c, x + 6, y + 22, line, 1, Theme.ACCENT_2, Theme.ACCENT_2 & 0xFFFFFF);
        if (tab > 0) {
            String fps = host.info("fps") + " FPS";
            c.text(fps, closeX - 9 - c.textWidth(fps), y + 18, Theme.FAINT);
        }

        contentLeft = x;
        contentRight = x + w;
        contentTop = y + 40;
        contentBottom = y + h - 6;
        List<Row> rows = rows();

        int total = 0;
        for (Row row : rows) {
            total += row.height();
        }
        maxScroll = Math.max(0, total + 4 - (contentBottom - contentTop));
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        c.clip(contentLeft, contentTop, contentRight, contentBottom);
        int rowY = contentTop - (int) Math.round(scroll);
        int rowW = w - 6;
        int still = x;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (rowY + row.height() > contentTop && rowY < contentBottom) {
                // rows of a new page arrive one after the other
                double late = Math.max(0, Math.min(1, arrived * 1.6 - Math.min(6, i) * 0.1));
                if (late < 1) {
                    c.alpha(solid * late);
                }
                int at = x + (int) Math.round((1 - late) * 28);
                if (row.kind() == Row.Kind.SECTION) {
                    section(c, row.name(), at + 6, rowY + 8, rowW - 2 * PAD - 5);
                } else {
                    row(c, row, at + PAD, rowY, rowW - 2 * PAD);
                    int top = Math.max(rowY, contentTop);
                    int bottom = Math.min(rowY + row.height(), contentBottom);
                    if (row.canPin() && rowY + 17 > contentTop && rowY < contentBottom) {
                        hits.add(new Hit(PIN, i, row, still + 2, top,
                                19, Math.max(0, Math.min(rowY + 17, contentBottom) - top)));
                    }
                    int arrowTop = Math.max(rowY + 22, contentTop);
                    int arrowH = Math.min(rowY + row.height(), contentBottom) - arrowTop;
                    if (row.kind() == Row.Kind.SLIDER && arrowH > 0) {
                        // before the row, so the arrows win over it
                        hits.add(new Hit(ARROW, -1, row, still, arrowTop, PAD + ARROW_W + 3, arrowH));
                        hits.add(new Hit(ARROW, 1, row, still + rowW - PAD - ARROW_W - 3, arrowTop,
                                PAD + ARROW_W + 3, arrowH));
                    }
                    hits.add(new Hit(ROW, i, row, still, top, rowW, bottom - top));
                }
                if (late < 1) {
                    c.alpha(solid);
                }
            }
            rowY += row.height();
        }
        c.unclip();

        if (maxScroll > 0) {
            int track = contentBottom - contentTop - 8;
            int thumb = (int) Math.max(18, track * track / (track + maxScroll));
            int thumbY = contentTop + (int) Math.round((track - thumb) * scroll / maxScroll);
            Shapes.rect(c, x + w - 2, thumbY, 2, thumb, Theme.TRACK);
        }
    }

    /** Two little streaks, the section's name and a line that fades away. */
    private static void section(Canvas c, String name, int x, int y, int w) {
        Shapes.cut(c, x, y, 6, 7, 4, Shapes.LEAN, Theme.ACCENT);
        Shapes.cut(c, x + 5, y, 6, 7, 4, Shapes.LEAN, Theme.ACCENT_DEEP);
        c.text(name, x + 15, y, Theme.TEXT);
        int from = x + 22 + c.textWidth(name);
        Shapes.across(c, from, y + 3, x + w - from, 1, tint(Theme.ACCENT, 0xB0), tint(Theme.ACCENT, 0));
    }

    private void hero(Canvas c, int x, int y, int w) {
        double t = clock();
        int top = y + 2;
        Shapes.cutAcross(c, x - 5, top, w + 10, 69, 14, Shapes.TR | Shapes.BL, Theme.HERO, Theme.HERO_2);
        c.clip(x - 5, top, x + w + 5, top + 69);
        c.glow(x + w * 0.55 + Math.sin(t / 1300) * w * 0.3, top + 60, 200, 110, 0, tint(Theme.ACCENT_2, 0x80));
        c.glow(x + w * 0.35 + Math.cos(t / 1800) * w * 0.3, top, 180, 100, 0, tint(Theme.ACCENT, 0x90));
        for (int i = 0; i < 3; i++) {
            double at = x - 60 + ((t / 5000 + i / 3.0) % 1) * (w + 120);
            c.glow(at, top + 34, 150, 14 - i * 3, -38, tint(Theme.ACCENT_2, 0x90));
            c.glow(at + 17, top + 34, 110, 3, -38, 0xC0FFFFFF);
        }
        c.unclip();
        c.glow(x + 25, top + 22, 70, 70, 0, tint(Theme.ACCENT_2, (int) (0x80 + 0x40 * Math.sin(t / 600))));
        c.image("ball", x + 10, top + 7, 30, 0xFF);
        c.wave("Static", x + 48, top + 11, Theme.WHITE, Theme.ACCENT_2, t / 450);
        c.text("Quick settings", x + 48, top + 27, 0xC0FFFFFF);

        String[] ids = {"fps", "ping", "time"};
        String[] names = {"FPS", "Ping", "Time"};
        int each = (w - 20) / 3;
        for (int i = 0; i < 3; i++) {
            int tx = x + 12 + i * each;
            c.title(Shapes.fit(c, host.info(ids[i]), each * 2 / 3 - 4), tx, top + 43, Theme.WHITE);
            c.text(names[i], tx, top + 57, 0xA0FFFFFF);
        }
    }

    private boolean fingerOn(Row row) {
        return drag == Drag.NONE && pressed != null && pressed.row() == row && pressed.kind() == ROW;
    }

    private void row(Canvas c, Row row, int x, int y, int w) {
        if (row.kind() == Row.Kind.HERO) {
            hero(c, x, y, w);
            return;
        }
        if (row.kind() == Row.Kind.HINT) {
            Shapes.centered(c, Shapes.fit(c, row.name(), w), x + w / 2, y + 11, Theme.FAINT);
            return;
        }
        if (row.kind() == Row.Kind.KEY) {
            boolean chosen = row.min() == keyChosen;
            if (chosen || fingerOn(row)) {
                Shapes.cut(c, x - 4, y + 2, w + 8, row.height() - 4, 7, Shapes.LEAN, Theme.ACCENT_PALE);
            }
            c.text(Shapes.fit(c, row.name(), w - 60), x + 2, y + 9, row.min() < 0 ? Theme.ACCENT : Theme.TEXT);
            if (chosen) {
                c.text("Selected", x + w - 2 - c.textWidth("Selected"), y + 9, Theme.ACCENT);
            }
            return;
        }
        if (row.kind() == Row.Kind.COLORS) {
            picker.draw(c, host, x, y, w);
            return;
        }
        // every setting sits on its own card; a switched-on one is washed with colour
        double on = row.kind() == Row.Kind.SWITCH ? glide(row.id(), host.value(row.id()) > 0 ? 1 : 0) : 0;
        boolean touched = fingerOn(row) && (row.kind() == Row.Kind.SWITCH || row.kind() == Row.Kind.BUTTON);
        card(c, x - 5, y + 1, w + 10, row.height() - 3, touched ? 1 : on);
        int right = 0;
        int number = 0;
        String value = "";
        switch (row.kind()) {
            case SWITCH -> right = 30;
            case BUTTON -> right = c.textWidth(row.unit()) + 22;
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
            star = 12;
            Shapes.icon(c, STAR, x, y + 6, pinned(row) ? Theme.ACCENT : Shapes.mix(Theme.TRACK, Theme.FAINT, 0.45));
        }
        int valueW = value.isEmpty() ? 0 : c.textWidth(value) + 6;
        int nameW = w - star - (right > 0 ? right + 6 : 0) - valueW;
        c.text(Shapes.fit(c, row.name(), nameW), x + star, y + 6, Theme.TEXT);
        int helpW = row.kind() == Row.Kind.SLIDER || row.kind() == Row.Kind.CHOICE ? w : w - right - 6;
        String help = row.help();
        if (row.id().equals("ball.key")) {
            if (keyName == null) {
                keyName = host.info(row.id());
            }
            help = "Presses: " + keyName;
        } else if (row.id().startsWith("slot.")) {
            help = host.info(row.id());
        }
        c.text(Shapes.fit(c, help, helpW), x, y + 18, Theme.FAINT);

        switch (row.kind()) {
            case SWITCH -> {
                if (on > 0) {
                    c.glow(x + w - 15, y + 15, 58, 34, 0, tint(Theme.ACCENT_2, (int) (0x80 * on)));
                }
                Shapes.cutAcross(c, x + w - 30, y + 8, 30, 14, 7, Shapes.LEAN,
                        Shapes.mix(Theme.TRACK, Theme.ACCENT, on), Shapes.mix(Theme.TRACK, Theme.ACCENT_2, on));
                Shapes.cut(c, x + w - 27 + (int) Math.round(12 * on), y + 10, 12, 10, 5, Shapes.LEAN, Theme.WHITE);
            }
            case BUTTON -> {
                int down = fingerOn(row) ? 1 : 0;
                Shapes.cutAcross(c, x + w - right, y + 6 + down, right, 18, 8, Shapes.LEAN,
                        down > 0 ? Theme.ACCENT_DEEP : Theme.ACCENT, down > 0 ? Theme.ACCENT : Theme.ACCENT_2);
                shine(c, x + w - right, y + 6 + down, right, 18, 1100);
                Shapes.centered(c, row.unit(), x + w - right / 2, y + 12 + down, Theme.ON_ACCENT);
            }
            case INFO -> {
                String text = Shapes.fit(c, host.info(row.id()), w / 2);
                c.text(text, x + w - c.textWidth(text), y + 11, Theme.ACCENT);
            }
            case CHOICE -> {
                int each = w / row.choices().length;
                int chosen = Math.min(number, row.max()); // -1 means none
                Shapes.cut(c, x, y + 28, each * row.choices().length, 14, 6, Shapes.LEAN, Theme.TRACK);
                if (chosen >= 0) {
                    int at = x + (int) Math.round(each * glide(row.id(), chosen));
                    Shapes.cutAcross(c, at, y + 28, each, 14, 6, Shapes.LEAN, Theme.ACCENT, Theme.ACCENT_2);
                }
                for (int i = 0; i < row.choices().length; i++) {
                    Shapes.centered(c, Shapes.fit(c, row.choices()[i], each - 1),
                            x + each * i + each / 2, y + 32, i == chosen ? Theme.ON_ACCENT : Theme.MUTED);
                }
            }
            case SLIDER -> slider(c, row, x, y, w, number, value);
            default -> {
            }
        }
    }

    private void slider(Canvas c, Row row, int x, int y, int w, int number, String value) {
        c.text(value, x + w - c.textWidth(value), y + 6, Theme.ACCENT_LIGHT);
        double share = Math.max(0, Math.min(1, (number - row.min()) / (double) (row.max() - row.min())));
        boolean sliding = drag == Drag.SLIDE && pressed != null && pressed.row() == row;
        if (sliding) {
            moving.put(row.id(), share); // under the finger, no delay
        } else {
            share = glide(row.id(), share);
        }
        arrow(c, x, y + 26, LEFT, row, -1);
        arrow(c, x + w - ARROW_W, y + 26, RIGHT, row, 1);
        int tx = x + ARROW_W + ARROW_GAP;
        int tw = w - 2 * (ARROW_W + ARROW_GAP);
        int knob = tx + (int) Math.round(share * (tw - 11));
        Shapes.rect(c, tx, y + 32, tw, 4, Theme.TRACK);
        Shapes.across(c, tx, y + 32, knob - tx + 5, 4, Theme.ACCENT_DEEP, Theme.ACCENT_2);
        if (locks(row)) {
            int stops = (row.max() - row.min()) / row.step();
            for (int i = 0; i <= stops; i++) {
                int at = tx + (int) Math.round(5.5 + i * (tw - 11) / (double) stops) - 1;
                Shapes.rect(c, at, y + 33, 2, 2, at < knob + 5 ? Theme.WHITE : Theme.MUTED);
            }
        }
        // the knob is a leaning blade, a bit bigger while held
        int big = sliding ? 2 : 0;
        c.glow(knob + 5.5, y + 34, 30 + 8 * big, 30 + 8 * big, 0, tint(Theme.ACCENT_2, sliding ? 0xE0 : 0x80));
        Shapes.cut(c, knob - big, y + 27 - big, 11 + 2 * big, 14 + 2 * big, 5 + big, Shapes.LEAN, Theme.WHITE);
    }

    private void arrow(Canvas c, int x, int y, String[] picture, Row row, int way) {
        boolean down = drag == Drag.NONE && pressed != null && pressed.kind() == ARROW
                && pressed.row() == row && pressed.index() == way;
        Shapes.cut(c, x, y, ARROW_W, 15, 5, Shapes.LEAN, down ? Theme.ACCENT : Theme.RAISED);
        Shapes.icon(c, picture, x + 6, y + 5, down ? Theme.ON_ACCENT : Theme.ACCENT_LIGHT);
    }

    /** Sliders that count things lock to their numbers; percent sliders move freely. */
    private static boolean locks(Row row) {
        return !row.unit().equals("%");
    }

    private void toast(Canvas c, int x, int y, int w) {
        if (now >= toastUntil) {
            return;
        }
        double t = !motion ? 1 : ease(Math.min((1200 - (toastUntil - now)) / 150.0, (toastUntil - now) / 200.0));
        int tw = c.textWidth("Done") + 30;
        int tx = x + (w - tw) / 2;
        int ty = y + (int) Math.round((1 - t) * 8);
        c.alpha(solid * t);
        Shapes.cutAcross(c, tx, ty, tw, 20, 7, Shapes.LEAN, Theme.ACCENT, Theme.ACCENT_2);
        c.text("Done", tx + 15, ty + 7, Theme.ON_ACCENT);
        c.alpha(solid);
    }

    private Hit find(double x, double y) {
        for (Hit hit : hits) {
            if (hit.has(x, y)) {
                return hit;
            }
        }
        return null;
    }

    /** Keeps the page gliding after a flick. */
    private void coast(long passed) {
        if (drag == Drag.SCROLL && !inSide) {
            if (passed > 0) {
                fling = fling * 0.4 + (scroll - lastScroll) / passed * 0.6;
            }
        } else if (fling != 0) {
            scroll += fling * passed;
            fling *= Math.exp(-passed / 260.0);
            if (Math.abs(fling) < 0.02 || scroll <= 0 || scroll >= maxScroll) {
                fling = 0;
            }
            scroll = Math.max(0, Math.min(maxScroll, scroll));
        }
        lastScroll = scroll;
    }

    /** Where a finger is on the menu as drawn at full size. */
    private double menuX(double x) {
        return midX + (x - midX) / zoom;
    }

    private double menuY(double y) {
        return midY + (y - midY) / zoom;
    }

    public void down(double sx, double sy) {
        pressed = null;
        drag = Drag.NONE;
        zone = 0;
        inContent = false;
        inSide = false;
        if (closing >= 0) {
            return;
        }
        Hit full = find(sx, sy);
        if (full != null && full.kind() == FULL_SIZE) {
            pressed = full;
            return;
        }
        double x = menuX(sx);
        double y = menuY(sy);
        inContent = x >= contentLeft && x < contentRight && y >= contentTop && y < contentBottom;
        boolean coasting = Math.abs(fling) > 0.06;
        fling = 0;
        pressed = find(x, y);
        if (pressed != null && (pressed.kind() == FULL_SIZE // its place is in screen units
                || coasting && inContent)) {                // this touch only stops the page
            pressed = null;
        }
        if (inContent && isColors(pressed)) {
            zone = ColorPicker.zone(x, y, rowX(pressed), rowTop(pressed), rowWidth(pressed));
        }
        pressX = x;
        pressY = y;
        pressScroll = scroll;
        pressSide = sideScroll;
        inSide = x >= sideLeft && x < sideRight && y >= sideTop && y < sideBottom;
    }

    /** Sideways on a slider slides it; anything else in the page scrolls. */
    public void move(double sx, double sy) {
        if (closing >= 0 || pressed != null && pressed.kind() == FULL_SIZE) {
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
                lastScroll = scroll;
            }
        }
        if (drag == Drag.PICK) {
            picker.drag(host, zone, x, y, rowX(pressed), rowTop(pressed), rowWidth(pressed));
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
        if (locks(row) && (slideValue - row.min()) % row.step() == 0
                && Math.abs(stopAt(pressed, x) - (slideValue - row.min()) / (double) row.step()) <= STICKY) {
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
        host.sound("step");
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
        if (!motion) {
            fling = 0;
        }
        pressed = null;
        drag = Drag.NONE;
    }

    public void wheel(double amount) {
        fling = 0;
        scroll = Math.max(0, Math.min(maxScroll, scroll - amount * 24));
    }

    private void tap(Hit hit, double x, double y) {
        if (hit.kind() == CLOSE) {
            requestClose();
        } else if (hit.kind() == FULL_SIZE) {
            host.change("menu.scale", 100);
            host.sound("confirm");
        } else if (hit.kind() == ARROW) {
            Row row = hit.row();
            // FOV locks to fives when dragged; the arrows still reach every number
            int by = row.id().equals("fov") ? 1 : row.step();
            int value = host.value(row.id()) + hit.index() * by;
            host.change(row.id(), Math.max(row.min(), Math.min(row.max(), value)));
            host.sound("step");
        } else if (isColors(hit)) {
            picker.tap(host, x, y, rowX(hit), rowTop(hit), rowWidth(hit));
            host.sound("tap");
        } else if (hit.kind() == TAB) {
            if (tab != hit.index() || keyRows != null) {
                keyRows = null;
                keyName = null;
                tab = hit.index();
                switched = now;
                moving.clear();
                scroll = 0;
                fling = 0;
                toastUntil = 0;
                host.tabChanged(tab);
                host.sound("tap");
            }
        } else if (hit.kind() == PIN) {
            boolean on = !pinned(hit.row());
            store.set("fav." + hit.row().id(), on ? 1 : 0);
            store.save();
            host.sound(on ? "on" : "off");
        } else if (hit.row().kind() == Row.Kind.KEY) {
            if (hit.row().min() >= 0) {
                host.key(hit.row().min());
            }
            keyRows = null;
            keyName = null;
            scroll = scrollBefore;
            switched = now;
            host.sound(hit.row().min() >= 0 ? "confirm" : "tap");
        } else if (hit.row().id().equals("ball.key")) {
            openKeys();
            host.sound("tap");
        } else if (hit.row().kind() == Row.Kind.BUTTON) {
            host.press(hit.row().id());
            if (hit.row().id().endsWith("reset") || hit.row().id().startsWith("reset")) {
                toastUntil = now + 1200;
                host.sound("confirm");
            } else {
                host.sound("tap");
            }
        } else if (hit.row().kind() == Row.Kind.SWITCH) {
            boolean on = host.value(hit.row().id()) <= 0;
            host.change(hit.row().id(), on ? 1 : 0);
            host.sound(on ? "on" : "off");
        } else if (hit.row().kind() == Row.Kind.CHOICE && y >= rowTop(hit) + 24) {
            int each = rowWidth(hit) / hit.row().choices().length;
            int index = (int) Math.floor((x - rowX(hit)) / each);
            host.change(hit.row().id(), Math.max(0, Math.min(index, hit.row().max())));
            host.sound("tap");
        } else if (isSlider(hit) && y >= rowTop(hit) + 24) {
            host.change(hit.row().id(), valueAt(hit, x));
            host.sound("step");
        }
    }

    private static boolean isColors(Hit hit) {
        return hit != null && hit.kind() == ROW && hit.row().kind() == Row.Kind.COLORS;
    }

    private static int rowX(Hit hit) {
        return hit.x() + PAD;
    }

    private static int rowWidth(Hit hit) {
        return hit.w() - 2 * PAD;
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
        int trackX = rowX(hit) + ARROW_W + ARROW_GAP;
        int trackW = rowWidth(hit) - 2 * (ARROW_W + ARROW_GAP);
        double share = Math.max(0, Math.min(1, (x - trackX - 5) / (trackW - 11)));
        Row row = hit.row();
        return share * (row.max() - row.min()) / row.step();
    }

    private static int valueAt(Hit hit, double x) {
        Row row = hit.row();
        return Math.min(row.max(), row.min() + (int) Math.round(stopAt(hit, x)) * row.step());
    }
}
