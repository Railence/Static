package dev.staticmod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * DroidBridge turns its own tap and hold gestures off while it sends finger positions, so
 * Static does the same thing here: quick tap = use/place, hold still = break/attack.
 * It only does this when the launcher's gesture setting is on.
 */
final class TapGestures {
    private static final Path PREFS = Path.of(
            "/data/data/ca.dnamobile.droidbridgelauncher/shared_prefs/java_launcher_touch_controls.xml");
    /** How far a finger may wobble, as a part of the screen height (about Android's 8dp). */
    private static final double SLOP = 0.022;

    private boolean active;
    private boolean moved;
    private InputConstants.Key held;
    private long downTime;
    private double downX;
    private double downY;

    /** Android's usual long press time is the default. */
    private static long holdMillis() {
        return (long) Settings.INSTANCE.get("hold", 400);
    }

    void down(double x, double y) {
        active = enabled();
        moved = false;
        downTime = System.currentTimeMillis();
        downX = x;
        downY = y;
    }

    /** x and y are shares of the screen; aspect is width divided by height. */
    void move(Minecraft client, double x, double y, double aspect) {
        if (!active) {
            return;
        }
        if (!moved && Math.hypot((x - downX) * aspect, y - downY) > SLOP) {
            moved = true;
            release(); // same as the launcher: sliding away stops breaking
        }
        if (!moved && held == null && System.currentTimeMillis() - downTime >= holdMillis()) {
            held = KeyMappingHelper.getBoundKeyOf(client.options.keyAttack);
            KeyMapping.set(held, true);
            KeyMapping.click(held);
        }
    }

    /** The finger was lifted. */
    void up(Minecraft client) {
        if (active && !moved && held == null && System.currentTimeMillis() - downTime < holdMillis()) {
            InputConstants.Key use = KeyMappingHelper.getBoundKeyOf(client.options.keyUse);
            KeyMapping.set(use, true);
            KeyMapping.click(use);
            KeyMapping.set(use, false);
        }
        cancel();
    }

    /** Stop without tapping, for example when a menu opens. */
    void cancel() {
        release();
        active = false;
    }

    private void release() {
        if (held != null) {
            KeyMapping.set(held, false);
            held = null;
        }
    }

    /** Read again for every new finger, so changing the launcher setting works right away. */
    static boolean enabled() {
        try {
            // the setting is on unless the file says it is off
            return !Files.readString(PREFS).contains("name=\"minecraft_touch_gestures\" value=\"false\"");
        } catch (IOException | RuntimeException e) {
            return true;
        }
    }
}
