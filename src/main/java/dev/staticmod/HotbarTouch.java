package dev.staticmod;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Set;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * The hotbar under a finger, as DroidBridge does it: tap a slot, slide along to change slots,
 * and tap a slot twice to move its item to the other hand (if that launcher setting is on).
 */
final class HotbarTouch {
    /** Android's double tap time. */
    private static final long DOUBLE_MS = 300;

    private long finger = -1;
    private int slot;
    private boolean swapped;
    private int lastSlot = -1;
    private long lastTime;

    long finger() {
        return finger;
    }

    void down(Minecraft client, long id, int tapped) {
        finger = id;
        slot = tapped;
        client.player.getInventory().setSelectedSlot(tapped);
        swapped = tapped == lastSlot && System.currentTimeMillis() - lastTime <= DOUBLE_MS && swapOn();
        if (swapped) {
            lastSlot = -1;
            KeyMapping.click(KeyMappingHelper.getBoundKeyOf(client.options.keySwapOffhand));
        }
    }

    void slide(Minecraft client, int over) {
        if (over != slot) {
            slot = over;
            swapped = false;
            client.player.getInventory().setSelectedSlot(over);
        }
    }

    /** Notices the finger lifting. */
    void lift(Set<Long> present) {
        if (finger != -1 && !present.contains(finger)) {
            finger = -1;
            if (!swapped) {
                lastSlot = slot;
                lastTime = System.currentTimeMillis();
            }
        }
    }

    void cancel() {
        finger = -1;
    }

    private static boolean swapOn() {
        try {
            // on unless the file says it is off
            return !Files.readString(TapGestures.PREFS)
                    .contains("name=\"double_tap_hotbar_to_offhand\" value=\"false\"");
        } catch (IOException | RuntimeException e) {
            return true;
        }
    }
}
