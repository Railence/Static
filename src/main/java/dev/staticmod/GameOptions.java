package dev.staticmod;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundSource;

/** Connects menu ids to Minecraft's own settings, or to Static's settings file. */
final class GameOptions {
    private GameOptions() {
    }

    static int value(Minecraft client, String id) {
        Options o = client.options;
        if (id.startsWith("vol.")) {
            return percent(o.getSoundSourceOptionInstance(SoundSource.valueOf(id.substring(4))));
        }
        return switch (id) {
            case "fov" -> o.fov().get();
            case "bright" -> percent(o.gamma());
            case "render" -> o.renderDistance().get();
            case "clouds" -> o.cloudStatus().get().ordinal();
            case "shadows" -> on(o.entityShadows());
            case "sensitivity" -> (int) Math.round(o.sensitivity().get() * 200);
            case "autojump" -> on(o.autoJump());
            case "toggle_sprint" -> on(o.toggleSprint());
            case "toggle_sneak" -> on(o.toggleCrouch());
            case "maxfps" -> o.framerateLimit().get();
            case "sim" -> o.simulationDistance().get();
            case "entities" -> percent(o.entityDistanceScaling());
            case "particles" -> o.particles().get().ordinal();
            case "blend" -> o.biomeBlendRadius().get();
            case "lighting" -> on(o.ambientOcclusion());
            case "vsync" -> on(o.enableVsync());
            default -> (int) Settings.INSTANCE.get(id, fallback(id));
        };
    }

    static void change(Minecraft client, String id, int value) {
        if (id.equals("preset")) {
            preset(client, value);
            return;
        }
        Options o = client.options;
        if (id.startsWith("vol.")) {
            o.getSoundSourceOptionInstance(SoundSource.valueOf(id.substring(4))).set(value / 100.0);
        } else {
            switch (id) {
                case "fov" -> o.fov().set(value);
                case "bright" -> o.gamma().set(value / 100.0);
                case "render" -> o.renderDistance().set(value);
                case "clouds" -> o.cloudStatus().set(CloudStatus.values()[value]);
                case "shadows" -> o.entityShadows().set(value > 0);
                case "sensitivity" -> o.sensitivity().set(value / 200.0);
                case "autojump" -> o.autoJump().set(value > 0);
                case "toggle_sprint" -> o.toggleSprint().set(value > 0);
                case "toggle_sneak" -> o.toggleCrouch().set(value > 0);
                case "maxfps" -> o.framerateLimit().set(value);
                case "sim" -> o.simulationDistance().set(value);
                case "entities" -> o.entityDistanceScaling().set(value / 100.0);
                case "particles" -> o.particles().set(ParticleStatus.values()[value]);
                case "blend" -> o.biomeBlendRadius().set(value);
                case "lighting" -> o.ambientOcclusion().set(value > 0);
                case "vsync" -> o.enableVsync().set(value > 0);
                default -> {
                    Settings.INSTANCE.set(id, value);
                    Settings.INSTANCE.save();
                    return;
                }
            }
        }
        if (id.equals("render") || id.equals("sim") || id.equals("particles")) {
            // changed by hand, so no preset is highlighted any more
            Settings.INSTANCE.set("preset", -1);
            Settings.INSTANCE.save();
        }
        o.save();
    }

    /** Changes several settings at once. 0 most FPS, 1 balanced, 2 best looks. */
    private static void preset(Minecraft client, int preset) {
        String[] ids = {"render", "sim", "particles", "clouds", "shadows", "entities", "lighting", "blend", "vsync"};
        int[] values = switch (preset) {
            case 0 -> new int[] {6, 5, 2, 0, 0, 75, 0, 0, 0};
            case 2 -> new int[] {16, 12, 0, 2, 1, 125, 1, 5, 0};
            default -> new int[] {10, 8, 1, 1, 1, 100, 1, 2, 0};
        };
        for (int i = 0; i < ids.length; i++) {
            change(client, ids[i], values[i]);
        }
        Settings.INSTANCE.set("preset", preset);
        Settings.INSTANCE.save();
    }

    private static int fallback(String id) {
        return switch (id) {
            case "preset" -> -1;
            case "ball.size" -> 1;
            case "hud.look" -> dev.staticmod.ui.Hud.DEFAULT_STYLE;
            case "ball.opacity" -> 65;
            case "ball.holdTime" -> 10;
            case "ball.menuOpacity", "menu.scale" -> 100;
            case "ui.sounds", "ui.motion" -> 1;
            case "ui.volume" -> 60;
            default -> 0;
        };
    }

    private static int on(OptionInstance<Boolean> option) {
        return option.get() ? 1 : 0;
    }

    private static int percent(OptionInstance<Double> option) {
        return (int) Math.round(option.get() * 100);
    }
}
