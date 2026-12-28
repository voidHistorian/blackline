// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ResultReceiver;
import android.webkit.WebView;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;

/** Only the private activity runs in :browser. A session never opens a previous profile. */
final class BrowserSession {
    private static final String PROFILE = "blprivate_";
    // Keep a strong reference until the remote browser dies, even if the launcher is collected.
    private static final java.util.Set<IBinder> watched = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final Binder lifetime = new Binder();
    private final String suffix = PROFILE + UUID.randomUUID().toString().replace("-", "");

    static void open(Activity from) {
        Intent intent = new Intent(from, PrivateBrowser.class);
        intent.putExtra("cleanup", observer(from.getApplicationContext()));
        from.startActivity(intent);
    }

    private static ResultReceiver observer(Context app) {
        return new ResultReceiver(null) {
            @Override protected void onReceiveResult(int code, Bundle data) {
                IBinder token = data.getBinder("lifetime");
                String suffix = data.getString("suffix", "");
                if (token == null || !suffix.matches(PROFILE + "[a-f0-9]{32}")) return;
                if (!watched.add(token)) return;
                IBinder.DeathRecipient cleanup = () -> {
                    watched.remove(token);
                    // WebView can recreate storage files during shutdown. Wait for its final writes
                    // and retry only this dead process's unique profile, never the current session.
                    new Thread(() -> {
                        remove(app, suffix);
                        android.os.SystemClock.sleep(450);
                        remove(app, suffix);
                        android.os.SystemClock.sleep(1200);
                        remove(app, suffix);
                    }, "Clear closed browser profile").start();
                };
                try { token.linkToDeath(cleanup, 0); }
                catch (RemoteException alreadyClosed) { cleanup.binderDied(); }
            }
        };
    }

    void begin(Activity owner) {
        if (!android.app.Application.getProcessName().equals(owner.getPackageName() + ":browser"))
            throw new IllegalStateException();
        WebView.setDataDirectorySuffix(suffix);
        ResultReceiver cleanup = owner.getIntent().getParcelableExtra("cleanup");
        if (cleanup != null) {
            Bundle data = new Bundle();
            data.putBinder("lifetime", lifetime);
            data.putString("suffix", suffix);
            cleanup.send(0, data);
        }
        // Also handle a prior abrupt exit that killed both processes.
        Context app = owner.getApplicationContext();
        new Thread(() -> {
            sweep(app.getDataDir(), "app_webview_");
            sweep(app.getCacheDir(), "webview_");
        }, "Clear stale browser profiles").start();
    }

    private void sweep(File base, String prefix) {
        File[] old = base.listFiles();
        if (old == null) return;
        for (File child : old) {
            String name = child.getName();
            if (name.matches(prefix + PROFILE + "[a-f0-9]{32}") && !name.equals(prefix + suffix))
                removeTree(child);
        }
    }

    private static void remove(Context app, String suffix) {
        removeTree(new File(app.getDataDir(), "app_webview_" + suffix));
        removeTree(new File(app.getCacheDir(), "webview_" + suffix));
    }

    private static void removeTree(File file) {
        try {
            if (!Files.isSymbolicLink(file.toPath()) && file.isDirectory()) {
                File[] children = file.listFiles();
                if (children != null) for (File item : children) removeTree(item);
            }
            Files.deleteIfExists(file.toPath());
        } catch (IOException | SecurityException ignored) { /* Retry on the next launch. */ }
    }

    void end(Context app) {
        // If the parent was evicted there may no longer be an observer.
        remove(app, suffix);
        if (android.app.Application.getProcessName().equals(app.getPackageName() + ":browser"))
            android.os.Process.killProcess(android.os.Process.myPid());
    }
}
