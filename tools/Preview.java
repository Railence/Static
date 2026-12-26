import dev.staticmod.ui.*;
import dev.staticmod.ui.Canvas;
import dev.staticmod.ui.Menu;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.imageio.ImageIO;

/** Draws the menu outside the game and checks the finger handling. Font is only similar to Minecraft's. */
public class Preview {
    static final class Memory implements HudEditor.Store {
        final Map<String, Double> map = new HashMap<>();
        public double get(String k, double f) { return map.getOrDefault(k, f); }
        public void set(String k, double v) { map.put(k, v); }
        public void save() {}
    }

    static BufferedImage atlas;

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

        public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
            calls++;
            g.setPaint(new GradientPaint(0, y1, new Color(top, true), 0, y2, new Color(bottom, true)));
            g.fillRect(x1, y1, x2 - x1, y2 - y1);
        }

        public void image(String name, int x, int y, int size, int alpha) {
            try {
                BufferedImage picture = ImageIO.read(new File(
                        "../src/main/resources/assets/static/textures/gui/" + name + "_" + size * s + ".png"));
                g.drawImage(picture, x * s, y * s, null);
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }

        /** Reads the same picture the game uses. */
        public void corner(int x, int y, int radius, int thickness, int which, int argb) {
            calls++;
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
            g.setColor(new Color(argb, true));
            g.fillRect(x1, y1, x2 - x1, y2 - y1);
        }

        static int advance(char c) {
            return "i!.,:;|".indexOf(c) >= 0 ? 2 : "l'".indexOf(c) >= 0 ? 3 : "It []".indexOf(c) >= 0 ? 4
                    : "fk<>".indexOf(c) >= 0 ? 5 : 6;
        }

        public void item(Object stack, int x, int y) {
        }

        public int textWidth(String text) {
            return text.chars().map(c -> advance((char) c)).sum();
        }

        public void text(String text, int x, int y, int argb) {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(argb, true));
            for (char c : text.toCharArray()) {
                Font font = new Font("DejaVu Sans", Font.PLAIN, 1).deriveFont(8.4f * s);
                int natural = g.getFontMetrics(font).charWidth(c);
                int room = (advance(c) - 1) * s;
                if (natural > room && c != ' ') {
                    font = font.deriveFont(java.awt.geom.AffineTransform.getScaleInstance((double) room / natural, 1));
                }
                g.setFont(font);
                g.drawString(String.valueOf(c), x * s, (y + 7) * s);
                x += advance(c);
            }
        }

        public void clip(int x1, int y1, int x2, int y2) { g.setClip(x1 * s, y1 * s, (x2 - x1) * s, (y2 - y1) * s); }

        public void unclip() { g.setClip(null); }
    }

    static final class Host implements Menu.Host {
        final Map<String, Integer> values = new HashMap<>(Map.of("render", 12, "sim", 8, "bright", 50,
                "fov", 70, "bob", 1, "clouds", 2, "ball.size", 1, "ball.opacity", 65, "preset", -1));
        final java.util.List<String> log = new ArrayList<>();

        public int value(String id) { return values.getOrDefault(id, 0); }
        public void change(String id, int v) { values.put(id, v); log.add(id + "=" + v); }
        public String info(String id) {
            return switch (id) {
                case "status" -> "Touch on";
                case "launcher" -> "DroidBridge";
                case "finger" -> "On";
                case "tap" -> "On";
                case "camera" -> "100%";
                case "resolution" -> "50%";
                case "version" -> "0.7.0";
                case "key" -> "Right Shift";
                case "fps" -> "60";
                case "ping" -> "42 ms";
                case "time" -> "20:15";
                default -> "";
            };
        }
        public void press(String id) { log.add("press " + id); }
        public void tabChanged(int tab) { log.add("tab " + tab); }
        public void close() { log.add("close"); }
        final int[] colors = {Theme.DEFAULT_PRIMARY, Theme.DEFAULT_SECONDARY};
        public int color(int slot) { return colors[slot]; }
        public void color(int slot, int rgb) { colors[slot] = rgb; Theme.apply(colors[0], colors[1]); }
        public void saveColors() { log.add("saved colours"); }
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

    public static void main(String[] args) throws Exception {
        new File("out").mkdirs();
        atlas = ImageIO.read(new File("../src/main/resources/assets/static/textures/gui/shapes.png"));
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

        // finger checks on the phone size: panel x=77 y=7 w=430 h=256, page starts at x=183 y=39
        Host host = new Host();
        Memory pins = new Memory();
        Menu menu = new Menu(host, pins, 1);
        render(menu, 585, 270, 0);
        render(menu, 585, 270, 1000);
        int top = 7 + 32 + 26 + 16;
        // rows: preset choice (43 high), then render distance, brightness, field of view (40 each)
        tap(menu, 183 + 8 + 20, top + 32);
        check(host.values.get("preset") == 0, "preset can be tapped");
        tap(menu, 400, top + 43 + 33);
        check(host.values.get("render") > 12, "tapping a slider sets it: " + host.values.get("render"));
        tap(menu, 183 + 8 + 3, top + 43 + 6);
        check(pins.map.get("fav.render") == 1, "star pins a setting");
        int render = host.values.get("render");
        menu.down(300, top + 43 + 33);
        menu.move(302, top - 20);
        menu.up(302, top - 20);
        check(host.values.get("render") == render, "scrolling over a slider does not change it");
        tap(menu, 100, 39 + 2 + 10);                    // Home tab
        check(menu.tab() == 0, "Home tab opens");
        render(menu, 585, 270, 2000);
        save(render(menu, 585, 270, 2100), "out/585-pinned");
        // Home: banner 72, section 16, preset 43, layout button 27, section 16, then pins
        int content = 7 + 32 + 26;
        menu.wheel(-20);
        render(menu, 585, 270, 2150);
        int bottom = 7 + 32 + 256 - 38;
        int pinnedTop = bottom - 4 - 40;
        tap(menu, 300, pinnedTop + 33);
        check(host.values.get("render") != render, "a pinned slider works on Home");
        render(menu, 585, 270, 2200);
        tap(menu, 183 + 8 + 3, pinnedTop + 6);
        check(pins.map.get("fav.render") == 0, "star unpins");
        render(menu, 585, 270, 2300);
        int step = Math.max(21, (256 - 38 - 4) / 7);
        tap(menu, 100, 39 + 2 + 6 * step + 10);
        check(menu.tab() == 6, "all tabs fit without scrolling: " + menu.tab());
        render(menu, 585, 270, 2400);
        render(menu, 585, 270, 2500);
        tap(menu, 183 + 8 + 3 * 74 + 20, top + 32);     // Size: Huge
        check(host.values.get("ball.size") == 3, "choice can be tapped");
        tap(menu, 77 + 430 - 18, 7 + 16);
        check(host.log.contains("close"), "close button works");

        Map<String, Double> saved = new HashMap<>();
        boolean[] done = {false};
        HudEditor editor = new HudEditor(new HudEditor.Store() {
            public double get(String k, double f) { return saved.getOrDefault(k, f); }
            public void set(String k, double v) { saved.put(k, v); }
            public void save() {}
        }, () -> done[0] = true);
        Screen screen = new Screen(585, 270, 2);
        editor.draw(screen, 585, 270);
        save(screen, "out/585-hud-editor");
        editor.down(12, 12);
        editor.move(200, 200);
        editor.up(200, 200);
        check(saved.get("hud.fps.x") > 0.2 && saved.get("hud.fps.y") > 0.5, "HUD box can be dragged");
        editor.down(253, 135 + 14);
        editor.up(253, 135 + 14);
        check(saved.get("hud.fps.x") == 0, "Reset puts boxes back");
        editor.down(331, 135 + 14);
        editor.up(331, 135 + 14);
        check(done[0], "Done leaves the editor");
        for (int style = 0; style < 3; style++) {
            Memory look = new Memory();
            look.set("hud.style", style);
            Screen hud = new Screen(585, 270, 2);
            Hud.draw(hud, look, new Hud.Info[] {Hud.Info.text("60 FPS"), Hud.Info.text("120  64  -30"),
                    Hud.Info.text("North"), Hud.Info.text("20:15"), Hud.Info.text("42 ms"),
                    Hud.Info.gear(new Hud.Gear(null, 1, ""), new Hud.Gear(null, 0.4, ""), new Hud.Gear(null, 0.1, "")),
                    Hud.Info.gear(new Hud.Gear(null, 0.6, "120"))}, 585, 270);
            save(hud, "out/585-hud" + style);
        }

        // colours: pick black, then drag on the wheel
        Host painter = new Host();
        Menu colours = new Menu(painter, new Memory(), 5);
        render(colours, 585, 270, 0);
        render(colours, 585, 270, 1000);
        tap(colours, 191 + 19 + 8, 65 + 16 + 36);
        check(painter.colors[0] == 0, "black preset sets the primary colour");
        render(colours, 585, 270, 1000);
        save(render(colours, 585, 270, 1100), "out/585-dark");
        int wheelX = 183 + 8 + 296 - 72 - 14 + 36;
        int wheelY = 65 + 16 + 27 + 36;
        colours.down(wheelX, wheelY);
        colours.move(wheelX + 30, wheelY);
        colours.up(wheelX + 30, wheelY);
        check(painter.colors[0] == 0xFF1717 || ((painter.colors[0] >> 16) > 200), "wheel picks a colour: " + Integer.toHexString(painter.colors[0]));
        painter.color(0, 0xFFFFFF);
        painter.color(1, 0xFFFFFF);
        save(render(colours, 585, 270, 1200), "out/585-white");
        painter.color(0, Theme.DEFAULT_PRIMARY);
        painter.color(1, Theme.DEFAULT_SECONDARY);

        Memory memory = new Memory();
        boolean[] finished = {false};
        MenuResizer resizer = new MenuResizer(memory, () -> finished[0] = true);
        Screen resize = new Screen(585, 270, 2);
        resizer.draw(resize, 585, 270);
        save(resize, "out/585-resize");
        resizer.down(500, 256);
        resizer.move(440, 216);
        resizer.up(440, 216);
        check(memory.map.get("menu.w") == 370 && memory.map.get("menu.h") == 216, "corner resizes the menu");
        resizer.draw(resize, 585, 270);
        resizer.down(120, 60);
        resizer.move(20, 20);
        resizer.up(20, 20);
        check(memory.map.get("menu.x") == 0 && memory.map.get("menu.y") == 0, "menu can be moved, and stops at the edge");
        memory.set("menu.w", 10);
        memory.set("menu.h", 10);
        save(render(new Menu(new Host(), memory, 5), 585, 270, 0), "out/585-smallest");
        resizer.draw(resize, 585, 270);
        resizer.down(140 + 39, 95 + 8);
        resizer.up(140 + 39, 95 + 8);
        check(finished[0], "Done leaves the resize screen");

        Screen ball = new Screen(120, 60, 2);
        BallArt.draw(ball, 15, 15, 30, false, 65);
        BallArt.draw(ball, 70, 15, 30, true, 100);
        save(ball, "out/ball");
    }
}
