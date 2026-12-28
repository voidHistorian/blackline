// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.URL;
import java.net.SocketTimeoutException;
import javax.net.ssl.HttpsURLConnection;

/** All network I/O starts with an explicit tap. No service or saved history. */
public final class NetworkCheck extends Page {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private ConnectivityManager manager;
    private TextView route, strength, headline, detail, comparison;
    private LinearLayout previous;
    private Button action;
    private DownloadSample last;
    private Trial running;
    private Network displayed;
    private boolean waiting = true;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        manager = getSystemService(ConnectivityManager.class);
        header("Network check", false);
        LinearLayout link = panel(null);
        link.addView(route = text("", 18, INK, true));
        route.setCompoundDrawablePadding(dp(10));
        route.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        strength = note(link, "", 6);
        LinearLayout test = panel("Download");
        test.addView(headline = text("Ready", 32, INK, false));
        headline.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        detail = note(test, "Compare two spots using the same connection.", 6);
        note(test, "Cloudflare sees your IP. Each test uses up to 2 MB plus overhead. Data charges may apply.", 14);
        action = action(test, "Test speed", true, v -> {
            if (running == null) startTest();
            else cancel("Test stopped");
        });
        previous = panel(null);
        previous.addView(text("Previous test", 16, INK, true));
        previous.setVisibility(View.GONE);
        comparison = note(previous, "", 6);
        note(page, "Try a window, then your usual spot. Repeat in reverse order. "
                + "The result includes connection setup and can vary between runs.", 16)
                .setPadding(dp(8),dp(16),dp(8),0);
    }

    @Override protected void onResume() {
        super.onResume();
        ui.post(refresh);
    }

    @Override protected void onPause() {
        ui.removeCallbacks(refresh);
        cancel("Test stopped");
        super.onPause();
    }

    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            if (running != null && !running.network.equals(current())) cancel("Connection changed");
            showConnection();
            ui.postDelayed(this, 2000);
        }
    };

    private Network current() {
        try { return manager == null ? null : manager.getActiveNetwork(); }
        catch (RuntimeException unavailable) { return null; }
    }

    private static String lte(Snapshot s) {
        if (!"Mobile data".equals(s.transport)) return "";
        if (!s.lte.endsWith("dBm")) return "Last LTE signal unavailable";
        return "LTE  " + s.lte + (s.quality == Readings.MISSING ? "" : "  ·  " + s.quality + " dB RSRQ");
    }

    private Snapshot showConnection() {
        displayed = current();
        Snapshot s = new Snapshot(this);
        boolean online = displayed != null && "Validated".equals(s.validation);
        route.setCompoundDrawablesRelativeWithIntrinsicBounds(
                "Wi-Fi".equals(s.transport) ? R.drawable.ic_wifi : R.drawable.ic_network,0,0,0);
        route.setText(displayed == null ? "Offline" : s.transport + "  ·  " + s.validation);
        if (running == null) {
            action.setEnabled(online);
            action.setAlpha(online ? 1f : .5f);
            if (waiting) {
                headline.setText(online ? "Ready" : "Waiting for internet");
                detail.setText(online ? "Compare two spots using the same connection."
                        : "Connect to Wi-Fi or mobile data to run a speed test.");
            }
        }
        String signal = lte(s);
        strength.setVisibility(signal.isEmpty() ? View.GONE : View.VISIBLE);
        strength.setText(signal + "  ·  Last reported");
        return s;
    }

    private void startTest() {
        Network shown = displayed;
        Snapshot s = showConnection();
        if (displayed == null || !displayed.equals(shown) || !displayed.equals(current())
                || !"Validated".equals(s.validation)) {
            message("Check connection", "Use a validated connection, then tap Test speed again.");
            return;
        }
        waiting=false;
        Trial trial = new Trial(displayed, s.transport, lte(s));
        running = trial;
        message("Connecting…", "Testing " + s.transport);
        action.setText("Cancel");
        ui.postDelayed(trial.deadline, 45000);
        new Thread(trial, "Blackline download").start();
    }

    private void message(String title, String subtitle) {
        headline.setText(title);
        detail.setText(subtitle);
        if (last != null) {
            previous.setVisibility(View.VISIBLE);
            comparison.setText(last.speed() + "  ·  " + last.summary());
        }
    }

    private void cancel(String reason) {
        Trial trial = running;
        if (trial == null) return;
        trial.cancelled = true;
        HttpsURLConnection connection = trial.connection;
        if (connection != null) new Thread(connection::disconnect, "Cancel download").start();
        finishTest(trial, null, reason);
    }

    private void finishTest(Trial trial, DownloadSample sample, String error) {
        if (running != trial) return;
        ui.removeCallbacks(trial.deadline);
        running = null;
        action.setText("Test speed");
        if (sample == null || !trial.network.equals(current())) {
            message(sample == null ? error : "Connection changed", "No speed recorded. Try again when the connection is stable.");
            return;
        }
        String delta = last == null ? "" : "\n" + sample.compare(last);
        message(sample.speed(), sample.summary() + delta);
        last = sample;
    }

    private final class Trial implements Runnable {
        final Network network;
        final String transport, signal;
        final Runnable deadline = () -> { if (running == this) cancel("Timed out"); };
        volatile boolean cancelled;
        volatile HttpsURLConnection connection;

        Trial(Network network, String transport, String signal) {
            this.network = network;
            this.transport = transport;
            this.signal = signal;
        }

        @Override public void run() {
            if (cancelled) return;
            try {
                URL target = new URL("https://speed.cloudflare.com/__down?bytes=" + DownloadSample.BYTES);
                HttpsURLConnection c = (HttpsURLConnection)network.openConnection(target);
                connection = c;
                c.setInstanceFollowRedirects(false);
                c.setUseCaches(false);
                c.setConnectTimeout(10000);
                c.setReadTimeout(12000);
                c.setRequestProperty("Accept-Encoding", "identity");
                c.setRequestProperty("Connection", "close");
                c.setRequestProperty("User-Agent", "Blackline");
                if (cancelled || !network.equals(current())) throw new InterruptedIOException();
                long start = SystemClock.elapsedRealtime();
                DownloadSample.verify(c.getResponseCode(), c.getContentLengthLong(), c.getContentType(),
                        c.getContentEncoding());
                try (InputStream input = c.getInputStream()) {
                    DownloadSample.read(input, this::progress);
                }
                long ms = Math.max(1, SystemClock.elapsedRealtime() - start);
                DownloadSample sample = new DownloadSample(transport, signal, ms);
                ui.post(() -> finishTest(this, sample, null));
            } catch (SocketTimeoutException timeout) {
                ui.post(() -> finishTest(this, null, "Timed out"));
            } catch (IOException | RuntimeException unavailable) {
                ui.post(() -> finishTest(this, null, "Test incomplete"));
            } finally {
                if (connection != null) connection.disconnect();
            }
        }

        private int bucket;
        private void progress(int bytes) {
            if (cancelled) throw new java.util.concurrent.CancellationException();
            int step = bytes * 10 / DownloadSample.BYTES;
            if (step <= bucket) return;
            bucket = step;
            ui.post(() -> { if (running == this) headline.setText((step * 10) + "%"); });
        }
    }
}
