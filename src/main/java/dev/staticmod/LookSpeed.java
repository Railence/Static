package dev.staticmod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Copies DroidBridge's own touch camera math: finger movement in real screen pixels, times
 * the launcher's camera sensitivity. Minecraft's sensitivity is then applied by the game.
 */
final class LookSpeed {
    private static final String PREFS = "/data/data/ca.dnamobile.droidbridgelauncher/shared_prefs/";

    /** -1 means the setting could not be read. */
    static final int CAMERA_PERCENT = read("game_camera_sensitivity", "gamepad_mapping");
    static final int RESOLUTION_PERCENT = read("game_resolution_scale_percent",
            "launcher_resolution_preferences", "launcher_preferences");

    private LookSpeed() {
    }

    /** Turns game window pixels into the pixels DroidBridge would have sent. */
    static double factor() {
        double camera = CAMERA_PERCENT > 0 ? Math.pow(CAMERA_PERCENT / 100.0, 1.5) : 1;
        double scale = RESOLUTION_PERCENT > 0 ? RESOLUTION_PERCENT / 100.0 : 1;
        return camera / scale;
    }

    private static long checked;
    private static int now = -1;

    /** What the launcher's file says now, looked up at most once a second. */
    static int resolutionNow() {
        if (System.currentTimeMillis() - checked > 1000) {
            checked = System.currentTimeMillis();
            now = read("game_resolution_scale_percent",
                    "launcher_resolution_preferences", "launcher_preferences");
        }
        return now;
    }

    static String describe() {
        return "Camera " + show(CAMERA_PERCENT) + ", resolution " + show(RESOLUTION_PERCENT);
    }

    private static String show(int percent) {
        return percent > 0 ? percent + "%" : "unknown";
    }

    private static int read(String key, String... files) {
        for (String file : files) {
            try {
                Matcher match = Pattern.compile("name=\"" + key + "\" value=\"(\\d+)\"")
                        .matcher(Files.readString(Path.of(PREFS + file + ".xml")));
                if (match.find()) {
                    return Integer.parseInt(match.group(1));
                }
            } catch (IOException | RuntimeException e) {
                System.out.println("[Static] Could not read " + file + ": " + e);
            }
        }
        return -1;
    }
}
