package dev.staticmod;

import java.io.IOException;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.staticmod.ui.Trackpad;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * DroidBridge leaves out its own virtual mouse while a mod reads finger positions, so when
 * that setting is on, Static works the mouse in menus itself and draws the cursor.
 */
public final class VirtualMouse implements Trackpad.Mouse {
    /** The game's own mouse, reached through the mixin. */
    public interface Game {
        void move(double x, double y);

        void button(boolean down);
    }

    public static final VirtualMouse INSTANCE = new VirtualMouse();
    /** The launcher's clicks for a finger arrive a little after it lifts. */
    private static final long AFTER_MS = 300;
    private static final Pattern SPEED =
            Pattern.compile("name=\"virtual_mouse_speed_percent\" value=\"(\\d+)\"");

    private final Trackpad trackpad = new Trackpad(this);
    private Game game;
    private boolean on;
    private boolean sending;
    private long lastOn;
    private long lastRead;
    private boolean enabled;
    private double speed = 1;
    /** Launcher presses that were held back, so their releases are held back too. */
    private int held;

    private VirtualMouse() {
    }

    /** True if a mouse event from the launcher was made by a finger Static is already handling. */
    public boolean blocks() {
        long now = System.currentTimeMillis();
        return !sending && now - lastOn < AFTER_MS && now - Touch.lastFingerAt < AFTER_MS;
    }

    /**
     * The same for a button. The launcher's own mouse buttons must keep working while another
     * finger moves the cursor, so a release is only held back if its press was.
     */
    public boolean blocksButton(boolean press) {
        if (sending) {
            return false;
        }
        if (!blocks()) {
            held = 0;
            return false;
        }
        if (press) {
            held++;
            return true;
        }
        if (held > 0) {
            held--;
            return true;
        }
        return false;
    }

    /** A mouse that is not a finger moved the cursor. */
    public void follow(double x, double y) {
        if (on && !sending) {
            trackpad.place(x, y);
        }
    }

    /** Called once every frame, before the game handles the mouse. */
    public void frame(Minecraft client, Game game) {
        long now = System.currentTimeMillis();
        boolean active = Touch.droidBridge && Touch.connected && client.gui.screen() != null && enabled(now);
        if (!active) {
            if (on) {
                this.game = game;
                trackpad.cancel();
                on = false;
                Touch.record(false);
            }
            return;
        }
        this.game = game;
        double width = client.getWindow().getScreenWidth();
        double height = client.getWindow().getScreenHeight();
        trackpad.size(width, height, speed);
        if (!on) {
            on = true;
            Touch.record(true);
            trackpad.place(width / 2, height / 2);
            move(trackpad.x(), trackpad.y());
        }
        lastOn = now;
        for (Touch.Event event; (event = Touch.nextEvent()) != null; ) {
            switch (event.type()) {
                case DOWN -> trackpad.down(event.id(), event.x(), event.y());
                case MOVE -> trackpad.move(event.id(), event.x(), event.y());
                case UP -> trackpad.up(event.id());
                case CANCEL -> trackpad.cancel();
            }
        }
    }

    @Override
    public void move(double x, double y) {
        sending = true;
        try {
            game.move(x, y);
        } finally {
            sending = false;
        }
    }

    @Override
    public void button(boolean down) {
        sending = true;
        try {
            game.button(down);
        } finally {
            sending = false;
        }
    }

    /** The launcher's cursor, drawn over menus. */
    void draw(Minecraft client, GuiGraphicsExtractor g, int width, int height) {
        if (!on) {
            return;
        }
        int scale = Math.max(1, (int) client.getWindow().getGuiScale());
        double screenWidth = client.getWindow().getScreenWidth();
        int x = (int) (trackpad.x() * width * scale / screenWidth);
        int y = (int) (trackpad.y() * height * scale / client.getWindow().getScreenHeight());
        double real = LookSpeed.screenWidth();
        g.pose().pushMatrix();
        g.pose().scale(1f / scale);
        CursorLook.draw(g, x, y, real > 0 ? width * scale / real : 1);
        g.pose().popMatrix();
    }

    /** The launcher's setting, read again about once a second so changing it works right away. */
    private boolean enabled(long now) {
        if (now - lastRead >= 1000) {
            lastRead = now;
            try {
                String prefs = Files.readString(TapGestures.PREFS);
                // the setting is off unless the file says it is on
                enabled = prefs.contains("name=\"virtual_mouse_enabled\" value=\"true\"");
                if (enabled) {
                    CursorLook.read(prefs);
                }
                Matcher matcher = SPEED.matcher(prefs);
                speed = matcher.find() ? Math.max(25, Math.min(300, Integer.parseInt(matcher.group(1)))) / 100.0 : 1;
            } catch (IOException | RuntimeException e) {
                enabled = false;
            }
        }
        return enabled;
    }
}
