package dev.staticmod;

import dev.staticmod.ui.HudEditor;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Everything Static remembers, in config/static.properties. */
final class Settings implements HudEditor.Store {
    static final Settings INSTANCE = new Settings();

    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("static.properties");
    private final Properties properties = new Properties();

    private Settings() {
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                properties.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("[Static] Could not read settings: " + e.getMessage());
            }
        }
    }

    @Override
    public double get(String key, double fallback) {
        try {
            double value = Double.parseDouble(properties.getProperty(key, Double.toString(fallback)));
            return Double.isFinite(value) ? value : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public void set(String key, double value) {
        properties.setProperty(key, Double.toString(value));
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
