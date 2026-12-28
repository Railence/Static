package dev.staticmod;

import dev.staticmod.ui.Hud;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Gathers what the switched-on HUD items show. */
final class GameHud {
    private static final EquipmentSlot[] ARMOR =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Reading the game five times a second is enough; doing it every frame only costs FPS. */
    private static final long REFRESH_MS = 200;

    private static final Hud.Info[] INFOS = new Hud.Info[Hud.KEYS.length];
    private static long next;
    private static boolean any;

    private GameHud() {
    }

    static void draw(Minecraft client, GuiGraphicsExtractor graphics) {
        LocalPlayer player = client.player;
        if (player == null) {
            next = 0;
            return;
        }
        long now = System.currentTimeMillis();
        if (now >= next || next - now > REFRESH_MS) {
            next = now + REFRESH_MS;
            any = false;
            for (int i = 0; i < Hud.KEYS.length; i++) {
                INFOS[i] = Settings.INSTANCE.get("hud." + Hud.KEYS[i] + ".on", 0) > 0
                        ? info(client, player, Hud.KEYS[i]) : null;
                any |= INFOS[i] != null;
            }
        }
        if (any) {
            Hud.draw(new McCanvas(graphics), Settings.INSTANCE, INFOS, graphics.guiWidth(), graphics.guiHeight());
        }
    }

    static String time() {
        LocalTime now = LocalTime.now();
        int hour = now.getHour();
        int minute = now.getMinute();
        return (hour < 10 ? "0" : "") + hour + (minute < 10 ? ":0" : ":") + minute;
    }

    /** "42 ms", or "-" when there is no server to ask. */
    static String ping(Minecraft client) {
        LocalPlayer player = client.player;
        PlayerInfo info = player == null || client.getConnection() == null ? null
                : client.getConnection().getPlayerInfo(player.getUUID());
        return info == null ? "-" : info.getLatency() + " ms";
    }

    private static Hud.Info info(Minecraft client, LocalPlayer player, String key) {
        switch (key) {
            case "fps":
                int fps = client.getFps();
                return new Hud.Info(fps + " FPS", null, fps < 25);
            case "coords":
                return Hud.Info.text((int) Math.floor(player.getX()) + "  " + (int) Math.floor(player.getY())
                        + "  " + (int) Math.floor(player.getZ()));
            case "direction":
                String name = player.getDirection().getName();
                return Hud.Info.text(Character.toUpperCase(name.charAt(0)) + name.substring(1));
            case "clock":
                return Hud.Info.text(time());
            case "ping":
                String ping = ping(client);
                return ping.equals("-") ? null : Hud.Info.text(ping);
            case "armor":
                List<Hud.Gear> worn = new ArrayList<>();
                for (EquipmentSlot slot : ARMOR) {
                    ItemStack piece = player.getItemBySlot(slot);
                    if (piece.isDamageableItem()) {
                        worn.add(new Hud.Gear(piece, left(piece), uses(piece)));
                    }
                }
                return worn.isEmpty() ? null : Hud.Info.gear(worn.toArray(Hud.Gear[]::new));
            default:
                ItemStack held = player.getMainHandItem();
                return held.isDamageableItem() ? Hud.Info.gear(new Hud.Gear(held, left(held),
                        uses(held))) : null;
        }
    }

    private static String uses(ItemStack stack) {
        return Integer.toString(stack.getMaxDamage() - stack.getDamageValue());
    }

    private static double left(ItemStack stack) {
        return 1 - stack.getDamageValue() / (double) stack.getMaxDamage();
    }
}
