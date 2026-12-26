package dev.staticmod;

import dev.staticmod.ui.Hud;
import java.time.LocalTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Gathers the text for the HUD items that are switched on. */
final class GameHud {
    private static final EquipmentSlot[] ARMOR =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private GameHud() {
    }

    static void draw(Minecraft client, GuiGraphicsExtractor graphics) {
        LocalPlayer player = client.player;
        if (player == null) {
            return;
        }
        String[] texts = new String[Hud.KEYS.length];
        boolean any = false;
        for (int i = 0; i < Hud.KEYS.length; i++) {
            if (Settings.INSTANCE.get("hud." + Hud.KEYS[i] + ".on", 0) > 0) {
                texts[i] = text(client, player, Hud.KEYS[i]);
                any |= texts[i] != null;
            }
        }
        if (any) {
            Hud.draw(new McCanvas(graphics), Settings.INSTANCE, texts, graphics.guiWidth(), graphics.guiHeight());
        }
    }

    private static String text(Minecraft client, LocalPlayer player, String key) {
        switch (key) {
            case "fps":
                return client.getFps() + " FPS";
            case "coords":
                return "X " + (int) Math.floor(player.getX()) + "  Y " + (int) Math.floor(player.getY())
                        + "  Z " + (int) Math.floor(player.getZ());
            case "direction":
                String name = player.getDirection().getName();
                return Character.toUpperCase(name.charAt(0)) + name.substring(1);
            case "clock":
                LocalTime now = LocalTime.now();
                return String.format("%02d:%02d", now.getHour(), now.getMinute());
            case "ping":
                PlayerInfo info = client.getConnection() == null ? null
                        : client.getConnection().getPlayerInfo(player.getUUID());
                return info == null ? null : info.getLatency() + " ms";
            case "armor":
                int left = 0;
                int most = 0;
                for (EquipmentSlot slot : ARMOR) {
                    ItemStack piece = player.getItemBySlot(slot);
                    if (piece.isDamageableItem()) {
                        most += piece.getMaxDamage();
                        left += piece.getMaxDamage() - piece.getDamageValue();
                    }
                }
                return most == 0 ? null : "Armor " + Math.round(100f * left / most) + "%";
            default:
                ItemStack held = player.getMainHandItem();
                return held.isDamageableItem() ? "Tool " + (held.getMaxDamage() - held.getDamageValue()) : null;
        }
    }
}
