package dev.staticmod;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Receives real finger positions from the launcher, using the TouchController mod's message
 * format. The launcher listens on a local socket and names it in an environment variable.
 * Each message is: 1 byte length, 4 byte type, then the data.
 */
final class Touch {
    /** serial is new every time a finger lands, even if the id is used again. */
    record Finger(long serial, double x, double y) { }

    enum Kind { DOWN, MOVE, UP, CANCEL }

    /** Every change in order, so a tap shorter than one frame is not lost. */
    record Event(Kind type, long id, double x, double y, long time) { }

    private static final Queue<Event> EVENTS = new ConcurrentLinkedQueue<>();
    private static volatile boolean recording;
    /** When a finger last touched, moved or lifted. */
    static volatile long lastFingerAt;

    static void record(boolean on) {
        recording = on;
        EVENTS.clear();
    }

    static Event nextEvent() {
        return EVENTS.poll();
    }

    private static void note(Kind type, long id, double x, double y) {
        lastFingerAt = System.currentTimeMillis();
        if (recording) {
            EVENTS.add(new Event(type, id, x, y, lastFingerAt));
        }
    }

    private static long nextSerial = 1;

    private static final Map<Long, Finger> FINGERS = new ConcurrentHashMap<>();
    static volatile boolean connected;
    static volatile boolean detected;
    /** DroidBridge names its socket after itself. */
    static final boolean droidBridge = "DroidBridge".equals(System.getenv("TOUCH_CONTROLLER_PROXY_SOCKET"));

    private Touch() {
    }

    static void start() {
        String name = System.getenv("TOUCH_CONTROLLER_PROXY_SOCKET");
        if (name == null || name.isEmpty()) {
            System.out.println("[Static] The launcher did not offer finger input.");
            return;
        }
        Thread thread = new Thread(() -> listen(name), "Static finger input");
        thread.setDaemon(true);
        thread.start();
    }

    /** A copy of the fingers touching right now, oldest first. */
    static List<Finger> fingers() {
        List<Finger> list = new ArrayList<>(FINGERS.values());
        list.sort(Comparator.comparingLong(Finger::serial));
        return list;
    }

    static boolean idle() {
        return FINGERS.isEmpty();
    }

    /** The finger with this serial, or null if it has lifted. */
    static Finger finger(long serial) {
        for (Finger finger : FINGERS.values()) {
            if (finger.serial() == serial) {
                return finger;
            }
        }
        return null;
    }

    private static void listen(String name) {
        try (Arena arena = Arena.ofConfined()) {
            Linker linker = Linker.nativeLinker();
            SymbolLookup libc = linker.defaultLookup();
            ValueLayout.OfInt i = ValueLayout.JAVA_INT;
            MethodHandle socket = linker.downcallHandle(libc.find("socket").orElseThrow(),
                    FunctionDescriptor.of(i, i, i, i));
            MethodHandle connect = linker.downcallHandle(libc.find("connect").orElseThrow(),
                    FunctionDescriptor.of(i, i, ValueLayout.ADDRESS, i));
            MethodHandle read = linker.downcallHandle(libc.find("read").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_LONG, i, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
            MethodHandle close = linker.downcallHandle(libc.find("close").orElseThrow(), FunctionDescriptor.of(i, i));

            // Android "abstract" socket address: family 1, a zero byte, then the name
            byte[] bytes = name.getBytes(StandardCharsets.UTF_8);
            MemorySegment address = arena.allocate(110, 2);
            address.set(ValueLayout.JAVA_SHORT, 0, (short) 1);
            MemorySegment.copy(bytes, 0, address, ValueLayout.JAVA_BYTE, 3, Math.min(bytes.length, 107));

            int fd = (int) socket.invoke(1, 1, 0);
            if (fd < 0 || (int) connect.invoke(fd, address, 3 + Math.min(bytes.length, 107)) != 0) {
                System.err.println("[Static] Could not connect to the launcher's finger input.");
                return;
            }
            connected = true;
            System.out.println("[Static] Connected to the launcher's finger input.");

            MemorySegment buffer = arena.allocate(256);
            while (readFully(read, fd, buffer, 1)) {
                int length = buffer.get(ValueLayout.JAVA_BYTE, 0) & 0xFF;
                if (length == 0) {
                    continue;
                }
                if (!readFully(read, fd, buffer, length)) {
                    break;
                }
                handle(ByteBuffer.wrap(buffer.asSlice(0, length).toArray(ValueLayout.JAVA_BYTE)));
            }
            close.invoke(fd);
        } catch (Throwable e) {
            System.err.println("[Static] Finger input stopped: " + e);
        }
        connected = false;
        FINGERS.clear();
    }

    private static boolean readFully(MethodHandle read, int fd, MemorySegment buffer, int length)
            throws Throwable {
        int done = 0;
        while (done < length) {
            long got = (long) read.invoke(fd, buffer.asSlice(done), (long) (length - done));
            if (got <= 0) {
                return false;
            }
            done += (int) got;
        }
        return true;
    }

    private static void handle(ByteBuffer message) {
        if (message.remaining() < 4) {
            return;
        }
        int type = message.getInt();
        if (type == 1 && message.remaining() == 12) {          // finger down or moved
            long id = message.getInt();
            float x = message.getFloat();
            float y = message.getFloat();
            Finger old = FINGERS.get(id);
            Finger now = new Finger(old == null ? nextSerial++ : old.serial(), x, y);
            FINGERS.put(id, now);
            detected = true;
            note(old == null ? Kind.DOWN : Kind.MOVE, now.serial(), x, y);
        } else if (type == 2 && message.remaining() == 4) {    // one finger lifted
            Finger gone = FINGERS.remove((long) message.getInt());
            if (gone != null) {
                note(Kind.UP, gone.serial(), gone.x(), gone.y());
            }
        } else if (type == 3) {                                // all fingers lifted
            FINGERS.clear();
            note(Kind.CANCEL, 0, 0, 0);
        }
    }
}
