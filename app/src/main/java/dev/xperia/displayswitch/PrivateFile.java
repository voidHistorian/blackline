// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

/** Private session payload. No path, content provider, disk cache or inherited file descriptor. */
final class PrivateFile extends OutputStream {
    static final int LIMIT = 32 * 1024 * 1024;
    private static final int BLOCK = 65536;
    private final ArrayList<byte[]> blocks = new ArrayList<>();
    private int size;
    private boolean erased;
    final String name, type;

    PrivateFile(String name, String mime) {
        this.name = name;
        this.type = mime == null ? "application/octet-stream"
                : mime.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
    }

    static URI web(String value) {
        if (value == null || value.length() > 8192) return null;
        try {
            URI uri = new URI(value);
            if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getRawUserInfo() == null && uri.getPort() <= 65535
                    && uri.getPort() != 0 && !value.contains("\\")) return uri;
        } catch (java.net.URISyntaxException ignored) { }
        return null;
    }

    static String address(String input) {
        String s = input.trim();
        if (s.isEmpty() || s.length() > 8192) return null;
        if (s.matches("(?is)^[a-z][a-z0-9+.-]*:.*")) return web(s) == null ? null : s;
        if (s.contains(".") && !s.contains(" ")) {
            String u = "https://" + s;
            return web(u) == null ? null : u;
        }
        if (s.contains("@") || s.contains("://") || s.startsWith("/")) return null;
        try { return "https://duckduckgo.com/?q=" + URLEncoder.encode(s, "UTF-8"); }
        catch (java.io.UnsupportedEncodingException impossible) { throw new AssertionError(); }
    }

    static URL download(String value) throws IOException {
        URI uri = web(value);
        if (uri == null || uri.getRawFragment() != null) throw new IOException();
        return uri.toURL();
    }

    static boolean sameOrigin(String page, URL target) {
        URI uri = web(page);
        return uri != null && uri.getHost().equalsIgnoreCase(target.getHost())
                && (uri.getPort() == -1 ? 443 : uri.getPort()) == (target.getPort() == -1 ? 443 : target.getPort());
    }

    @Override public void write(int b) throws IOException {
        write(new byte[] {(byte)b}, 0, 1);
    }

    @Override public synchronized void write(byte[] bytes, int offset, int length) throws IOException {
        if (erased || length > LIMIT - size) throw new IOException();
        if (offset < 0 || length < 0 || offset > bytes.length - length) throw new IndexOutOfBoundsException();
        while (length > 0) {
            if (size % BLOCK == 0) blocks.add(new byte[BLOCK]);
            int n = Math.min(length, BLOCK - size % BLOCK);
            System.arraycopy(bytes, offset, blocks.get(size / BLOCK), size % BLOCK, n);
            size += n;
            offset += n;
            length -= n;
        }
    }

    synchronized int size() { return size; }

    InputStream stream() {
        return new InputStream() {
            private int position;
            private final byte[] one = new byte[1];
            @Override public int read() {
                return read(one,0,1) == 1 ? one[0] & 255 : -1;
            }
            @Override public int read(byte[] dest, int offset, int length) {
                if (length == 0) return 0;
                int n = readAt(position,dest,offset,length);
                if (n > 0) position += n;
                return n;
            }
        };
    }

    synchronized int readAt(long p, byte[] dst, int off, int length) {
        if (erased || p < 0 || p >= size) return -1;
        int pos = (int)p;
        int count = Math.min(length, size - pos);
        for (int left = count; left > 0; ) {
            int n = Math.min(left, BLOCK - pos % BLOCK);
            System.arraycopy(blocks.get(pos / BLOCK), pos % BLOCK, dst, off, n);
            pos += n;
            off += n;
            left -= n;
        }
        return count;
    }

    synchronized void erase() {
        erased = true;
        for (byte[] block : blocks) Arrays.fill(block, (byte)0);
        blocks.clear();
        size = 0;
    }
}
