// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.util.function.LongConsumer;
import javax.net.ssl.HttpsURLConnection;

/** A single confirmed HTTPS GET or a copy from the session buffer. */
final class BrowserTransfer {
    private final ContentResolver resolver;
    private final LongConsumer progress;
    private volatile HttpsURLConnection connection;
    private volatile boolean stopped;
    volatile long expected = -1;
    private Uri pending;

    BrowserTransfer(ContentResolver resolver, LongConsumer progress) {
        this.resolver = resolver;
        this.progress = progress;
    }

    void cancel() {
        stopped = true;
        HttpsURLConnection current = connection;
        if (current != null) new Thread(current::disconnect, "Close private transfer").start();
        discardPending();
    }

    private void check() throws IOException {
        if (stopped) throw new IOException();
    }

    private synchronized void discardPending() {
        if (pending == null) return;
        try { resolver.delete(pending, null, null); }
        catch (RuntimeException ignored) { /* Never expose a partial item. */ }
        pending = null;
    }

    private synchronized Uri create(String name) throws IOException {
        check();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, name);
        values.put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream");
        values.put(MediaStore.Downloads.IS_PENDING, 1);
        pending = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (pending == null) throw new IOException();
        return pending;
    }

    private synchronized void commit() throws IOException {
        check();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.IS_PENDING, 0);
        if (resolver.update(pending, values, null, null) != 1) throw new IOException();
        pending = null;
    }

    private void save(String name, InputStream source, long expected) throws IOException {
        try {
            Uri output = create(name);
            try (OutputStream out = resolver.openOutputStream(output)) {
                if (out == null) throw new IOException();
                TransferPipe.copy(source, out, expected, () -> stopped, progress);
            }
            commit();
        } finally { discardPending(); }
    }

    void save(PrivateFile file) throws IOException {
        expected = file.size();
        save(file.name, file.stream(), expected);
    }

    PrivateFile fetch(URL url, String cookie, boolean keep) throws IOException {
        check();
        HttpsURLConnection c = (HttpsURLConnection)url.openConnection();
        connection = c;
        PrivateFile file = null;
        try {
            check();
            c.setConnectTimeout(12000);
            c.setReadTimeout(15000);
            c.setUseCaches(false);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("Accept-Encoding", "identity");
            if (cookie != null && !cookie.isEmpty()) c.setRequestProperty("Cookie", cookie);
            if (c.getResponseCode() != 200) throw new IOException();
            expected = c.getContentLengthLong();
            String type = c.getContentType();
            if ((!keep && expected > PrivateFile.LIMIT)
                    || (type != null && type.toLowerCase(java.util.Locale.ROOT).contains("html")))
                throw new IOException();
            String name = FileRanges.filename(url);
            try (InputStream in = c.getInputStream()) {
                if (keep) save(name, in, expected);
                else {
                    file = new PrivateFile(name, type);
                    TransferPipe.copy(in, file, expected, () -> stopped, progress);
                    check();
                }
            }
            return file;
        } catch (IOException | RuntimeException error) {
            if (file != null) file.erase();
            throw error;
        } finally {
            connection = null;
            c.disconnect();
        }
    }
}
