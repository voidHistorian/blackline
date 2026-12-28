// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.Uri;
import android.os.SystemClock;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.net.ssl.HttpsURLConnection;

import static android.net.NetworkCapabilities.*;
import static dev.xperia.displayswitch.FileRanges.MIB;

final class SplitTransfer {
    static final String SAMPLE = "https://proof.ovh.net/files/10Mb.dat";
    interface Listener { void progress(long wifi, long mobile, long total); }

    private final Context app;
    private final ConnectivityManager manager;
    private final Network wifi;
    private final boolean both;
    private Network cell;
    private final URL url;
    private final boolean sample;
    private final Listener listener;
    private final Set<HttpsURLConnection> active = ConcurrentHashMap.newKeySet();
    private volatile boolean stopped;
    volatile String stage = "Wi-Fi link check";
    private FileRanges file;
    private long wireless, mobile, lastUpdate;
    private File temp;
    private boolean wifiRescue;

    SplitTransfer(Context context, URL url, boolean both, Listener listener) throws IOException {
        app = context.getApplicationContext();
        manager = app.getSystemService(ConnectivityManager.class);
        this.url = url;
        sample = SAMPLE.equals(url.toExternalForm());
        this.listener = listener;
        wifi = manager.getActiveNetwork();
        checkRoute(wifi, false);
        this.both = both;
    }

    private boolean valid(Network n, boolean cellular) {
        if (n == null) return false;
        NetworkCapabilities c = manager.getNetworkCapabilities(n);
        return c != null && c.hasTransport(cellular ? TRANSPORT_CELLULAR : TRANSPORT_WIFI)
                && c.hasCapability(NET_CAPABILITY_INTERNET) && c.hasCapability(NET_CAPABILITY_VALIDATED)
                && c.hasCapability(NET_CAPABILITY_NOT_VPN) && c.hasCapability(NET_CAPABILITY_NOT_SUSPENDED)
                && (!cellular || c.hasCapability(NET_CAPABILITY_NOT_ROAMING));
    }

    private void checkRoute(Network n, boolean cellular) throws IOException {
        check();
        if (wifi == null || !wifi.equals(manager.getActiveNetwork()) || !valid(wifi, false))
            throw new IOException("Connect to validated Wi-Fi. Dual download is unavailable over a VPN.");
        if (cellular && !valid(n, true)) throw new IOException("Mobile connection changed. Try again.");
    }

    void cancel() {
        stopped = true;
        new Thread(() -> {
            for (HttpsURLConnection c : active) c.disconnect();
        }, "Stop transfer").start();
    }

    private void check() throws InterruptedIOException {
        if (stopped) throw new InterruptedIOException("Transfer stopped.");
    }

    private HttpsURLConnection open(Network n, FileRanges.Part part) throws IOException {
        checkRoute(n, n.equals(cell));
        HttpsURLConnection c = (HttpsURLConnection)n.openConnection(url);
        c.setConnectTimeout(n.equals(cell) ? 6000 : 10000);
        c.setReadTimeout(n.equals(cell) ? 6000 : 15000);
        c.setInstanceFollowRedirects(false);
        c.setUseCaches(false);
        c.setRequestProperty("Accept-Encoding", "identity");
        c.setRequestProperty("User-Agent", "Blackline");
        c.setRequestProperty("Range", "bytes=" + part.start + "-" + part.end());
        if (file != null) c.setRequestProperty("If-Match", file.tag);
        active.add(c);
        return c;
    }

    private void fetch(Network network, FileRanges.Part part, RandomAccessFile out) throws IOException {
        boolean cellular = network.equals(cell);
        HttpsURLConnection c = open(network, part);
        try {
            check();
            int code = c.getResponseCode();
            if (code != 206) throw new IOException("Expected a partial file (HTTP " + code + "). Use a direct range-enabled link.");
            String encoding = c.getContentEncoding();
            if (encoding != null && !"identity".equalsIgnoreCase(encoding))
                throw new IOException("This server changed the file encoding.");
            String tag = c.getHeaderField("ETag"), range = c.getHeaderField("Content-Range");
            if (out == null) file = new FileRanges(tag, range, sample);
            file.verify(part, tag, range, c.getContentLengthLong());
            if (out != null) out.seek(part.start);
            try (InputStream input = c.getInputStream()) {
                byte[] buf = new byte[32768];
                long left = part.length;
                while (left > 0) {
                    check();
                    int count = input.read(buf, 0, (int)Math.min(left, buf.length));
                    if (count <= 0) throw new java.io.EOFException();
                    if (out != null) {
                        out.write(buf, 0, count);
                        report(cellular, count);
                    }
                    left -= count;
                }
            }
        } finally {
            active.remove(c);
            c.disconnect();
        }
    }

    synchronized String status() { return breakdown(wireless, mobile); }

    private synchronized void report(boolean cellular, int count) {
        if (cellular) mobile += count;
        else wireless += count;
        long now = SystemClock.elapsedRealtime();
        if (now - lastUpdate > 350 || wireless + mobile == file.size) {
            lastUpdate = now;
            listener.progress(wireless, mobile, file.size);
        }
    }

    private void worker(Network network, FileRanges.Part first) throws IOException {
        boolean cellular = network.equals(cell);
        try (RandomAccessFile out = new RandomAccessFile(temp, "rw")) {
            for (FileRanges.Part p = first; p != null; ) {
                long start = SystemClock.elapsedRealtime();
                long before = cellular ? mobile : 0;
                try {
                    fetch(network, p, out);
                } catch (java.net.SocketTimeoutException | java.net.UnknownHostException
                        | java.net.SocketException | java.io.EOFException transportFailure) {
                    // Recover the unfinished suffix only. Changed versions and invalid ranges
                    // always fail closed, and Wi-Fi never spills onto the cellular network.
                    if (!cellular) throw transportFailure;
                    check();
                    long received = mobile - before;
                    wifiRescue = true;
                    if (received < p.length)
                        fetch(wifi, new FileRanges.Part(p.start + received, p.length - received), out);
                    return;
                }
                long duration = SystemClock.elapsedRealtime() - start;
                p = file.claim(cellular, FileRanges.nextSize(cellular, p.length, duration));
            }
        }
    }

