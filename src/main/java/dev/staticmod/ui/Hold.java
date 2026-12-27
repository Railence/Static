package dev.staticmod.ui;

/** Times a finger resting on the ball: a hold fires once, and never after the finger has moved. */
public final class Hold {
    private long start;
    private boolean moved;
    private boolean fired;

    public void start(long now) {
        start = now;
        moved = false;
        fired = false;
    }

    public void moved() {
        moved = true;
    }

    public boolean hasMoved() {
        return moved;
    }

    public boolean fired() {
        return fired;
    }

    /** True exactly once, when the finger has rested long enough. */
    public boolean due(long now, long needed) {
        if (moved || fired || now - start < needed) {
            return false;
        }
        fired = true;
        return true;
    }

    /** 0 to 1 while waiting; 0 for a quick tap, a drag, or after firing. */
    public double progress(long now, long needed) {
        if (moved || fired || now - start < 200) {
            return 0;
        }
        return Math.min(1, (now - start) / (double) needed);
    }
}
