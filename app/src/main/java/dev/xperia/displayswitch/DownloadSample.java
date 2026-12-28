// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.function.IntConsumer;

/** One short HTTPS transfer, including connection setup. Decimal megabits per second. */
final class DownloadSample {
    static final int BYTES = 2_000_000;
    final String route;
    final String signal;
    final long elapsed;
    final double mbps;

    DownloadSample(String route, String signal, long millis) {
        if (millis <= 0) throw new IllegalArgumentException("Invalid duration");
        this.route = route;
        this.signal = signal;
        elapsed = millis;
        mbps = BYTES * 8.0 / (1000 * (double) millis);
    }

    static void verify(int status, long length, String type, String encoding) throws IOException {
        if (status != 200 || (length != -1 && length != BYTES)
                || (encoding != null && !"identity".equalsIgnoreCase(encoding))
                || (type != null && type.toLowerCase(Locale.ROOT).contains("html"))) {
            throw new IOException("Unexpected response");
        }
    }

    static void read(InputStream input, IntConsumer progress) throws IOException {
        byte[] scratch = new byte[32768];
        int count = 0;
        while (count < BYTES) {
            int n = input.read(scratch, 0, Math.min(scratch.length, BYTES - count));
            if (n <= 0) throw new EOFException();
            count += n;
            progress.accept(count);
        }
    }

    String speed() {
        return String.format(Locale.getDefault(), mbps < 1 ? "%.2f Mbps" : "%.1f Mbps", mbps);
    }

    String summary() {
        return route + "  ·  " + String.format(Locale.getDefault(), "%.2f s", elapsed / 1000.0)
                + (signal.isEmpty() ? "" : "\n" + signal);
    }

    String compare(DownloadSample previous) {
        if (!route.equals(previous.route)) return "Different connection types";
        double percent = (mbps / previous.mbps - 1) * 100;
        if (Math.abs(percent) < 1) return "Within 1% of the previous test";
        return Math.round(Math.abs(percent)) + (percent > 0 ? "% faster" : "% slower")
                + " than the previous test";
    }
}
