package dev.staticmod;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** What the ball's Keybind action can press: Esc, or one of the game's controls. */
final class KeyActions {
    private static KeyMapping down;
    private static int ticksLeft;

    private KeyActions() {
    }

    private static List<String> ids(Minecraft client) {
        Options o = client.options;
        List<String> ids = new ArrayList<>();
        // the ones people reach for first
        ids.add("esc");
        ids.add(o.keyToggleGui.getName());
        ids.add(o.keyTogglePerspective.getName());
        ids.add(o.keyChat.getName());
        for (KeyMapping mapping : o.keyMappings) {
            String id = mapping.getName();
            // debug keys and fullscreen need a real keyboard; screenshot has its own action
            if (!ids.contains(id) && !id.startsWith("key.debug") && mapping != o.keyFullscreen
                    && mapping != o.keyScreenshot && mapping != o.keyToggleSpectatorShaderEffects
                    && mapping != StaticClient.openKey) {
                ids.add(id);
            }
        }
        return ids;
    }

    private static String name(String id) {
        return id.equals("esc") ? "Esc" : Component.translatable(id).getString();
    }

    static List<String> labels(Minecraft client) {
        return ids(client).stream().map(KeyActions::name).toList();
    }

    /** The saved choice; Esc if it was from a mod that is gone. */
    static int chosen(Minecraft client) {
        return Math.max(0, ids(client).indexOf(Settings.INSTANCE.text("ball.key", "esc")));
    }

    static void choose(Minecraft client, int index) {
        Settings.INSTANCE.setText("ball.key", ids(client).get(index));
        Settings.INSTANCE.save();
    }

    static String label(Minecraft client) {
        return name(ids(client).get(chosen(client)));
    }

    /** The ids behind labels(), in the same order. */
    static List<String> allIds(Minecraft client) {
        return ids(client);
    }

    /** Presses the ball's chosen key once. Returns a message if it could not, otherwise null. */
    static String press(Minecraft client) {
        return press(client, ids(client).get(chosen(client)));
    }

    static String press(Minecraft client, String id) {
        Options o = client.options;
        Screen screen = client.gui.screen();
        if (id.equals("esc")) {
            if (screen == null) {
                client.pauseGame(false);
            } else if (screen.shouldCloseOnEsc()) {
                screen.onClose();
            }
            return null;
        }
        if (id.equals(o.keyToggleGui.getName())) {
            client.gui.hud.toggle();
            return null;
        }
        if (id.equals(o.keyTogglePerspective.getName())) {
            o.setCameraType(o.getCameraType().cycle());
            return null;
        }
        for (KeyMapping mapping : o.keyMappings) {
            if (mapping.getName().equals(id)) {
                if (screen != null || client.player == null) {
                    return name(id) + ": only works while playing";
                }
                InputConstants.Key key = KeyMappingHelper.getBoundKeyOf(mapping);
                if (key == InputConstants.UNKNOWN) {
                    return name(id) + " has no key set in Controls";
                }
                release();
                KeyMapping.set(key, true);
                KeyMapping.click(key);
                down = mapping;
                ticksLeft = 2;
            }
        }
        return null;
    }

    /** Called every game tick: lets go of the pressed key a moment later. */
    static void tick() {
        if (down != null && --ticksLeft <= 0) {
            release();
        }
    }

    private static void release() {
        if (down != null) {
            KeyMapping.set(KeyMappingHelper.getBoundKeyOf(down), false);
            down = null;
        }
    }
}
