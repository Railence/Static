package dev.staticmod;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The cursor picture, style and size set in DroidBridge. The picture is read from the installed
 * launcher itself (or the player's own custom file); Static does not carry a copy of it. If it
 * cannot be read, a plain look-alike crosshair is drawn.
 */
final class CursorLook {
    private static final String APP = "ca.dnamobile.droidbridgelauncher";
    /** Launcher pictures, known by their size and how many of their pixels can be seen. */
    private static final int CROSSHAIR_SIZE = 22;
    private static final int DOT_SIZE = 128;
    private static final int ARROW_SIZE = 64;

    private static String loadedStyle;
    private static int[] pixels;
    private static int width;
    private static int height;
    private static boolean centred = true;
    private static int sizePercent = 100;
    private static double density;

    private CursorLook() {
    }

    /** Reads the launcher's settings; prefs is the text of its touch control settings. */
    static void read(String prefs) {
        Matcher size = Pattern.compile("name=\"mouse_cursor_size_percent\" value=\"(\\d+)\"").matcher(prefs);
        sizePercent = size.find() ? Math.max(50, Math.min(200, Integer.parseInt(size.group(1)))) : 100;
        Matcher found = Pattern.compile("name=\"mouse_cursor_style\">([^<]*)<").matcher(prefs);
        String style = found.find() ? found.group(1) : "crosshair";
        Matcher custom = Pattern.compile("name=\"custom_mouse_cursor_path\">([^<]*)<").matcher(prefs);
        String key = style + (style.equals("custom") && custom.find() ? "|" + custom.group(1) : "");
        if (!key.equals(loadedStyle)) {
            loadedStyle = key;
            load(key);
        }
    }

    private static void load(String key) {
        pixels = null;
        centred = !key.startsWith("arrow") && !key.startsWith("custom") && !key.startsWith("hand");
        try {
            if (key.startsWith("custom|")) {
                try (InputStream in = Files.newInputStream(Path.of(key.substring(7)))) {
                    take(NativeImage.read(in));
                }
            } else if (key.equals("arrow")) {
                fromLauncher(ARROW_SIZE);
            } else if (key.equals("dot")) {
                fromLauncher(DOT_SIZE);
            } else {
                centred = true;
                fromLauncher(CROSSHAIR_SIZE);
            }
        } catch (Throwable e) {
            System.out.println("[Static] Could not read the cursor picture: " + e);
        }
        if (pixels == null) {
            centred = true;
        }
    }

    /** Finds the picture inside the installed launcher. */
    private static void fromLauncher(int size) throws IOException {
        for (Path apk : apks()) {
            try (ZipFile zip = new ZipFile(apk.toFile())) {
                for (ZipEntry entry : Collections.list(zip.entries())) {
                    if (entry.getName().startsWith("res/") && entry.getName().endsWith(".png")
                            && sizeOf(zip, entry) == size) {
                        try (InputStream in = zip.getInputStream(entry)) {
                            NativeImage image = NativeImage.read(in);
                            if (matches(image, size)) {
                                take(image);
                                return;
                            }
                            image.close();
                        }
                    }
                }
            }
        }
    }

    /** The width of a square PNG, from its header, or -1. */
    private static int sizeOf(ZipFile zip, ZipEntry entry) throws IOException {
        try (InputStream in = zip.getInputStream(entry)) {
            byte[] head = in.readNBytes(24);
            if (head.length < 24) {
                return -1;
            }
            int w = ((head[18] & 255) << 8) | (head[19] & 255);
            int h = ((head[22] & 255) << 8) | (head[23] & 255);
            return w == h ? w : -1;
        }
    }

    /** Other pictures can have the same size, so the shape is checked too. */
    private static boolean matches(NativeImage image, int size) {
        int seen = 0;
        int left = size;
        int top = size;
        int right = 0;
        int bottom = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if ((image.getPixel(x, y) >>> 24) > 16) {
                    seen++;
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (seen == 0) {
            return false;
        }
        return switch (size) {
            // measured on the launcher's pictures
            case CROSSHAIR_SIZE -> left == 2 && top == 2 && right == 21 && bottom == 21 && seen == 216;
            case DOT_SIZE -> left == 10 && top == 10 && right == 118 && bottom == 118;
            default -> left == 3 && top == 2 && right == 45 && bottom == 60;
        };
    }

    /** Keeps the seen part of the picture, small enough to draw as squares. */
    private static void take(NativeImage image) {
        try (image) {
            int left = image.getWidth();
            int top = image.getHeight();
            int right = -1;
            int bottom = -1;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    if ((image.getPixel(x, y) >>> 24) > 0) {
                        left = Math.min(left, x);
                        top = Math.min(top, y);
                        right = Math.max(right, x);
                        bottom = Math.max(bottom, y);
                    }
                }
            }
            if (right < 0) {
                return;
            }
            int w = right - left + 1;
            int h = bottom - top + 1;
            double shrink = Math.max(1, Math.max(w, h) / 64.0);
            width = Math.max(1, (int) (w / shrink));
            height = Math.max(1, (int) (h / shrink));
            int[] out = new int[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    out[y * width + x] = image.getPixel(left + (int) (x * shrink), top + (int) (y * shrink));
                }
            }
            pixels = out;
        }
    }

    /** Where the launcher is installed, seen from the paths the game was started with. */
    private static List<Path> apks() {
        StringBuilder text = new StringBuilder(System.getProperty("java.library.path", ""));
        for (String value : System.getenv().values()) {
            text.append(':').append(value);
        }
        try {
            for (String line : Files.readAllLines(Path.of("/proc/self/maps"))) {
                if (line.contains(APP)) {
                    text.append(':').append(line.substring(line.indexOf('/')));
                }
            }
        } catch (IOException | RuntimeException e) {
            // the other places are enough
        }
        List<Path> found = new ArrayList<>();
        Matcher match = Pattern.compile("/data/app/[^:!]*?" + Pattern.quote(APP) + "[^/:!]*").matcher(text);
        while (match.find()) {
            Path apk = Path.of(match.group(), "base.apk");
            if (!found.contains(apk) && Files.isReadable(apk)) {
                found.add(apk);
            }
        }
        return found;
    }

    /** Android's screen density: how many screen pixels one "dp" is. */
    private static double density() {
        if (density == 0) {
            density = 2.75;
            try {
                Process process = new ProcessBuilder("/system/bin/getprop", "ro.sf.lcd_density").start();
                try (InputStream in = process.getInputStream()) {
                    density = Integer.parseInt(new String(in.readAllBytes()).trim()) / 160.0;
                }
            } catch (IOException | RuntimeException e) {
                System.out.println("[Static] Could not read the screen density: " + e);
            }
        }
        return density;
    }

    /**
     * Draws at (x, y) in window pixels. pixelsPerScreenPixel is below 1 when the game runs at a
     * lower resolution than the screen.
     */
    static void draw(GuiGraphicsExtractor g, int x, int y, double pixelsPerScreenPixel) {
        double dp = density() * pixelsPerScreenPixel;
        if (pixels == null) {
            crosshair(g, x, y, dp * sizePercent / 100.0);
            return;
        }
        // the launcher draws it 28dp big, along its longer side
        double extent = Math.max(1, 28 * dp * sizePercent / 100.0);
        double unit = extent / Math.max(width, height);
        double left = centred ? x - width * unit / 2 : x;
        double top = centred ? y - height * unit / 2 : y;
        for (int row = 0; row < height; row++) {
            int y1 = (int) Math.round(top + row * unit);
            int y2 = (int) Math.round(top + (row + 1) * unit);
            for (int column = 0; column < width; ) {
                int color = pixels[row * width + column];
                int end = column + 1;
                while (end < width && pixels[row * width + end] == color) {
                    end++;
                }
                if ((color >>> 24) > 8) {
                    g.fill((int) Math.round(left + column * unit), y1, (int) Math.round(left + end * unit), y2, color);
                }
                column = end;
            }
        }
    }

    private static void crosshair(GuiGraphicsExtractor g, int x, int y, double dp) {
        int arm = (int) Math.round(11 * dp);
        int gap = (int) Math.round(4 * dp);
        int thin = Math.max(1, (int) Math.round(dp));
        int edge = Math.max(1, (int) Math.round(dp));
        for (int pass = 0; pass < 2; pass++) {
            int more = pass == 0 ? edge : 0;
            int color = pass == 0 ? 0xFF111111 : 0xFFFFFFFF;
            g.fill(x - arm - more, y - thin - more, x - gap + more, y + thin + more, color);
            g.fill(x + gap - more, y - thin - more, x + arm + more, y + thin + more, color);
            g.fill(x - thin - more, y - arm - more, x + thin + more, y - gap + more, color);
            g.fill(x - thin - more, y + gap - more, x + thin + more, y + arm + more, color);
        }
    }
}
