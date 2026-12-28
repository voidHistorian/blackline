// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.Manifest;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.MediaStore;
import android.provider.Settings;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Shot Drop is opt-in. No jobs or enabled boot receiver when off. */
final class Watch {
    private static final int A = 101, B = 102;
    static final int REPAIR = 103;
    private static final ThreadPoolExecutor componentWrites = new ThreadPoolExecutor(
            0,1,5,TimeUnit.SECONDS,new LinkedBlockingQueue<>());

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("shot", Context.MODE_PRIVATE);
    }

    static boolean storage(Context c) {
        return c.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
            == PackageManager.PERMISSION_GRANTED;
    }

    static boolean requested(Context c) {
        return prefs(c).getBoolean("on",false);
    }

    static boolean on(Context c) {
        boolean enabled = requested(c);
        return enabled && FeaturePolicy.watch(Build.VERSION.SDK_INT,enabled,
                storage(c),Settings.canDrawOverlays(c));
    }

    static void reconcile(Context c) {
        // A force stop can remove the jobs without clearing the user's choice.
        if (requested(c)) apply(c);
    }

    static void set(Context c, boolean enable) {
        SharedPreferences.Editor edit = prefs(c).edit().putBoolean("on",enable);
        if (enable) edit.putLong("since", System.currentTimeMillis()/1000);
        edit.apply();
        apply(c);
    }

    private static void syncReceiver(Context c) {
        Context app = c.getApplicationContext();
        // Serialize changes and flush the component state before a possible reboot.
        // SYNCHRONOUS can write to disk, so do this off the UI thread.
        componentWrites.execute(() -> {
            ComponentName name = new ComponentName(app, StartReceiver.class);
            PackageManager pm = app.getPackageManager();
            int state = on(app) ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                                : PackageManager.COMPONENT_ENABLED_STATE_DEFAULT;
            if (pm.getComponentEnabledSetting(name) != state)
                pm.setComponentEnabledSetting(name,state,
                        PackageManager.DONT_KILL_APP | PackageManager.SYNCHRONOUS);
        });
    }

    static void apply(Context c) {
        JobScheduler jobs = c.getSystemService(JobScheduler.class);
        if (!on(c)) {
            prefs(c).edit().putBoolean("on",false).apply();
            syncReceiver(c);
            jobs.cancel(A);
            jobs.cancel(B);
            jobs.cancel(REPAIR);
            return;
        }
        syncReceiver(c);
        if (jobs.getPendingJob(A) == null && jobs.getPendingJob(B) == null) schedule(c,A);
        if (jobs.getPendingJob(REPAIR) == null) jobs.schedule(
            new JobInfo.Builder(REPAIR,new ComponentName(c,ShotJob.class))
                .setPeriodic(12 * 3_600_000L).build());
    }

    static int other(int id) { return id == A ? B : A; }

    static void schedule(Context c, int id) {
        if (!on(c)) return;
        c.getSystemService(JobScheduler.class).schedule(
            new JobInfo.Builder(id,new ComponentName(c,ShotJob.class))
                .addTriggerContentUri(new JobInfo.TriggerContentUri(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS))
                .setTriggerContentUpdateDelay(0).setTriggerContentMaxDelay(1000).build());
    }
}
