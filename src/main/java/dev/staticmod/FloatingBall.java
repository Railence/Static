package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

/** The draggable ball. Its place is stored as a share (0 to 1) of the screen. */
class FloatingBall {
    enum Release { NOT_OURS, DRAGGED, TAP }

    private static final int SIZE = 24;
    private static final int DRAG_START = 4;
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("static.properties");

    private double shareX = 0.0;
    private double shareY = 0.4;
    private boolean held;
    private boolean moved;
    private double startX;
    private double startY;
    private double offsetX;
    private double offsetY;

    FloatingBall() {
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                Properties p = new Properties();
                p.load(reader);
                shareX = clamp(Double.parseDouble(p.getProperty("ballX", "0")), 1);
                shareY = clamp(Double.parseDouble(p.getProperty("ballY", "0.4")), 1);
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("[Static] Could not read settings: " + e.getMessage());
            }
        }
    }

    private static double clamp(double value, double max) {
        return Math.max(0, Math.min(value, max));
    }

    private int x(int width) {
        return (int) Math.round(shareX * (width - SIZE));
    }

    private int y(int height) {
        return (int) Math.round(shareY * (height - SIZE));
    }

    void draw(GuiGraphicsExtractor graphics, int width, int height) {
        int x = x(width);
        int y = y(height);
        circle(graphics, x, y, SIZE, 0xFFFFFFFF);
        circle(graphics, x + 2, y + 2, SIZE - 4, 0xFF2F7BFF);
        circle(graphics, x + 8, y + 8, SIZE - 16, 0xFFFFFFFF);
    }

    /** Draws a filled circle one row at a time. */
    private static void circle(GuiGraphicsExtractor graphics, int x, int y, int size, int color) {
        double radius = size / 2.0;
        for (int row = 0; row < size; row++) {
            double dy = row + 0.5 - radius;
            int half = (int) Math.round(Math.sqrt(radius * radius - dy * dy));
            graphics.fill((int) radius + x - half, y + row, (int) radius + x + half, y + row + 1, color);
        }
    }

    boolean press(MouseButtonEvent event, int width, int height) {
        held = false;
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        double insideX = event.x() - x(width);
        double insideY = event.y() - y(height);
        if (insideX < 0 || insideY < 0 || insideX >= SIZE || insideY >= SIZE) {
            return false;
        }
        held = true;
        moved = false;
        startX = event.x();
        startY = event.y();
        offsetX = insideX;
        offsetY = insideY;
        return true;
    }

    boolean drag(MouseButtonEvent event, int width, int height) {
        if (!held) {
            return false;
        }
        if (Math.abs(event.x() - startX) > DRAG_START || Math.abs(event.y() - startY) > DRAG_START) {
            moved = true;
        }
        if (moved) {
            shareX = clamp((event.x() - offsetX) / Math.max(1, width - SIZE), 1);
            shareY = clamp((event.y() - offsetY) / Math.max(1, height - SIZE), 1);
        }
        return true;
    }

    Release release(MouseButtonEvent event) {
        if (!held || event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return Release.NOT_OURS;
        }
        held = false;
        if (!moved) {
            return Release.TAP;
        }
        save();
        return Release.DRAGGED;
    }

    private void save() {
        Properties p = new Properties();
        p.setProperty("ballX", Double.toString(shareX));
        p.setProperty("ballY", Double.toString(shareY));
        try (Writer writer = Files.newBufferedWriter(file)) {
            p.store(writer, "Static settings");
        } catch (IOException e) {
            System.err.println("[Static] Could not save settings: " + e.getMessage());
        }
    }
}
