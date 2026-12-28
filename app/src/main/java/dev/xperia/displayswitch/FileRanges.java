// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A validated immutable representation, split into disjoint sequential ranges. */
final class FileRanges {
    static final long MIB = 1024 * 1024;
    private static final Pattern CONTENT = Pattern.compile("bytes (\\d{1,19})-(\\d{1,19})/(\\d{1,19})");
    final String tag;
    final long size;
    private final long mobileLimit;
    private long next, mobileReserved;

    static URL parse(String input) throws IOException {
        try {
            URI uri = new URI(input.trim());
            if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getRawUserInfo() == null && uri.getRawFragment() == null
                    && (uri.getPort() == -1 || uri.getPort() == 443)) return uri.toURL();
        } catch (java.net.URISyntaxException ignored) { }
        throw new IOException("Use a direct HTTPS link without a login or fragment.");
    }

    static final class Part {
        final long start, length;
        Part(long start, long length) { this.start = start; this.length = length; }
        long end() { return start + length - 1; }
    }

    FileRanges(String tag, String contentRange, boolean sample) throws IOException {
        if (tag == null || !tag.matches("\"[!#-~]+\""))
            throw new IOException("This server does not provide a strong file version tag.");
        Matcher m = CONTENT.matcher(contentRange == null ? "" : contentRange);
        if (!m.matches() || !"0".equals(m.group(1)) || !"0".equals(m.group(2)))
            throw new IOException("The server does not support exact download ranges.");
        try { size = Long.parseLong(m.group(3)); }
        catch (NumberFormatException invalid) { throw new IOException("Invalid file length."); }
        if (size < 2) throw new IOException("The file is too small to split.");
        this.tag = tag;
        mobileLimit = Math.min(size / 2, (sample ? 2 : 32) * MIB);
    }

    boolean fits(long usable) {
        // Temporary ranges and the finished MediaStore copy coexist during delivery.
        return usable >= 8 * MIB && size <= (usable - 8 * MIB) / 2;
    }

    void verify(Part part, String returnedTag, String range, long length) throws IOException {
        String expected = "bytes " + part.start + "-" + part.end() + "/" + size;
        if (!tag.equals(returnedTag) || !expected.equals(range)
                || (length != -1 && length != part.length))
            throw new IOException("File version or range changed. No file saved.");
    }

    // Reserve a small first mobile slice before the Wi-Fi worker can take the whole file.
    synchronized Part claim(boolean mobile, long requested) {
        if (requested <= 0) throw new IllegalArgumentException();
        long count = Math.min(requested, size - next);
        if (mobile) {
            // Leave the tail for Wi-Fi once both links have had a chance to contribute.
            if (mobileReserved > 0 && size - next <= MIB) return null;
            count = Math.min(count, mobileLimit - mobileReserved);
        }
        if (count == 0) return null;
        Part part = new Part(next, count);
        next += count;
        if (mobile) mobileReserved += count;
        return part;
    }

    // Aim for roughly a second of work per request, with smaller slices on slow paths.
    static long nextSize(boolean mobile, long bytes, long millis) {
        return Math.max(mobile ? 65536L : 262144L, Math.min(mobile ? MIB / 2 : 2 * MIB,
                bytes * 1000L / Math.max(1, millis)));
    }

    static String filename(URL url) {
        String path = url.getPath();
        String name = path.substring(path.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._-]", "_");
        if (name.startsWith(".") || name.isEmpty() || name.length() > 120) return "Blackline-download.bin";
        return name;
    }
}
