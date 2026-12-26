package dev.staticmod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;

/** How fast a finger turns the camera: the launcher's setting times Static's own setting. */
final class LookSpeed {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("static-look.txt");
    /** DroidBridge's saved camera sensitivity, in percent. */
    private static final Path LAUNCHER = Path.of(
            "/data/data/ca.dnamobile.droidbridgelauncher/shared_prefs/gamepad_mapping.xml");

    static final double LAUNCHER_MULTIPLIER = readLauncher();
    private static int percent = readOwn();

    private LookSpeed() {
    }

    static int percent() {
        return percent;
    }

    static double factor() {
        return LAUNCHER_MULTIPLIER * percent / 100.0;
    }

    static void change(int step) {
        percent = Math.max(50, Math.min(400, percent + step));
        try {
            Files.writeString(FILE, Integer.toString(percent));
        } catch (IOException e) {
            System.err.println("[Static] Could not save look speed: " + e.getMessage());
        }
    }

    private static int readOwn() {
        try {
            if (Files.exists(FILE)) {
                return Math.max(50, Math.min(400, Integer.parseInt(Files.readString(FILE).trim())));
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("[Static] Could not read look speed: " + e.getMessage());
        }
        return 100;
    }

    /** Uses the same formula as DroidBridge. Returns 1 if the setting cannot be read. */
    private static double readLauncher() {
        try {
            Matcher match = Pattern.compile("name=\"game_camera_sensitivity\" value=\"(\\d+)\"")
                    .matcher(Files.readString(LAUNCHER));
            if (match.find()) {
                double value = Math.pow(Integer.parseInt(match.group(1)) / 100.0, 1.5);
                System.out.println("[Static] Launcher camera speed: " + value + "x");
                return value > 0 ? value : 1;
            }
        } catch (IOException | RuntimeException e) {
            System.out.println("[Static] Launcher camera speed not readable.");
        }
        return 1;
    }
}
