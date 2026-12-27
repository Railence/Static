package dev.staticmod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Camera speed: finger movement in real screen pixels, times DroidBridge's camera
 * sensitivity, so it is the same at every resolution. Minecraft's sensitivity is then
 * applied by the game.
 */
final class LookSpeed {
    private static final String PREFS = "/data/data/ca.dnamobile.droidbridgelauncher/shared_prefs/";

    /** -1 means the setting could not be read. */
    static final int CAMERA_PERCENT = read("game_camera_sensitivity", "gamepad_mapping");
    static final int RESOLUTION_PERCENT = read("game_resolution_scale_percent",
            "launcher_resolution_preferences", "launcher_preferences");

    private LookSpeed() {
    }

    private static double screenWidth;
    private static double screenHeight;

    /**
     * Works out the phone's real screen size from the first window size seen. The launcher can
     * change the resolution while playing, which resizes the window, but the screen under the
     * finger stays the same, so it is measured only once.
     */
    static void measure(int windowWidth, int windowHeight) {
        if (screenWidth > 0 || windowWidth <= 0 || windowHeight <= 0) {
            return;
        }
        double scale = RESOLUTION_PERCENT > 0 ? RESOLUTION_PERCENT / 100.0 : 1;
        screenWidth = windowWidth / scale;
        screenHeight = windowHeight / scale;
        System.out.println("[Static] Screen " + screenWidth + " x " + screenHeight);
    }

    /** A swipe across part of the screen, as the mouse movement DroidBridge would send at 100%. */
    static double moveX(double share) {
        return share * screenWidth * camera();
    }

    static double moveY(double share) {
        return share * screenHeight * camera();
    }

    private static double camera() {
        return CAMERA_PERCENT > 0 ? Math.pow(CAMERA_PERCENT / 100.0, 1.5) : 1;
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
