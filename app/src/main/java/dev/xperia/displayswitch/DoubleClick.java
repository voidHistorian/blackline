// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

/** Two complete clicks. Times come from the input event, using the uptime clock. */
final class DoubleClick {
    static final int MAX_HOLD_MS = 300;
    static final int MAX_GAP_MS = 380;
    private long down = -1;
    private long firstUp = -1;

    void reset() {
        down = firstUp = -1;
    }

    void press(long time) {
        if (down >= 0 || time <= firstUp || time - firstUp > MAX_GAP_MS) reset();
        down = time;
    }

    boolean release(long start, long end) {
        if (down < 0 || start != down || end < down || end - down > MAX_HOLD_MS) {
            reset();
            return false;
        }
        boolean pair = firstUp >= 0;
        down = -1;
        firstUp = pair ? -1 : end;
        return pair;
    }
}
