package dev.staticmod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** What the ball's Keybind action can press: Esc, or any of the game's controls. */
final class KeyActions {
    private KeyActions() {
    }

    private static List<String> ids(Minecraft client) {
        List<String> ids = new ArrayList<>();
        ids.add("esc");
        for (KeyMapping mapping : client.options.keyMappings) {
            ids.add(mapping.getName());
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
}
