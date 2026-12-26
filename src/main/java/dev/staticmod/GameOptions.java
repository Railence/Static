package dev.staticmod;

import net.minecraft.client.AttackIndicatorStatus;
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
            case "bob" -> on(o.bobView());
            case "vignette" -> on(o.vignette());
            case "render" -> o.renderDistance().get();
            case "clouds" -> o.cloudStatus().get().ordinal();
            case "shadows" -> on(o.entityShadows());
            case "sensitivity" -> (int) Math.round(o.sensitivity().get() * 200);
            case "invert_y" -> on(o.invertMouseY());
            case "invert_x" -> on(o.invertMouseX());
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
            case "subtitles" -> on(o.showSubtitles());
            case "chat_size" -> percent(o.chatScale());
            case "chat_opacity" -> percent(o.chatOpacity());
            case "attack" -> o.attackIndicator().get().ordinal();
            case "flashes" -> on(o.hideLightningFlash());
            case "blur" -> o.menuBackgroundBlurriness().get();
            default -> (int) Settings.INSTANCE.get(id, fallback(id));
        };
    }

    static void change(Minecraft client, String id, int value) {
        Options o = client.options;
        if (id.startsWith("vol.")) {
            o.getSoundSourceOptionInstance(SoundSource.valueOf(id.substring(4))).set(value / 100.0);
        } else {
            switch (id) {
                case "fov" -> o.fov().set(value);
                case "bright" -> o.gamma().set(value / 100.0);
                case "bob" -> o.bobView().set(value > 0);
                case "vignette" -> o.vignette().set(value > 0);
                case "render" -> o.renderDistance().set(value);
                case "clouds" -> o.cloudStatus().set(CloudStatus.values()[value]);
                case "shadows" -> o.entityShadows().set(value > 0);
                case "sensitivity" -> o.sensitivity().set(value / 200.0);
                case "invert_y" -> o.invertMouseY().set(value > 0);
                case "invert_x" -> o.invertMouseX().set(value > 0);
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
                case "subtitles" -> o.showSubtitles().set(value > 0);
                case "chat_size" -> o.chatScale().set(value / 100.0);
                case "chat_opacity" -> o.chatOpacity().set(value / 100.0);
                case "attack" -> o.attackIndicator().set(AttackIndicatorStatus.values()[value]);
                case "flashes" -> o.hideLightningFlash().set(value > 0);
                case "blur" -> o.menuBackgroundBlurriness().set(value);
                default -> {
                    Settings.INSTANCE.set(id, value);
                    Settings.INSTANCE.save();
                    return;
                }
            }
        }
        o.save();
    }

    /** Changes several settings at once. */
    static void preset(Minecraft client, String id) {
        String[] ids = {"render", "sim", "particles", "clouds", "shadows", "entities", "lighting", "blend", "vsync"};
        int[] values = switch (id) {
            case "preset_fps" -> new int[] {6, 5, 2, 0, 0, 75, 0, 0, 0};
            case "preset_quality" -> new int[] {16, 12, 0, 2, 1, 125, 1, 5, 0};
            default -> new int[] {10, 8, 1, 1, 1, 100, 1, 2, 0};
        };
        for (int i = 0; i < ids.length; i++) {
            change(client, ids[i], values[i]);
        }
    }

    private static int fallback(String id) {
        return switch (id) {
            case "hold" -> 400;
            case "ball.size", "hud.background" -> 1;
            case "ball.opacity" -> 65;
            case "ball.menuOpacity" -> 100;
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
