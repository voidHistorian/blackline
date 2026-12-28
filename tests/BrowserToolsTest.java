// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.io.*;

public final class BrowserToolsTest {
    private static void check(boolean value) { if (!value) throw new AssertionError(); }
    static final class Source extends InputStream {
        long remaining;
        Source(long n) { remaining = n; }
        public int read() { throw new AssertionError(); }
        public int read(byte[] buf, int off, int len) {
            if (remaining == 0) return -1;
            int n = (int)Math.min(remaining,len);
            remaining -= n;
            return n;
        }
    }
    static final class Sink extends OutputStream {
        long size;
        public void write(int b) { throw new AssertionError(); }
        public void write(byte[] b,int off,int n) { size += n; }
    }
    private static void copy(long actual,long expected,boolean stop,boolean success) throws Exception {
        Sink sink = new Sink();
        long[] reported = {0};
        try {
            TransferPipe.copy(new Source(actual),sink,expected,() -> stop && sink.size > 0,
                count -> { check(count >= reported[0]); reported[0] = count; });
            check(success && sink.size == actual && reported[0] == actual);
        } catch (IOException error) { check(!success); }
    }
    public static void main(String[] args) throws Exception {
        long size = (5L << 30) + 37;
        copy(size,size,false,true);
        copy(size,-1,false,true);
        copy(size,size,true,false);
        copy(65,64,false,false);
        copy(64,65,false,false);
        copy(0,-1,false,false);
        AdRules rules = new AdRules(new FileInputStream("app/src/main/res/raw/ad_domains.txt"));
        check(AdRules.Level.saved(null) == AdRules.Level.STRICT);
        check(AdRules.Level.saved("unknown") == AdRules.Level.STRICT);
        AdRules overlap = new AdRules(new ByteArrayInputStream(
            "3example.org\n4sub.example.org\n".getBytes("US-ASCII")));
        for (AdRules.Level level : AdRules.Level.values()) {
            check(AdRules.Level.saved(level.name()) == level);
            check(overlap.blocks("sub.example.org",level));
            check(rules.blocks("google-analytics.com",level));
            check(rules.blocks("PageAd2.GooGleSyndication.COM.",level));
            check(!rules.blocks("notgooglesyndication.com",level));
            check(!rules.blocks("google-analytics.com.example.org",level));
            check(!rules.blocks(null,level) && !rules.blocks("example.org",level));
            check(rules.blocks("analytics.247sports.com",level) == (level != AdRules.Level.BALANCED));
            check(rules.blocks("analytics.18forty.org",level) == (level == AdRules.Level.MAXIMUM));
        }
        // Check the packaged index against every positive membership and enforce ASCII ordering.
        int[] counts = new int[3];
        try (BufferedReader reader = new BufferedReader(new FileReader("app/src/main/res/raw/ad_domains.txt"))) {
            String prior = "";
            for (String line; (line = reader.readLine()) != null;) {
                if (line.startsWith("#")) continue;
                String domain = line.substring(1);
                check(prior.compareTo(domain) < 0);
                prior = domain;
                for (AdRules.Level level : AdRules.Level.values()) {
                    if (((line.charAt(0) - '0') & level.mask) == 0) continue;
                    check(rules.blocks(domain,level));
                    counts[level.ordinal()]++;
                }
            }
        }
        check(java.util.Arrays.equals(counts,new int[]{195851,239274,300181}));
        System.out.println("Strict default, all three local rule sets and parent matches passed");
        System.out.println("5 GiB stream simulation, cancellation, length and domain checks passed");
    }
}