    String download() throws Exception {
        if (!both) return transfer();
        CountDownLatch ready = new CountDownLatch(1);
        ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
            @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities caps) {
                if (!n.equals(wifi) && caps.hasCapability(NET_CAPABILITY_VALIDATED)
                        && caps.hasCapability(NET_CAPABILITY_NOT_ROAMING)
                        && caps.hasCapability(NET_CAPABILITY_NOT_SUSPENDED)
                        && ready.getCount() != 0) {
                    cell = n;
                    ready.countDown();
                }
            }
        };
        NetworkRequest request = new NetworkRequest.Builder().addTransportType(TRANSPORT_CELLULAR)
                .addCapability(NET_CAPABILITY_INTERNET).addCapability(NET_CAPABILITY_NOT_VPN)
                .build();
        check();
        manager.requestNetwork(request, callback);
        try {
            long until = SystemClock.elapsedRealtime() + 12000;
            while (!ready.await(200, TimeUnit.MILLISECONDS)) {
                check();
                if (SystemClock.elapsedRealtime() >= until)
                    throw new IOException("Mobile data unavailable. Check signal, data access and roaming.");
            }
            checkRoute(cell, true);
            return transfer();
        } finally {
            manager.unregisterNetworkCallback(callback);
        }
    }

    private String transfer() throws Exception {
        // Validate support via Wi-Fi before sending the URL or any request over mobile.
        fetch(wifi, new FileRanges.Part(0, 1), null);
        if (sample && file.size != 10 * MIB) throw new IOException("Sample size changed.");
        if (!file.fits(app.getCacheDir().getUsableSpace()))
            throw new IOException("Free more space for the download.");
        temp = File.createTempFile("dual-", ".part", app.getCacheDir());
        try {
            long start = SystemClock.elapsedRealtime();
            FileRanges.Part firstCell = cell == null ? null : file.claim(true, 128 * 1024);
            FileRanges.Part firstWifi = file.claim(false, MIB);
            FileRanges.Part secondWifi = file.claim(false, MIB);
            AtomicReference<Exception> failure = new AtomicReference<>();
            Thread other = new Thread(() -> {
                try { worker(cell, firstCell); }
                catch (Exception e) {
                    if (failure.compareAndSet(null, e)) stage = "Mobile data";
                    cancel();
                }
            }, "Mobile ranges");
            Thread parallel = new Thread(() -> {
                try { worker(wifi, secondWifi); }
                catch (Exception e) {
                    if (failure.compareAndSet(null, e)) stage = "Wi-Fi";
                    cancel();
                }
            }, "Wi-Fi ranges");
            if (cell != null) other.start();
            if (secondWifi != null) parallel.start();
            try { worker(wifi, firstWifi); }
            catch (Exception e) {
                if (failure.compareAndSet(null, e)) stage = "Wi-Fi";
                cancel();
            }
            if (cell != null) other.join();
            if (secondWifi != null) parallel.join();
            if (failure.get() != null) throw failure.get();
            stage = "File check";
            check();
            long elapsed = Math.max(1, SystemClock.elapsedRealtime() - start);
            if (wireless + mobile != file.size || temp.length() != file.size)
                throw new IOException("Incomplete file. Nothing saved.");
            String result;
            if (sample) {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                try (InputStream input = new FileInputStream(temp)) {
                    byte[] buf = new byte[65536];
                    for (int n; (n = input.read(buf)) != -1; ) md.update(buf, 0, n);
                }
                StringBuilder hex = new StringBuilder();
                for (byte b : md.digest()) hex.append(String.format(Locale.ROOT, "%02x", b & 255));
                result = "Sample SHA-256\n" + hex;
            } else {
                publish();
                result = "Saved to Downloads";
            }
            return String.format(Locale.ROOT, "%.2f Mbps  ·  %.2f s\n", file.size * .008 / elapsed,
                    elapsed / 1000.0) + breakdown(wireless, mobile)
                    + (wifiRescue ? "\nMobile stalled. Wi-Fi finished the file." : "") + "\n" + result;
        } finally { temp.delete(); }
    }

    static String breakdown(long wifi, long cell) {
        return String.format(Locale.ROOT, "Wi-Fi %.2f MiB  ·  Mobile %.2f MiB", wifi / (double)MIB, cell / (double)MIB);
    }

    private void publish() throws IOException {
        check();
        ContentResolver resolver = app.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, FileRanges.filename(url));
        values.put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream");
        values.put(MediaStore.Downloads.IS_PENDING, 1);
        Uri item = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (item == null) throw new IOException("Could not create download.");
        boolean saved = false;
        try {
            try (InputStream input = new FileInputStream(temp);
                 OutputStream out = resolver.openOutputStream(item)) {
                if (out == null) throw new IOException("Could not write download.");
                byte[] buf = new byte[65536];
                for (int n; (n = input.read(buf)) != -1; ) {
                    check();
                    out.write(buf, 0, n);
                }
            }
            check();
            values.clear();
            values.put(MediaStore.Downloads.IS_PENDING, 0);
            saved = resolver.update(item, values, null, null) == 1;
            if (!saved) throw new IOException("Could not finish download.");
        } finally {
            if (!saved) resolver.delete(item, null, null);
        }
    }
}
