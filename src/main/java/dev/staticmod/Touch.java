package dev.staticmod;

import org.lwjgl.PointerBuffer;
import org.lwjgl.sdl.SDLStdinc;
import org.lwjgl.sdl.SDLTouch;
import org.lwjgl.sdl.SDL_Finger;
import java.nio.LongBuffer;

/**
 * Reads the finger position straight from SDL (Minecraft's input library). This works while
 * playing, but only if the launcher passes touches on to SDL. Many may not.
 */
final class Touch {
    record Finger(long id, double x, double y) { }

    /** True once any finger has been seen. */
    static boolean detected;
    private static boolean broken;

    private Touch() {
    }

    /** The finger with this id, or with id -1 the first finger that passes the test. */
    static Finger find(long wanted, java.util.function.Predicate<Finger> test) {
        if (broken) {
            return null;
        }
        try {
            LongBuffer devices = SDLTouch.SDL_GetTouchDevices();
            if (devices == null) {
                return null;
            }
            Finger found = null;
            for (int d = devices.position(); d < devices.limit() && found == null; d++) {
                PointerBuffer fingers = SDLTouch.SDL_GetTouchFingers(devices.get(d));
                if (fingers == null) {
                    continue;
                }
                for (int i = fingers.position(); i < fingers.limit() && found == null; i++) {
                    SDL_Finger raw = SDL_Finger.create(fingers.get(i));
                    Finger finger = new Finger(raw.id(), raw.x(), raw.y());
                    detected = true;
                    if (wanted == -1 ? test.test(finger) : finger.id() == wanted) {
                        found = finger;
                    }
                }
                SDLStdinc.SDL_free(fingers);
            }
            SDLStdinc.SDL_free(devices);
            return found;
        } catch (RuntimeException | LinkageError e) {
            broken = true;
            System.err.println("[Static] Direct touch is not available: " + e);
            return null;
        }
    }
}
