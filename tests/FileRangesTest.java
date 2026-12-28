// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.io.IOException;
import java.util.Random;

public final class FileRangesTest {
    private interface Attempt { void run() throws IOException; }
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
    private static void rejects(Attempt test) throws IOException {
        try { test.run(); } catch (IOException expected) { return; }
        throw new AssertionError("Accepted unsafe range");
    }

    public static void main(String[] args) throws Exception {
        rejects(() -> FileRanges.parse("http://example.com/x"));
        rejects(() -> FileRanges.parse("https://foo@example.com/x"));
        rejects(() -> FileRanges.parse("https://example.com/x#bad"));
        check(FileRanges.filename(FileRanges.parse("https://example.com/a.zip?token=abc")).equals("a.zip"));
        String tag = "\"abc\"";
        rejects(() -> new FileRanges("W/" + tag, "bytes 0-0/100", false));
        rejects(() -> new FileRanges(null, "bytes 0-0/100", false));
        rejects(() -> new FileRanges(tag, "bytes 0-0/9223372036854775808", false));
        FileRanges big = new FileRanges(tag, "bytes 0-0/5368709121", false);
        check(big.fits(12L << 30) && !big.fits(10L << 30));
        check(big.claim(true, Long.MAX_VALUE).length == 32 * FileRanges.MIB);
        check(big.claim(false, Long.MAX_VALUE).end() == big.size - 1);
        check(!new FileRanges(tag, "bytes 0-0/9223372036854775807", false).fits(Long.MAX_VALUE));
        rejects(() -> new FileRanges(tag, "bytes 1-1/100", false));
        FileRanges ranges = new FileRanges(tag, "bytes 0-0/100", false);
        FileRanges.Part part = ranges.claim(true, 100);
        ranges.verify(part, tag, "bytes 0-49/100", 50);
        rejects(() -> ranges.verify(part, "\"different\"", "bytes 0-49/100", 50));
        rejects(() -> ranges.verify(part, tag, "bytes 0-48/100", 50));
        rejects(() -> ranges.verify(part, tag, "bytes 0-49/100", 49));
        rejects(() -> ranges.verify(part, tag, "bytes 0-49/101", 50));
        check(ranges.claim(true, 1) == null);
        Random order = new Random(101);
        for (int i = 0; i < 250; i++) {
            long size = i == 0 ? 2 : 2 + order.nextInt(1_000_000_000);
            boolean sample = i % 2 == 0;
            FileRanges f = new FileRanges(tag, "bytes 0-0/" + size, sample);
            long sum = 0, mobile = 0;
            while (sum < size) {
                boolean cell = order.nextBoolean();
                FileRanges.Part p = f.claim(cell, 1 + order.nextInt(4_000_000));
                if (p == null) { check(cell); continue; }
                check(p.start == sum && p.length > 0 && p.end() < size);
                sum += p.length;
                if (cell) mobile += p.length;
            }
            check(sum == size && mobile <= size / 2 && mobile <= (sample ? 2 : 32) * FileRanges.MIB);
            check(f.claim(false, 100) == null && f.claim(true, 100) == null);
        }
        check(FileRanges.nextSize(true, 100000, 0) == FileRanges.MIB / 2);
        FileRanges tail = new FileRanges(tag, "bytes 0-0/2097152", false);
        tail.claim(true, 128 * 1024);
        tail.claim(false, FileRanges.MIB);
        check(tail.claim(true, 65536) == null);
        check(tail.claim(false, FileRanges.MIB).length == FileRanges.MIB - 128 * 1024);
        check(FileRanges.nextSize(false, 100, 2000) == 262144);
        System.out.println("Range checks passed, including 250 interleavings");
    }
}
