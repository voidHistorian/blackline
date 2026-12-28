// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Foreground only. Check, download and request installation are separate actions. */
public final class Updates extends Page {
    private final UpdateClient client=new UpdateClient();
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private TextView status,detail;
    private Button primary;
    private UpdateRelease release;
    private byte[] verified;
    private volatile boolean disposed;
    private boolean busy;
    private static WeakReference<Updates> owner=new WeakReference<>(null);
    private int pending=-1;

    static String version(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName; }
        catch (PackageManager.NameNotFoundException ignored) { return "Unknown"; }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        header("App updates",false);
        LinearLayout box=panel(null);
        box.addView(tag("BLACKLINE"));
        TextView current=text(version(this),32,INK,false);
        current.setPadding(0,dp(14),0,0);
        box.addView(current);
        note(box,"Installed version",4);
        LinearLayout update=panel("Release status");
        status=text("",19,INK,true);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        update.addView(status);
        detail=note(update,"",8);
        primary=action(update,"",true,v -> {});
        note(page,"Checks run only on request. GitHub receives your IP address when you check or download.",18);
        show("Not checked","Check GitHub for a newer version of this edition.",
                "Check for updates",this::check);
    }

    private void show(String title,String copy,String action,Runnable task) {
        busy=task==null;
        status.setText(title);
        detail.setText(copy);
        primary.setVisibility(busy ? View.GONE : View.VISIBLE);
        primary.setText(action);
        primary.setOnClickListener(v -> { if (!busy && task!=null) task.run(); });
    }

    private void check() {
        show("Checking releases…","Contacting GitHub.",null,null);
        worker.execute(() -> {
            try {
                UpdateRelease result=client.latest();
                runOnUiThread(() -> {
                    if (disposed) return;
                    release=result;
                    if (result==null) {
                        show("No matching release","No Blackline package in recent releases.","Check again",this::check);
                    } else if (!UpdateRelease.newer(result.version,version(this))) {
                        show("No newer release","Latest published version · "+result.version,"Check again",this::check);
                    } else {
                        show("Update available",String.format(Locale.ROOT,"Version %s · %.1f MB",result.version,
                                result.size/1000000.0),"Download update",this::download);
                    }
                });
            } catch (Exception error) { fail("Check failed","Check the connection and try again. GitHub may limit requests."); }
        });
    }

    private void download() {
        show("Downloading "+release.version,"Checking package, version, checksum and signature.",null,null);
        worker.execute(() -> {
            try {
                byte[] data=client.fetch(getApplicationContext(),release);
                runOnUiThread(() -> {
                    if (disposed) return;
                    verified=data;
                    ready();
                });
            } catch (Exception error) { fail("Update unavailable","Download or verification failed. No changes made."); }
        });
    }

    private void ready() {
        boolean allowed=getPackageManager().canRequestPackageInstalls();
        if (allowed) {
            show("Verified · "+release.version,"Android will ask you to confirm the update.","Install update",this::install);
        } else {
            show("Verified · "+release.version,"Allow installs from Blackline in Android settings, then return here to confirm.",
                "Open install settings",() -> {
                    try {
                        startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:"+getPackageName())));
                    } catch (RuntimeException unavailable) { fail("Settings unavailable","Android blocked install access."); }
                });
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (verified!=null && !busy) ready();
    }

    private void fail(String title,String copy) {
        runOnUiThread(() -> {
            if (!disposed) {
                verified=null;
                pending=-1;
                show(title,copy,"Check again",this::check);
            }
        });
    }

    private void install() {
        if (!getPackageManager().canRequestPackageInstalls()) { ready(); return; }
        show("Preparing update…","Waiting for Android.",null,null);
        byte[] data=verified;
        verified=null;
        PackageInstaller installer=getPackageManager().getPackageInstaller();
        worker.execute(() -> {
            int id=-1;
            try {
                PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(
                        PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                params.setAppPackageName(getPackageName());
                params.setSize(data.length);
                if (Build.VERSION.SDK_INT>=31)
                    params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
                id=installer.createSession(params);
                try (PackageInstaller.Session session=installer.openSession(id);
                     OutputStream out=session.openWrite("base.apk",0,data.length)) {
                    out.write(data);
                    session.fsync(out);
                }
                int staged=id;
                runOnUiThread(() -> commit(installer,staged));
            } catch (Exception unavailable) {
                if (id>=0) abandon(installer,id);
                fail("Install failed","Could not prepare this update.");
            }
        });
    }

    private static void abandon(PackageInstaller installer,int id) {
        try { installer.abandonSession(id); } catch (RuntimeException ignored) {}
    }

    private void commit(PackageInstaller installer,int id) {
        if (disposed || !hasWindowFocus()) {
            abandon(installer,id);
            fail("Install paused","Keep this screen open while preparing the update.");
            return;
        }
        try (PackageInstaller.Session session=installer.openSession(id)) {
            pending=id;
            owner=new WeakReference<>(this);
            Intent callback=new Intent(this,Result.class);
            int flags=PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT>=31) flags|=PendingIntent.FLAG_MUTABLE;
            session.commit(PendingIntent.getBroadcast(this,id,callback,flags).getIntentSender());
        } catch (Exception unavailable) {
            abandon(installer,id);
            fail("Install failed","Android could not open the installer.");
        }
    }

    public static final class Result extends BroadcastReceiver {
        @Override public void onReceive(Context context,Intent intent) {
            Updates page=owner.get();
            int id=intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID,-1);
            if (page==null || page.disposed || id<0 || page.pending!=id) return;
            int result=intent.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
            if (result==PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent confirm=intent.getParcelableExtra(Intent.EXTRA_INTENT);
                if (confirm!=null && page.hasWindowFocus()) {
                    try { page.startActivity(confirm); return; } catch (RuntimeException ignored) {}
                }
                abandon(context.getPackageManager().getPackageInstaller(),id);
            }
            if (result==PackageInstaller.STATUS_SUCCESS) page.recreate();
            else page.fail("Update not installed","Android cancelled or could not complete the update.");
        }
    }

    @Override protected void onDestroy() {
        disposed=true;
        verified=null;
        client.cancel();
        worker.shutdownNow();
        super.onDestroy();
    }
}
