package dev.staticmod;

import dev.staticmod.ui.HudEditor;
import dev.staticmod.ui.Shortcuts;
import dev.staticmod.ui.Theme;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Everything Static remembers, in config/static.properties. */
final class Settings implements HudEditor.Store {
    static final Settings INSTANCE = new Settings();

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("static.properties");
    private final Properties properties = new Properties();
    /** Parsed values, because the ball and HUD ask for them every frame. */
    private final Map<String, Double> numbers = new HashMap<>();

    private Settings() {
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                properties.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("[Static] Could not read settings: " + e.getMessage());
            }
        }
        newLook();
        applyColors();
        Shortcuts.addExamples(this);
    }

    /** 1.4.0 turned the menu dark. Colours that were only the old defaults follow along. */
    private void newLook() {
        if (get("theme.version", 0) >= 2) {
            return;
        }
        if (get("color.primary", 0xE4F0FF) == 0xE4F0FF && get("color.secondary", 0x2F7DF0) == 0x2F7DF0) {
            properties.remove("color.primary");
            properties.remove("color.secondary");
            numbers.clear();
        }
        set("theme.version", 2);
    }

    int color(int slot) {
        return (int) get(slot == 0 ? "color.primary" : "color.secondary",
                slot == 0 ? Theme.DEFAULT_PRIMARY : Theme.DEFAULT_SECONDARY) & 0xFFFFFF;
    }

    void color(int slot, int rgb) {
        set(slot == 0 ? "color.primary" : "color.secondary", rgb);
        applyColors();
    }

    private void applyColors() {
        Theme.apply(color(0), color(1));
    }

    @Override
    public double get(String key, double fallback) {
        Double known = numbers.get(key);
        if (known != null) {
            return known;
        }
        String text = properties.getProperty(key);
        if (text == null) {
            return fallback;
        }
        try {
            double value = Double.parseDouble(text);
            if (Double.isFinite(value)) {
                numbers.put(key, value);
                return value;
            }
        } catch (NumberFormatException e) {
            // a hand-edited file; use the normal value
        }
        return fallback;
    }

    @Override
    public void set(String key, double value) {
        properties.setProperty(key, Double.toString(value));
        numbers.remove(key);
    }

    @Override
    public String text(String key, String fallback) {
        return properties.getProperty(key, fallback);
    }

    @Override
    public void setText(String key, String value) {
        properties.setProperty(key, value);
        numbers.remove(key);
    }

    @Override
    public void save() {
        try (Writer writer = Files.newBufferedWriter(file)) {
            properties.store(writer, "Static settings");
        } catch (IOException e) {
            System.err.println("[Static] Could not save settings: " + e.getMessage());
        }
    }
}
