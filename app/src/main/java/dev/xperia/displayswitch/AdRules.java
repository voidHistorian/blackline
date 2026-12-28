// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Locale;

/** One sorted ASCII table for all levels. Only the table and row offsets stay in memory. */
final class AdRules {
    enum Level {
        BALANCED(1, "Balanced", "HaGeZi Normal · Fewer site issues"),
        STRICT(2, "Strict", "HaGeZi Pro · Default"),
        MAXIMUM(4, "Maximum", "HaGeZi Ultimate · May break sites");

        final int mask;
        final String label, detail;
        Level(int mask, String label, String detail) {
            this.mask = mask;
            this.label = label;
            this.detail = detail;
        }

        static Level saved(String name) {
            for (Level level : values()) if (level.name().equals(name)) return level;
            return STRICT;
        }
    }

    private final byte[] table;
    private final int[] rows;

    AdRules(InputStream input) throws IOException {
        try (InputStream stream = input; ByteArrayOutputStream data = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[65536];
            for (int n; (n = stream.read(buffer)) != -1;) data.write(buffer,0,n);
            table = data.toByteArray();
        }
        int[] offsets = new int[350000];
        int count = 0, start = 0, levels = 0;
        for (int i = 0; i < table.length; i++) {
            if (table[i] != '\n') continue;
            if (table[start] != '#') {
                int mask = table[start] - '0';
                if (mask < 1 || mask > 7 || i <= start + 1) throw new IOException("Invalid ad rule");
                levels |= mask;
                if (count == offsets.length) offsets = Arrays.copyOf(offsets,2 * count);
                offsets[count++] = start;
            }
            start = i + 1;
        }
        if (levels != 7 || start != table.length) throw new IOException("Incomplete ad rules");
        rows = Arrays.copyOf(offsets,count);
    }

    static String normalize(String host) {
        if (host == null) return "";
        host = host.toLowerCase(Locale.ROOT);
        return host.endsWith(".") ? host.substring(0, host.length() - 1) : host;
    }

    private int compare(String name, int from, int offset) {
        for (int i = from; i < name.length(); i++) {
            int ch = table[offset++];
            if (ch == '\n') return 1;
            int diff = name.charAt(i) - ch;
            if (diff != 0) return diff;
        }
        return table[offset] == '\n' ? 0 : -1;
    }

    boolean blocks(String host, Level level) {
        String name = normalize(host);
        int from = 0;
        while (from < name.length()) {
            int lo = 0, hi = rows.length - 1;
            while (lo <= hi) {
                int mid = (lo + hi) >>> 1;
                int offset = rows[mid];
                int cmp = compare(name,from,offset + 1);
                if (cmp < 0) hi = mid - 1;
                else if (cmp > 0) lo = mid + 1;
                else {
                    if (((table[offset] - '0') & level.mask) != 0) return true;
                    break; // A broader parent domain may still match this level.
                }
            }
            int dot = name.indexOf('.',from);
            if (dot < 0) break;
            from = dot + 1;
        }
        return false;
    }
}
