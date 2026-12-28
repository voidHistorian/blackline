// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.function.BooleanSupplier;
import java.util.function.LongConsumer;

final class TransferPipe {
    static void copy(InputStream source, OutputStream out, long expected,
                     BooleanSupplier stopped, LongConsumer progress) throws IOException {
        byte[] buffer = new byte[65536];
        long total = 0, nextUpdate = 0;
        while (!stopped.getAsBoolean()) {
            int n = source.read(buffer);
            if (n < 0) {
                if (total == 0 || (expected >= 0 && total != expected)) throw new IOException();
                progress.accept(total);
                return;
            }
            if (n > Long.MAX_VALUE - total || (expected >= 0 && n > expected - total))
                throw new IOException();
            out.write(buffer, 0, n);
            total += n;
            long now = System.nanoTime();
            if (nextUpdate == 0 || now - nextUpdate >= 0) {
                progress.accept(total);
                nextUpdate = now + 250_000_000L;
            }
        }
        throw new IOException("Cancelled");
    }
}
