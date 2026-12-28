// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

public final class DownloadSampleTest {
    private static void check(boolean valid) { if (!valid) throw new AssertionError(); }
    private interface Attempt { void run() throws IOException; }
    private static void reject(Attempt attempt) throws IOException {
        try { attempt.run(); } catch (IOException expected) { return; }
        throw new AssertionError("Accepted invalid response");
    }

    public static void main(String[] args) throws IOException {
        DownloadSample a = new DownloadSample("Mobile data", "", 2000);
        DownloadSample b = new DownloadSample("Mobile data", "", 1000);
        check(a.mbps == 8 && b.mbps == 16);
        check(a.compare(b).startsWith("50% slower"));
        check(b.compare(a).startsWith("100% faster"));
        check(b.compare(b).startsWith("Within"));
        check(b.compare(new DownloadSample("Wi-Fi", "", 1000)).startsWith("Different"));
        DownloadSample.verify(200, -1, null, null);
        DownloadSample.verify(200, 2_000_000, "application/octet-stream", "identity");
        reject(() -> DownloadSample.verify(302, -1, null, null));
        reject(() -> DownloadSample.verify(200, -1, "text/html", null));
        reject(() -> DownloadSample.verify(200, 1234, null, null));
        reject(() -> DownloadSample.verify(200, -1, null, "gzip"));
        reject(() -> DownloadSample.read(new ByteArrayInputStream(new byte[100]), n -> {}));
        ByteArrayInputStream data = new ByteArrayInputStream(new byte[2_000_010]);
        AtomicInteger last = new AtomicInteger();
        DownloadSample.read(data, n -> check(last.getAndSet(n) < n));
        check(data.available() == 10 && last.get() == 2_000_000);
        System.out.println("Download sample tests passed");
    }
}
