// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.app.KeyguardManager;
import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.ContentUris;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.MediaStore;
import android.provider.Settings;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Group bursts of images into one job. After a thumbnail closes, return
 * immediately to the scheduled watch to avoid delayed background callbacks.
 */
public final class ShotJob extends JobService {
    private static final long FRESH_SECONDS = 30, LINGER = 15_000;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService reader = Executors.newSingleThreadExecutor();
    private final Runnable leave = this::leave;
    private final Runnable look = this::look;
    private final ContentObserver changes = new ContentObserver(main) {
        @Override public void onChange(boolean self) { changed(); }
    };
    private JobParameters held;
    private Bubble bubble;
    private Shot waiting;
    private boolean listening;

    @Override public boolean onStartJob(JobParameters params) {
        if (params.getJobId() == Watch.REPAIR) { Watch.apply(this); return false; }
        if (!Watch.on(this)) {
            Watch.apply(this);
            return false;
        }
        JobParameters previous = held;
        held = params;
        if (previous != null) jobFinished(previous, false);
        if (!listening) {
            getContentResolver().registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, changes);
            listening = true;
        }
        changed();
        return true;
    }

    private void changed() {
        if (held == null) return;
        main.removeCallbacks(look);
        main.postDelayed(look, 100);
        stay();
    }

    private void stay() {
        main.removeCallbacks(leave);
        main.postDelayed(leave, LINGER);
    }

    private void look() {
        if (held == null) return;
        if (!Watch.on(this)) {
            Watch.apply(this);
            return;
        }
        JobParameters current = held;
        Uri showing = bubble == null ? null : bubble.uri;
        reader.execute(() -> {
            Shot shot = null;
            boolean gone = false;
            try {
                if (!Watch.on(this)) return;
                shot = latest();
                if (shot == null && showing != null) gone = !exists(showing);
            } catch (Exception ignored) {
                // The screenshot may disappear or access may change while reading.
            }
            final Shot found = shot;
            final boolean remove = gone;
            main.post(() -> {
                if (held != current || !Watch.on(this)) return;
                if (found != null) show(found);
                else if (remove && bubble != null && bubble.uri.equals(showing)) bubble.close();
            });
        });
    }

    /** Nothing new for a while. Hand the watch back to Android, unless a thumbnail is still up. */
    private void leave() {
        if (held == null || bubble != null) return;
        JobParameters done = held;
        held = null;
        Watch.schedule(this, Watch.other(done.getJobId()));
        stopListening();
        jobFinished(done, false);
    }

    private void stopListening() {
        main.removeCallbacks(leave);
        main.removeCallbacks(look);
        waiting = null;
        if (listening) getContentResolver().unregisterContentObserver(changes);
        listening = false;
    }

    @Override public boolean onStopJob(JobParameters params) {
        if (held != null && held.getJobId() == params.getJobId()) {
            held = null;
            stopListening();
            if (bubble != null) bubble.close();
            if (Watch.on(this)) Watch.schedule(this, Watch.other(params.getJobId()));
        }
        return false;
    }

    @Override public void onDestroy() {
        held = null;
        stopListening();
        if (bubble != null) bubble.close();
        reader.shutdown();
        super.onDestroy();
    }

    private void show(Shot shot) {
        if (!Watch.on(this)) return;
        // A drag keeps its own picture. Show this one when the drag ends.
        if (bubble != null && bubble.dragging()) { waiting = shot; return; }
        if (shot.id <= Watch.prefs(this).getLong("last", 0)) return;
        Watch.prefs(this).edit().putLong("last", shot.id).apply();
        if (!Settings.canDrawOverlays(this)
            || !getSystemService(PowerManager.class).isInteractive()
            || getSystemService(KeyguardManager.class).isKeyguardLocked()) return;
        if (bubble != null) bubble.close(false);
        Bubble next = new Bubble(this, shot.uri, shot.picture);
        bubble = next;
        next.onClosed = () -> {
            if (bubble != next) return;
            bubble = null;
            // A background observer can be delayed after the overlay closes.
            if (!showWaiting() && held != null) leave();
        };
        next.onDragOver = this::showWaiting;
        if (!next.open()) next.close();
    }

    private boolean showWaiting() {
        Shot shot = waiting;
        waiting = null;
        if (shot == null || held == null) return false;
        show(shot);
        return bubble != null;
    }

    @Override public void onConfigurationChanged(Configuration now) {
        super.onConfigurationChanged(now);
        if (bubble != null) bubble.reposition();
    }

    private Shot latest() throws Exception {
        SharedPreferences prefs = Watch.prefs(this);
        // Ids restart if Android rebuilds its media database.
        String version = MediaStore.getVersion(this);
        if (!version.equals(prefs.getString("version", "")))
            prefs.edit().putString("version", version).putLong("last", 0).apply();
        long since = Math.max(prefs.getLong("since",0),
                System.currentTimeMillis() / 1000 - FRESH_SECONDS);
        try (Cursor c = getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            new String[]{MediaStore.Images.Media._ID},
            MediaStore.Images.Media.RELATIVE_PATH + " LIKE '%Screenshots/%' AND "
                + MediaStore.Images.Media._ID + ">? AND " + MediaStore.Images.Media.DATE_ADDED + ">=? AND "
                + MediaStore.Images.Media.DATE_MODIFIED + ">=?",
            new String[]{Long.toString(prefs.getLong("last", 0)), Long.toString(since),
                Long.toString(since)},
            MediaStore.Images.Media._ID + " DESC")) {
            if (c == null || !c.moveToFirst()) return null;
            Shot shot = new Shot();
            shot.id = c.getLong(0);
            shot.uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, shot.id);
            int target = Math.round(Bubble.WIDTH * getResources().getDisplayMetrics().density);
            Bitmap full = ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(), shot.uri),
                (decoder, info, source) -> {
                    // The drag picture is drawn in software, which cannot use a hardware bitmap.
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    decoder.setTargetSampleSize(Math.max(1,
                        Math.min(info.getSize().getWidth(), info.getSize().getHeight()) / target));
                });
            // Keep the top of a tall screenshot, where its title is.
            int height = Math.min(full.getHeight(), full.getWidth() * Bubble.HEIGHT / Bubble.WIDTH);
            shot.picture = Bitmap.createBitmap(full, 0, 0, full.getWidth(), height);
            return shot;
        }
    }

    private boolean exists(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[]{MediaStore.Images.Media._ID}, null, null, null)) {
            return c != null && c.getCount() > 0;
        }
    }

    private static final class Shot { long id; Uri uri; Bitmap picture; }
}
