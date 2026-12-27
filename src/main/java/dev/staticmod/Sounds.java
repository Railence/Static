package dev.staticmod;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Static's own short menu sounds (made by tools/make_sounds.py). */
final class Sounds {
    /** A slider dragged quickly must not machine-gun its tick. */
    private static final long STEP_GAP_MS = 45;
    private static final Map<String, SoundEvent> EVENTS = new HashMap<>();
    private static long lastStep;

    private Sounds() {
    }

    static void play(Minecraft client, String name) {
        float volume = (float) (Settings.INSTANCE.get("ui.volume", 60) / 100.0);
        if (Settings.INSTANCE.get("ui.sounds", 1) <= 0 || volume <= 0) {
            return;
        }
        if (name.equals("step")) {
            long now = System.currentTimeMillis();
            if (now - lastStep < STEP_GAP_MS) {
                return;
            }
            lastStep = now;
        }
        SoundEvent event = EVENTS.computeIfAbsent(name, key -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath("static", "ui." + key)));
        client.getSoundManager().play(SimpleSoundInstance.forUI(event, 1f, volume));
    }
}
