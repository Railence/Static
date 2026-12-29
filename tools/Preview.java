import dev.staticmod.ui.*;
import dev.staticmod.ui.Canvas;
import dev.staticmod.ui.Menu;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.imageio.ImageIO;

/** Draws the menu outside the game and checks the finger handling. Uses Static's own font, at the game's sizes. */
public class Preview {
    static final class Memory implements HudEditor.Store {
        final Map<String, Double> map = new HashMap<>();
        public double get(String k, double f) { return map.getOrDefault(k, f); }
        public void set(String k, double v) { map.put(k, v); }
        public void save() {}
        final Map<String, String> words = new HashMap<>();
        public String text(String k, String f) { return words.getOrDefault(k, f); }
        public void setText(String k, String v) { words.put(k, v); }
    }

    static BufferedImage atlas;
    static BufferedImage glow;
    static Font bodyFont;
    static Font headingFont;

    static final class Screen implements Canvas {
        final BufferedImage image;
        final Graphics2D g;
        final int w, h, s;

        Screen(int w, int h, int s) {
            this.w = w;
            this.h = h;
            this.s = s;
            image = new BufferedImage(w * s, h * s, BufferedImage.TYPE_INT_RGB);
            g = image.createGraphics();
            // a pretend world behind the menu
            g.setPaint(new GradientPaint(0, 0, new Color(0x6FA8FF), 0, h * s, new Color(0xBFD9FF)));
            g.fillRect(0, 0, w * s, h * s);
            Random r = new Random(7);
            for (int x = 0; x < w * s; x += 32) {
                int top = h * s * 6 / 10 + (int) (Math.sin(x / 150.0) * 40) / 32 * 32;
                for (int y = top; y < h * s; y += 32) {
                    int v = r.nextInt(22);
                    g.setColor(y == top ? new Color(70 + v, 150 + v, 60) : new Color(105 + v, 78 + v, 52));
                    g.fillRect(x, y, 32, 32);
                }
            }
        }

        public int scale() { return s; }

        private double alpha = 1;

        public void alpha(double factor) { alpha = Math.max(0, Math.min(1, factor)); }

        private int fade(int argb) {
            return ((int) ((argb >>> 24) * alpha) << 24) | (argb & 0xFFFFFF);
        }

        public void across(int x1, int y1, int x2, int y2, int left, int right) {
            calls++;
            if (x2 <= x1 || y2 <= y1) return;
            g.setPaint(new GradientPaint(x1, 0, new Color(fade(left), true), x2, 0, new Color(fade(right), true)));
            g.fillRect(x1, y1, x2 - x1, y2 - y1);
        }

        private static final Map<Integer, BufferedImage> tinted = new HashMap<>();

        /** The glow picture in one colour, as the game tints it. */
        private static BufferedImage tinted(int rgb) {
            return tinted.computeIfAbsent(rgb, key -> {
                BufferedImage out = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
                for (int x = 0; x < 256; x++) {
                    for (int y = 0; y < 256; y++) {
                        out.setRGB(x, y, (glow.getRGB(x, y) & 0xFF000000) | key);
                    }
                }
                return out;
            });
        }

        public void glow(double x, double y, double w, double h, double degrees, int argb) {
            calls++;
            java.awt.geom.AffineTransform kept = g.getTransform();
            Composite composite = g.getComposite();
            g.translate(x * s, y * s);
            g.rotate(Math.toRadians(degrees));
            g.scale(w * s / 256, h * s / 256);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (fade(argb) >>> 24) / 255f));
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(tinted(argb & 0xFFFFFF), -128, -128, null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setComposite(composite);
            g.setTransform(kept);
        }

