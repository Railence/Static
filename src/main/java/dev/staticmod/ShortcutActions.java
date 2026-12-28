package dev.staticmod;

import dev.staticmod.ui.Shortcuts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.LocalPlayer;

/** Does what a shortcut says, once. */
final class ShortcutActions {
    /** Servers kick players who send messages too fast. */
    private static final long WAIT_MS = 1000;
    private static long lastSent;

    private ShortcutActions() {
    }

    static void run(Minecraft client, int slot) {
        Settings settings = Settings.INSTANCE;
        LocalPlayer player = client.player;
        int type = Shortcuts.type(settings, slot);
        if (player == null) {
            fail(client, "Join a world first");
            return;
        }
        if (type == Shortcuts.KEY) {
            String problem = KeyActions.press(client, settings.text(Shortcuts.setting(slot, "key"), "esc"));
            if (problem != null) {
                fail(client, problem);
            }
            return;
        }
        String message = Shortcuts.expand(Shortcuts.message(settings, slot), (int) Math.floor(player.getX()),
                (int) Math.floor(player.getY()), (int) Math.floor(player.getZ()));
        if (type == Shortcuts.EMPTY || message.isEmpty()) {
            fail(client, "That shortcut has no message yet");
        } else if (type == Shortcuts.FILL) {
            client.gui.setScreen(new ChatScreen(message, false));
        } else if (System.currentTimeMillis() - lastSent < WAIT_MS) {
            fail(client, "Wait a second before sending again");
        } else {
            lastSent = System.currentTimeMillis();
            if (message.startsWith("/")) {
                player.connection.sendCommand(message.substring(1));
            } else {
                player.connection.sendChat(message);
            }
            Sounds.play(client, "tap");
        }
    }

    private static void fail(Minecraft client, String why) {
        StaticClient.say(why);
        Sounds.play(client, "error");
    }
}
