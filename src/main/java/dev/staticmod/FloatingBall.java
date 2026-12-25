package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

/** The draggable ball. Its place is stored as a share (0 to 1) of the screen. */
class FloatingBall {
    enum Release { NOT_OURS, DRAGGED, TAP }

    private static final int SIZE = 30;
    /** Extra touch area around the ball, on every side. */
    private static final int TOUCH_PADDING = 10;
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

    /** faded is used while playing, so the ball does not block the view. */
    void draw(GuiGraphicsExtractor graphics, int width, int height, boolean faded) {
        int x = x(width);
        int y = y(height);
        boolean active = held || fingerId != -1;
        int alpha = faded && !active ? 0xA0000000 : 0xF0000000;
        // thin blue ring, dark centre, white dot
        Draw.circle(graphics, x, y, SIZE, alpha | 0x3D8BFF, alpha | 0x2A63E8);
        Draw.circle(graphics, x + 2, y + 2, SIZE - 4, alpha | 0x0E1628, alpha | 0x0E1628);
        int dot = active ? 14 : 10;
        Draw.circle(graphics, x + (SIZE - dot) / 2, y + (SIZE - dot) / 2, dot, alpha | 0xFFFFFF, alpha | 0xD6E4FF);
    }

    private long fingerId = -1;
    private float keptYaw;
    private float keptPitch;

    private boolean onBall(double px, double py, int width, int height) {
        double insideX = px - x(width);
        double insideY = py - y(height);
        return insideX >= -TOUCH_PADDING && insideY >= -TOUCH_PADDING
                && insideX < SIZE + TOUCH_PADDING && insideY < SIZE + TOUCH_PADDING;
    }

    /** Called every frame while playing. Returns true when the ball was tapped. */
    boolean playFrame(Minecraft client, int width, int height) {
        if (client.player == null) {
            return false;
        }
        Touch.Finger finger = Touch.find(fingerId, f -> onBall(f.x() * width, f.y() * height, width, height));
        if (finger == null) {
            if (fingerId == -1) {
                return false;
            }
            fingerId = -1;
            if (!moved) {
                return true;
            }
            save();
            return false;
        }
        double px = finger.x() * width;
        double py = finger.y() * height;
        if (fingerId == -1) {
            fingerId = finger.id();
            moved = false;
            startX = px;
            startY = py;
            offsetX = px - x(width);
            offsetY = py - y(height);
            keptYaw = client.player.getYRot();
            keptPitch = client.player.getXRot();
        }
        move(px, py, width, height);
        // hold the camera still while the finger is on the ball
        client.player.setYRot(keptYaw);
        client.player.setXRot(keptPitch);
        return false;
    }

    void stopTouch() {
        fingerId = -1;
    }

    private void move(double px, double py, int width, int height) {
        if (Math.abs(px - startX) > DRAG_START || Math.abs(py - startY) > DRAG_START) {
            moved = true;
        }
        if (moved) {
            shareX = clamp((px - offsetX) / Math.max(1, width - SIZE), 1);
            shareY = clamp((py - offsetY) / Math.max(1, height - SIZE), 1);
        }
    }

    boolean press(MouseButtonEvent event, int width, int height) {
        held = false;
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        double insideX = event.x() - x(width);
        double insideY = event.y() - y(height);
        if (insideX < -TOUCH_PADDING || insideY < -TOUCH_PADDING
                || insideX >= SIZE + TOUCH_PADDING || insideY >= SIZE + TOUCH_PADDING) {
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
        move(event.x(), event.y(), width, height);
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