        public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
            calls++;
            top = fade(top);
            bottom = fade(bottom);
            g.setPaint(new GradientPaint(0, y1, new Color(top, true), 0, y2, new Color(bottom, true)));
            g.fillRect(x1, y1, x2 - x1, y2 - y1);
        }

        public void image(String name, int x, int y, int size, int alpha255) {
            try {
                BufferedImage picture = ImageIO.read(new File(
                        "../src/main/resources/assets/static/textures/gui/" + name + "_" + size * s + ".png"));
                Composite kept = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        (float) (alpha * alpha255 / 255.0)));
                g.drawImage(picture, x * s, y * s, null);
                g.setComposite(kept);
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }

        /** Reads the same picture the game uses. */
        public void corner(int x, int y, int radius, int thickness, int which, int argb) {
            calls++;
            argb = fade(argb);
            int[] at = Atlas.at(radius, thickness);
            for (int i = 0; i < radius; i++) {
                for (int j = 0; j < radius; j++) {
                    int a = atlas.getRGB(at[0] + (which & 1) * radius + i, at[1] + (which >> 1) * radius + j) >>> 24;
                    a = a * (argb >>> 24) / 255;
                    if (a > 0) {
                        g.setColor(new Color((a << 24) | (argb & 0xFFFFFF), true));
                        g.fillRect(x + i, y + j, 1, 1);
                    }
                }
            }
        }

        static int calls;

        public void pixels(int x1, int y1, int x2, int y2, int argb) {
            calls++;
            if (x2 <= x1 || y2 <= y1) return;
            g.setColor(new Color(fade(argb), true));
            g.fillRect(x1, y1, x2 - x1, y2 - y1);
        }

        public void item(Object stack, int x, int y) {
        }

        /** The game's font sizes, from assets/static/font: 10 units for text and 15 for headings. */
        private double width(String text, Font font) {
            return font.getStringBounds(text, g.getFontRenderContext()).getWidth();
        }

        public int textWidth(String text) { return (int) Math.ceil(width(text, bodyFont.deriveFont(10f * s)) / s); }

        public int titleWidth(String text) { return (int) Math.ceil(width(text, headingFont.deriveFont(15f * s)) / s); }

        /** baseline is in screen pixels. */
        private void write(String text, double x, double baseline, int argb, Font font) {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(fade(argb), true));
            g.setFont(font);
            g.drawString(text, (float) x, (float) baseline);
        }

        public void text(String text, int x, int y, int argb) {
            write(text, x * s, (y + 7) * s, argb, bodyFont.deriveFont(10f * s));
        }

        /** The game draws headings 3.35 units lower, on the same kind of baseline 7 units down. */
        public void title(String text, int x, int y, int argb) {
            write(text, x * s, (y + 10.35) * s, argb, headingFont.deriveFont(15f * s));
        }

        public void wave(String text, int x, int y, int from, int to, double phase) {
            for (int i = 0; i < text.length(); i++) {
                title(text.substring(i, i + 1), x + titleWidth(text.substring(0, i)), y,
                        Shapes.mix(from, to, 0.5 + 0.5 * Math.sin(phase - i * 0.7)));
            }
        }

        private final Deque<Shape> clips = new ArrayDeque<>();
        private Shape noClip;

        public void clip(int x1, int y1, int x2, int y2) {
            Shape before = g.getClip();
            clips.push(before == null ? everything() : before);
            g.clipRect(x1 * s, y1 * s, (x2 - x1) * s, (y2 - y1) * s);
        }

        private Shape everything() {
            return new Rectangle(-100000, -100000, 200000, 200000);
        }

        public void unclip() { g.setClip(clips.pop()); }

        private java.awt.geom.AffineTransform before;

        public void zoom(double f, double x, double y) {
            before = g.getTransform();
            g.translate(x * s, y * s);
            g.scale(f, f);
            g.translate(-x * s, -y * s);
        }

        public void unzoom() { g.setTransform(before); }
    }

    static final class Host implements Menu.Host {
        final Map<String, Integer> values = new HashMap<>(Map.of("render", 12, "sim", 8, "bright", 50,
                "fov", 70, "menu.scale", 100, "bob", 1, "clouds", 2, "ball.size", 1, "ball.opacity", 65, "preset", -1));
        final java.util.List<String> log = new ArrayList<>();

        Host() {
            values.put("ball.holdTime", 10);
        }

        public int value(String id) { return values.getOrDefault(id, 0); }
        public void change(String id, int v) { values.put(id, v); log.add(id + "=" + v); }
        public String info(String id) {
            return switch (id) {
                case "launcher" -> "DroidBridge";
                case "finger" -> "On";
                case "tap" -> "On";
                case "camera" -> "100%";
                case "resolution" -> "50%";
                case "version" -> "1.4.0";
                case "ball.key" -> keys().get(chosenKey);
                case "key" -> "Right Shift";
                case "fps" -> "60";
                case "ping" -> "42 ms";
                case "time" -> "20:15";
                default -> "";
            };
        }
        public void press(String id) { log.add("press " + id); }
        final java.util.List<String> sounds = new ArrayList<>();
        public void sound(String name) { sounds.add(name); }
        public void tabChanged(int tab) { log.add("tab " + tab); }
        public void close() { log.add("close"); }
        final int[] colors = {Theme.DEFAULT_PRIMARY, Theme.DEFAULT_SECONDARY};
        public int color(int slot) { return colors[slot]; }
        public void color(int slot, int rgb) { colors[slot] = rgb; Theme.apply(colors[0], colors[1]); }
        public void saveColors() { log.add("saved colours"); }
        int chosenKey;
        public java.util.List<String> keys() { return java.util.List.of("Esc", "Jump", "Sneak", "Drop Selected Item"); }
        public int key() { return chosenKey; }
        public void key(int i) { chosenKey = i; }
    }

    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
        System.out.println("ok: " + what);
    }

    static void save(Screen screen, String name) throws Exception {
        ImageIO.write(screen.image, "png", new File(name + ".png"));
    }

    static Screen render(Menu menu, int w, int h, long time) {
        Screen screen = new Screen(w, h, 2);
        menu.draw(screen, w, h, time);
        return screen;
    }

    static void tap(Menu menu, double x, double y) {
        menu.down(x, y);
        menu.up(x, y);
    }

    /** Frames at 25 a second: open on Home, visit Video and Controls, flip a switch, close. */
    static void film() throws Exception {
        new File("out/film").mkdirs();
        Host host = new Host();
        host.values.put("sensitivity", 140);
        host.values.put("preset", 0);
        Memory store = new Memory();
        store.set("fav.render", 1);
        Menu menu = new Menu(host, store, 0);
        long start = 100_000;
        for (int frame = 0; frame < 175; frame++) {
            long time = start + frame * 40;
            if (frame == 60) tap(menu, 100, 46 + 30 + 15);       // Video
            if (frame == 100) tap(menu, 100, 46 + 60 + 15);      // Controls
            if (frame == 130) tap(menu, 300, 47 + 20 + 45 + 20 + 16);
            if (frame == 166) menu.requestClose();
            save(render(menu, 585, 270, time), String.format("out/film/%03d", frame));
        }
    }

    private static void press(HudEditor editor, Screen screen, String id) {
        editor.draw(screen, screen.w, screen.h);
        int[] at = editor.find(id);
        check(at != null, "HUD editor has button " + id);
        editor.down(at[0], at[1]);
        editor.up(at[0], at[1]);
        editor.draw(screen, screen.w, screen.h);
    }

    private static final Hud.Info[] PLAYING = {Hud.Info.text("60 FPS"), Hud.Info.text("120  64  -30"),
            Hud.Info.text("North"), Hud.Info.text("20:15"), Hud.Info.text("42 ms"),
            Hud.Info.gear(new Hud.Gear(null, 1, "363"), new Hud.Gear(null, 0.7, "370"), new Hud.Gear(null, 0.4, "198"),
                    new Hud.Gear(null, 0.1, "23")),
            Hud.Info.gear(new Hud.Gear(null, 0.6, "937"))};

    private static void shortcutTests() throws Exception {
        Memory store = new Memory();
        Shortcuts.addExamples(store);
        check(Shortcuts.type(store, 0) == Shortcuts.SEND && Shortcuts.type(store, 3) == Shortcuts.EMPTY,
                "three ready-made shortcuts");
        store.set("short.1.type", 0);
        Shortcuts.addExamples(store);
        check(Shortcuts.type(store, 0) == Shortcuts.EMPTY, "a removed example stays removed");
        store.set("short.1.type", 1);
        check(Shortcuts.expand("at {coords} y={y}", 1, 64, -3).equals("at 1 64 -3 y=64"), "coords are filled in");
        check(Shortcuts.expand("a".repeat(250) + "{coords}", 100, 64, -100).length() == 256, "long messages are cut");
        store.set("short.4.type", Shortcuts.KEY);
        store.setText("short.4.keylabel", "Jump");
        check(Shortcuts.name(store, 3).equals("Jump"), "a key shortcut is named after its key");

        for (int[] size : new int[][] {{585, 270, 2}, {320, 180, 3}}) {
            ShortcutGrid grid = ShortcutGrid.centred(size[0], size[1]);
            check(grid.x() >= 0 && grid.y() >= 0 && grid.y() + grid.h() <= size[1], "list fits at " + size[0]);
            check(grid.hit(grid.x() + 20, grid.y() + 40) == 0 && grid.hit(grid.x() + grid.w() - 20, grid.y() + 40) == 3
                    && grid.hit(grid.x() + 20, grid.y() + 40 + 58) == 4, "list tiles can be tapped");
            check(grid.hit(grid.x() + grid.w() - 12, grid.y() + 12) == ShortcutGrid.CLOSE
                    && grid.hit(grid.x() + 30, grid.y() + grid.h() - 14) == ShortcutGrid.EDIT
                    && grid.hit(1, 1) == ShortcutGrid.OUTSIDE, "list close, edit and outside");
            Screen screen = new Screen(size[0], size[1], size[2]);
            grid.draw(screen, store, -1);
            save(screen, "out/" + size[0] + "-shortcuts");
        }

        // buttons on screen are placed and styled like any HUD box
        HudEditor editor = new HudEditor(store, () -> { });
        Screen screen = new Screen(585, 270, 2);
        editor.draw(screen, 585, 270);
        save(screen, "out/585-hud-shortcuts");
        Hud.Info[] infos = new Hud.Info[Hud.KEYS.length];
        for (int i = 0; i < 4; i++) {
            infos[Hud.FIRST_SHORTCUT + i] = Hud.Info.text(Shortcuts.name(store, i));
        }
        int[][] boxes = new int[Hud.KEYS.length][];
        Screen playing = new Screen(585, 270, 2);
        Hud.draw(playing, store, infos, 585, 270, boxes);
        int[] first = boxes[Hud.FIRST_SHORTCUT];
        check(first != null && first[2] == 44 && first[3] == 44 && boxes[0] == null, "screen buttons are big squares");
        int[] last = boxes[Hud.FIRST_SHORTCUT + 3];
        check(first[1] == 4 && last[1] == 4 && Math.abs((first[0] + last[0] + 44) / 2 - 292) <= 1,
                "they sit in a centred row at the top");
        save(playing, "out/585-buttons");
        int x = first[0] + first[2] / 2;
        int y = first[1] + first[3] / 2;
        editor.down(x, y);
        editor.up(x, y);
        editor.draw(screen, 585, 270);
        press(editor, screen, "on");
        check(store.get("hud.s1.on", 0) == 1, "editor switches a button on");
    }

    private static ShortcutEditor editor;
    private static Screen paper;
    private static Memory shorts;

    private static void redraw() {
        editor.draw(paper, null);
        for (String what : new String[] {"name", "text"}) {
            String value = shorts.text(Shortcuts.setting(editor.slot(), what), "");
            editor.typing(paper, what, value, value.length(), false);
        }
    }

    private static void tap(String id) {
        redraw();
        int[] at = editor.find(id);
        check(at != null, "shortcut editor has " + id);
        editor.down(at[0], at[1]);
        editor.up(at[0], at[1]);
        redraw();
    }

    private static void editorTests() throws Exception {
        for (int[] size : new int[][] {{585, 270, 2}, {320, 180, 3}}) {
            shorts = new Memory();
            Shortcuts.addExamples(shorts);
            boolean[] closed = {false};
            editor = new ShortcutEditor(shorts, new ShortcutEditor.Host() {
                public java.util.List<String> keyNames() { return java.util.List.of("Esc", "Toggle GUI", "Jump"); }
                public java.util.List<String> keyIds() { return java.util.List.of("esc", "gui", "key.jump"); }
                public void close() { closed[0] = true; }
                public void moveButtons() { }
                public void refresh() { }
            }, 2);
            editor.resize(size[0], size[1]);
            ShortcutEditor.Area p = editor.panel();
            check(p.x() >= 0 && p.y() >= 0 && p.x() + p.w() <= size[0] && p.y() + p.h() <= size[1],
                    "editor fits at " + size[0]);
            paper = new Screen(size[0], size[1], size[2]);
            redraw();
            save(paper, "out/" + size[0] + "-editor");
            tap("slot3");
            paper = new Screen(size[0], size[1], size[2]);
            redraw();
            save(paper, "out/" + size[0] + "-editor-new");
            tap("new3");
            check(Shortcuts.type(shorts, 3) == Shortcuts.KEY && shorts.get("hud.s4.on", 0) == 1,
                    "new shortcut gets a screen button");
            tap("keys");
            paper = new Screen(size[0], size[1], size[2]);
            redraw();
            save(paper, "out/" + size[0] + "-editor-keys");
            tap("key2");
            check(Shortcuts.name(shorts, 3).equals("Jump"), "key is chosen");
            tap("color4");
            check(shorts.get("hud.s4.color", 0) == 4, "editor picks a colour");
            tap("screen");
            check(shorts.get("hud.s4.on", 1) == 0, "screen button can be switched off");
            tap("type1");
            tap("coords");
            check(Shortcuts.message(shorts, 3).equals("{coords}"), "coords chip adds the word");
            String longText = "abcdefgh ".repeat(28) + "END";
            ShortcutEditor.Area line = editor.field("text");
            String tail = editor.typing(paper, "text", longText, longText.length(), true);
            String head = editor.typing(paper, "text", longText, 0, true);
            check(tail.endsWith("END") && paper.textWidth(tail) <= line.w() - 14,
                    "a long message shows its end while typing there");
            check(head.startsWith("abc") && paper.textWidth(head) <= line.w() - 14, "and its start at the start");
            tap("copy");
            check(editor.slot() == 4 && Shortcuts.message(shorts, 4).equals("{coords}")
                    && shorts.get("hud.s5.color", 0) == 4, "duplicate copies into a free place");
            tap("delete");
            check(Shortcuts.type(shorts, 4) == Shortcuts.SEND, "delete asks first");
            tap("delete");
            check(Shortcuts.type(shorts, 4) == Shortcuts.EMPTY && Shortcuts.message(shorts, 4).isEmpty(),
                    "delete empties the place");
            tap("done");
            check(closed[0], "editor closes");
        }
        // eight buttons still fit on a small screen, on two rows
        Memory many = new Memory();
        Hud.Info[] infos = new Hud.Info[Hud.KEYS.length];
        for (int i = 0; i < Shortcuts.COUNT; i++) {
            many.set(Shortcuts.setting(i, "type"), Shortcuts.SEND);
            many.setText(Shortcuts.setting(i, "name"), i % 2 == 0 ? "My Coords" : "Spawn");
            many.set("hud.s" + (i + 1) + ".on", 1);
            infos[Hud.FIRST_SHORTCUT + i] = Hud.Info.text("x");
        }
        for (int style = 0; style < 6; style++) {
            many.set("hud.look", style);
            int[][] boxes = new int[Hud.KEYS.length][];
            Screen screen = new Screen(320, 180, 3);
            Hud.draw(screen, many, infos, 320, 180, boxes);
            boolean inside = true;
            for (int i = Hud.FIRST_SHORTCUT; i < Hud.KEYS.length; i++) {
                for (int j = Hud.FIRST_SHORTCUT; j < i; j++) {
                    inside &= Math.abs(boxes[i][0] - boxes[j][0]) >= 44 || Math.abs(boxes[i][1] - boxes[j][1]) >= 44;
                }
                inside &= boxes[i][0] >= 0 && boxes[i][0] + 44 <= 320;
            }
            check(inside, "eight buttons fit without overlapping, style " + style);
            save(screen, "out/320-tiles" + style);
        }
    }

    private static void hudTests() throws Exception {
        Memory saved = new Memory();
        boolean[] done = {false};
        HudEditor editor = new HudEditor(saved, () -> done[0] = true);
        Screen screen = new Screen(585, 270, 2);
        editor.draw(screen, 585, 270);
        save(screen, "out/585-hud-editor");
        editor.down(12, 12);
        editor.move(200, 200);
        editor.up(200, 200);
        check(saved.get("hud.fps.x", 0) > 0.2 && saved.get("hud.fps.y", 0) > 0.5, "HUD box can be dragged");
        press(editor, screen, "reset");
        check(saved.get("hud.fps.x", 0) > 0.2, "Reset All asks first");
        press(editor, screen, "reset");
        check(saved.get("hud.fps.x", 9) == 0, "Reset All puts boxes back");
        // a tap selects a box; a tiny wobble does not move it
        editor.down(12, 12);
        editor.move(13, 13);
        editor.up(13, 13);
        editor.draw(screen, 585, 270);
        check(editor.find("size+") != null && saved.get("hud.fps.x", 9) == 0, "tap selects without moving");
        press(editor, screen, "size+");
        press(editor, screen, "size+");
        check(saved.get("hud.fps.size", 0) == 120, "size steps up");
        press(editor, screen, "look+");
        check(saved.get("hud.fps.look", -1) == 0, "style steps");
        press(editor, screen, "look-");
        press(editor, screen, "look-");
        check(saved.get("hud.fps.look", -1) == 5, "style wraps round");
        press(editor, screen, "color4");
        check(saved.get("hud.fps.color", 0) == 4, "colour is picked");
        press(editor, screen, "on");
        check(saved.get("hud.fps.on", 0) == 1, "box switches on");
        press(editor, screen, "all");
        check(saved.get("hud.look", -1) == 5 && saved.get("hud.armor.color", 0) == 4
                && saved.get("hud.ping.size", 0) == 120, "Use For All copies style, colour and size");
        press(editor, screen, "one");
        check(saved.get("hud.fps.size", 0) == 100 && saved.get("hud.ping.size", 0) == 120, "Reset resets one box");
        press(editor, screen, "ok");
        check(editor.find("done") != null, "OK goes back");
        // snapping: dropped near the middle of the screen, the box lands on it
        editor.down(12, 12);
        editor.move(12 + 292 - 30, 100);
        editor.draw(screen, 585, 270);
        save(screen, "out/585-hud-snap");
        editor.up(12 + 292 - 30, 100);
        int width = 0;
        for (int w = 20; w < 120; w++) {
            double left = 4 + saved.get("hud.fps.x", 0) * (585 - w - 8);
            if (Math.abs(left + w / 2.0 - 292) <= 1) {
                width = w;
                break;
            }
        }
        check(width > 0, "box snaps to the middle");
        press(editor, screen, "snap");
        check(saved.get("hud.snap", 1) == 2, "snap mode changes");
        press(editor, screen, "done");
        check(done[0], "Done leaves the editor");

        // the armor panel, on a small screen too
        for (int[] size : new int[][] {{585, 270, 2}, {320, 180, 3}}) {
            Memory look = new Memory();
            HudEditor armor = new HudEditor(look, () -> { });
            Screen small = new Screen(size[0], size[1], size[2]);
            armor.draw(small, size[0], size[1]);
            int x = size[0] - 12;
            int y = (int) (size[1] * 0.5);
            armor.down(x, y);
            armor.up(x, y);
            armor.draw(small, size[0], size[1]);
            check(armor.find("row") != null, "armor has a layout button at " + size[0]);
            save(small, "out/" + size[0] + "-hud-armor");
        }

        // every style; then sizes, colours and the row layout
        for (int style = 0; style < 6; style++) {
            Memory look = new Memory();
            look.set("hud.look", style);
            Screen hud = new Screen(585, 270, 2);
            Hud.draw(hud, look, PLAYING, 585, 270);
            save(hud, "out/585-hud" + style);
        }
        for (int style : new int[] {3, 4}) {
            Memory mixed = new Memory();
            mixed.set("hud.look", style);
            String[] keys = Hud.KEYS;
            for (int i = 0; i < keys.length; i++) {
                mixed.set("hud." + keys[i] + ".color", new int[] {4, 10, 7, 3, 1, 8, 5}[i % 7]);
            }
            mixed.set("hud.fps.size", 150);
            mixed.set("hud.armor.row", 1);
            mixed.set("hud.armor.numbers", 1);
            mixed.set("hud.armor.x", 0.5);
            mixed.set("hud.armor.y", 1);
            mixed.set("hud.held.numbers", 2);
            Screen hud = new Screen(585, 270, 2);
            Hud.draw(hud, mixed, PLAYING, 585, 270);
            save(hud, "out/585-hudmix" + style);
        }
    }

    private static void trackpadTests() {
        java.util.List<String> did = new java.util.ArrayList<>();
        Trackpad pad = new Trackpad(new Trackpad.Mouse() {
            public void move(double x, double y) { did.add("move " + Math.round(x) + " " + Math.round(y)); }
            public void button(boolean down) { did.add(down ? "down" : "up"); }
        });
        pad.size(2000, 1000, 1);
        pad.place(1000, 500);
        pad.down(1, 0.1, 0.1, 0);
        pad.up(1, 80);
        check(did.equals(java.util.List.of("move 1000 500", "down", "up")), "a tap clicks at the cursor: " + did);
        did.clear();
        pad.down(2, 0.5, 0.5, 1000);
        pad.move(2, 0.6, 0.5, 1050);
        pad.up(2, 1100);
        check(pad.x() == 1200 && pad.y() == 500 && !did.contains("down"), "sliding only moves: " + did);
        did.clear();
        pad.down(3, 0.5, 0.5, 2000);
        pad.tick(2400);
        pad.move(3, 0.5, 0.7, 2450);
        pad.up(3, 2500);
        check(did.equals(java.util.List.of("move 1200 500", "down", "move 1200 700", "up")),
                "holding then sliding drags: " + did);
        pad.place(5000, -5);
        check(pad.x() == 1999 && pad.y() == 0, "the cursor stays on the screen");
    }

    public static void main(String[] args) throws Exception {
        trackpadTests();
        new File("out").mkdirs();
        atlas = ImageIO.read(new File("../src/main/resources/assets/static/textures/gui/shapes.png"));
        glow = ImageIO.read(new File("../src/main/resources/assets/static/textures/gui/glow.png"));
        String fonts = "../src/main/resources/assets/static/font/";
        bodyFont = Font.createFont(Font.TRUETYPE_FONT, new File(fonts + "oxanium_semibold.ttf"));
        headingFont = Font.createFont(Font.TRUETYPE_FONT, new File(fonts + "oxanium_bold.ttf"));
        String[] names = {"home", "video", "controls", "hud", "sound", "menu", "ball"};
        // 585x270 is a 2340x1080 phone at 50% resolution; 320x240 is Minecraft's smallest
        for (int[] size : new int[][] {{585, 270}, {320, 240}}) {
            for (int tab = 0; tab < names.length; tab++) {
                Menu menu = new Menu(new Host(), new Memory(), tab);
                menu.draw(new Screen(size[0], size[1], 2), size[0], size[1], 0);
                Screen.calls = 0;
                save(render(menu, size[0], size[1], 1000), "out/" + size[0] + "-" + names[tab]);
                System.out.println("draw steps " + size[0] + " " + names[tab] + ": " + Screen.calls);
            }
        }

        // finger checks on the phone size: panel x=72 y=7 w=440 h=256, page x=178 w=328, rows from y=47
        Host host = new Host();
        Memory pins = new Memory();
        Menu menu = new Menu(host, pins, 1);
        render(menu, 585, 270, 0);
        render(menu, 585, 270, 1000);
        check(host.sounds.equals(java.util.List.of("open")), "opening makes one sound: " + host.sounds);
        // Video: section, preset (67..114), render (114..159), brightness, field of view (204..249)
        tap(menu, 184 + 20, 102);
        check(host.values.get("preset") == 0, "preset can be tapped");
        tap(menu, 400, 148);
        check(host.values.get("render") > 12, "tapping a slider sets it: " + host.values.get("render"));
        tap(menu, 188, 122);
        check(pins.map.get("fav.render") == 1 && host.sounds.contains("on"), "star pins a setting");
        int render = host.values.get("render");
        menu.down(300, 148);
        menu.move(302, 80);
        menu.up(302, 80);
        check(host.values.get("render") == render, "scrolling over a slider does not change it");
        render(menu, 585, 270, 1100);
        tap(menu, 100, 61);                             // Home tab
        check(menu.tab() == 0, "Home tab opens");
        save(render(menu, 585, 270, 1150), "out/585-arriving");
        render(menu, 585, 270, 2000);
        save(render(menu, 585, 270, 2100), "out/585-pinned");
        menu.wheel(-20);
        save(render(menu, 585, 270, 2150), "out/585-pinned-bottom");
        tap(menu, 300, 242);                            // the pinned render distance slider
        check(host.values.get("render") != render, "a pinned slider works on Home");
        render(menu, 585, 270, 2200);
        tap(menu, 188, 216);
        check(pins.map.get("fav.render") == 0, "star unpins");
        render(menu, 585, 270, 2300);
        tap(menu, 100, 46 + 6 * 26 + 13);
        check(menu.tab() == 6, "all tabs fit without scrolling: " + menu.tab());
        render(menu, 585, 270, 2400);
        render(menu, 585, 270, 2650);
        // Ball tab: section, action (67..114), hold time, keybind (159..191), section, size (211..258)
        tap(menu, 184 + 3 * 77 + 20, 102);
        check(host.values.get("ball.hold") == 3, "hold action can be chosen");
        render(menu, 585, 270, 2680);
        save(render(menu, 585, 270, 2800), "out/585-ball-hold");
        tap(menu, 300, 175);                            // Keybind: Change
        render(menu, 585, 270, 2900);
        save(render(menu, 585, 270, 3200), "out/585-keys");
        tap(menu, 300, 154);                            // Back, Esc, Jump, Sneak
        check(host.chosenKey == 2 && host.sounds.contains("confirm"), "a key can be picked: " + host.chosenKey);
        render(menu, 585, 270, 3300);
        render(menu, 585, 270, 3600);
        tap(menu, 184 + 3 * 77 + 20, 246);              // Size: Huge
        check(host.values.get("ball.size") == 3, "choice can be tapped");
        tap(menu, 493, 28);
        check(menu.closing() && !menu.closeDue(3650) && menu.closeDue(3800) && host.sounds.contains("close"),
                "close button fades the menu out");
        render(menu, 585, 270, 3660);
        save(render(menu, 585, 270, 3660), "out/585-closing");
        int ball = host.values.get("ball.size");
        tap(menu, 184 + 20, 246);
        check(host.values.get("ball.size") == ball, "a closing menu ignores touches");

        // switches play their own sounds; animations can be turned off
        Host toggler = new Host();
        Memory still = new Memory();
        still.set("ui.motion", 0);
        Menu controls = new Menu(toggler, still, 2);
        render(controls, 585, 270, 5000);
        save(render(controls, 585, 270, 5000), "out/585-still");
        tap(controls, 300, 47 + 20 + 45 + 20 + 16);     // Toggle Sprint
        check(toggler.values.get("toggle_sprint") == 1 && toggler.sounds.contains("on"), "switch turns on");
        render(controls, 585, 270, 5001);
        tap(controls, 300, 47 + 20 + 45 + 20 + 16);
        check(toggler.values.get("toggle_sprint") == 0 && toggler.sounds.contains("off"), "switch turns off");
        controls.requestClose();
        check(controls.closeDue(5001), "without animations it closes at once");

        if (args.length > 0 && args[0].equals("film")) {
            film();
        }

        hudTests();
        shortcutTests();
        editorTests();

        // colours: pick black, then drag on the wheel
        Host painter = new Host();
        Menu colours = new Menu(painter, new Memory(), 5);
        render(colours, 585, 270, 0);
        render(colours, 585, 270, 1000);
        tap(colours, 184 + 19 + 8, 67 + 28 + 8);
        check(painter.colors[0] == 0, "black preset sets the primary colour");
        render(colours, 585, 270, 1000);
        save(render(colours, 585, 270, 1100), "out/585-dark");
        int wheelX = 184 + 310 - 72 - 14 + 36;
        int wheelY = 67 + 27 + 36;
        colours.down(wheelX, wheelY);
        colours.move(wheelX + 30, wheelY);
        colours.up(wheelX + 30, wheelY);
        check(painter.colors[0] == 0xFF1717 || ((painter.colors[0] >> 16) > 200), "wheel picks a colour: " + Integer.toHexString(painter.colors[0]));
        painter.color(0, 0xFFFFFF);
        painter.color(1, 0xFFFFFF);
        save(render(colours, 585, 270, 1200), "out/585-white");
        painter.color(0, Theme.DEFAULT_PRIMARY);
        painter.color(1, Theme.DEFAULT_SECONDARY);

        Hold hold = new Hold();
        hold.start(1000);
        check(!hold.due(1900, 1000) && hold.due(2000, 1000) && !hold.due(3000, 1000), "a hold fires once, on time");
        hold.start(1000);
        hold.moved();
        check(!hold.due(5000, 1000), "a dragged ball never fires");
        BallMenu left = BallMenu.beside(0, 100, 30, 585, 270);
        BallMenu right = BallMenu.beside(555, 240, 30, 585, 270);
        check(left.x() == 38 && right.x() + BallMenu.W <= 555 && right.y() + BallMenu.H <= 268, "pop-up opens where there is room");
        check(left.hit(45, left.y() + 10) == 0 && left.hit(45, left.y() + 42) == 1 && left.hit(5, 5) == -1, "pop-up buttons");
        Menu behind = new Menu(new Host(), new Memory(), 1);
        render(behind, 585, 270, 0);
        Screen pop = render(behind, 585, 270, 1000);
        left.draw(pop, "Jump", -1, 1, 400);
        BallMenu.notice(pop, "Screenshot saved", 585, 1000, 1000);
        save(pop, "out/585-popup");
        Screen half = new Screen(585, 270, 2);
        right.draw(half, "Jump", 0, 0.45, -1);
        save(half, "out/585-popup-opening");

        // the pop-up stays open when the opening hold ends; ball at (0,100), size 30
        int onBall = PopupTaps.target(left, 0, 100, 30, 15, 115);
        int away = PopupTaps.target(left, 0, 100, 30, 292, 135);
        int shot = PopupTaps.target(left, 0, 100, 30, 45, left.y() + 10);
        check(onBall == PopupTaps.IGNORE && away == PopupTaps.CLOSE && shot == 0, "pop-up knows what is tapped");
        PopupTaps taps = new PopupTaps(true);
        taps.down(away, 1000);
        check(taps.up(away) == PopupTaps.IGNORE, "a click while the opening finger is down is ignored");
        taps.finger(false, 2000);
        taps.down(away, 2050);
        check(taps.up(away) == PopupTaps.IGNORE, "the click from lifting that finger is ignored");
        taps.down(onBall, 3000);
        check(taps.up(onBall) == PopupTaps.IGNORE, "tapping the ball keeps it open");
        check(taps.up(away) == PopupTaps.IGNORE, "a release without a press is ignored");
        taps.down(shot, 3100);
        check(taps.pressed() == 0 && taps.up(shot) == 0, "a button works");
        taps.down(away, 3200);
        check(taps.up(away) == PopupTaps.CLOSE, "a tap away closes it");

        Host odd = new Host();
        odd.values.put("fov", 108);
        Menu fov = new Menu(odd, new Memory(), 1);
        render(fov, 585, 270, 0);
        render(fov, 585, 270, 1000);
        int fovY = 238;
        fov.down(420, fovY);
        fov.move(520, fovY);
        fov.up(520, fovY);
        check(odd.values.get("fov") == 110, "a value between stops still drags to the end: " + odd.values.get("fov"));

        // locked sliders, arrows and menu size. Render distance is the second row of Video.
        Host drag = new Host();
        Memory size = new Memory();
        Menu video = new Menu(drag, size, 1);
        render(video, 585, 270, 0);
        render(video, 585, 270, 1000);
        int rowY = 148;
        // the row starts at x=184 and is 310 wide; its track starts at 203, is 272 wide and has 30 stops
        double stop = (272 - 11) / 30.0;
        double at12 = 203 + 5 + 10 * stop;
        video.down(at12, rowY);
        video.move(at12 + 0.6 * stop + 3, rowY);        // 3 units of drag start, then past the lock
        render(video, 585, 270, 1100);
        video.move(at12 + 1 * stop, rowY);
        render(video, 585, 270, 1500);                  // rest on 13
        video.move(at12 + 1.6 * stop, rowY);            // a little wobble stays on 13
        video.up(at12 + 1.6 * stop, rowY);
        check(drag.values.get("render") == 13, "locked slider ignores a small wobble: " + drag.values.get("render"));
        render(video, 585, 270, 1600);
        video.down(at12, rowY);
        video.move(at12 + 3 * stop, rowY);              // to 15
        render(video, 585, 270, 2000);
        video.move(at12 + 4 * stop, rowY);              // rolls to 16 as the finger lifts
        render(video, 585, 270, 2030);
        video.up(at12 + 4 * stop, rowY);
        check(drag.values.get("render") == 15, "lift-off slip is undone: " + drag.values.get("render"));
        render(video, 585, 270, 2100);
        tap(video, 191, rowY);
        check(drag.values.get("render") == 14, "left arrow steps down");
        render(video, 585, 270, 2200);
        tap(video, 487, rowY);
        check(drag.values.get("render") == 15, "right arrow steps up");
        render(video, 585, 270, 2300);
        tap(video, 487, rowY + 90);
        check(drag.values.get("fov") == 71, "FOV arrow steps by one: " + drag.values.get("fov"));
        save(render(video, 585, 270, 2400), "out/585-video");
        save(render(new Menu(new Host(), size, 2), 585, 270, 0), "out/585-controls0");

        size.set("menu.scale", 50);
        Host small = new Host();
        Menu shrunk = new Menu(small, size, 1);
        render(shrunk, 585, 270, 0);
        save(render(shrunk, 585, 270, 1000), "out/585-half");
        tap(shrunk, 292.5 + (487 - 292.5) * 0.5, 135 + (rowY - 135) * 0.5);
        check(small.values.get("render") == 13, "taps land right on a smaller menu: " + small.values.get("render"));
        tap(shrunk, 292, 18);
        check(small.values.get("menu.scale") == 100, "Full Size button restores a tiny menu");
        size.set("menu.scale", 25);
        Menu tiny = new Menu(new Host(), size, 5);
        render(tiny, 585, 270, 0);
        save(render(tiny, 585, 270, 1000), "out/585-smallest");
        size.set("menu.scale", 100);
        Menu settings = new Menu(new Host(), size, 5);
        render(settings, 585, 270, 0);
        settings.wheel(-20);
        save(render(settings, 585, 270, 1000), "out/585-menusize");
    }
}
