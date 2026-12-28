// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.Manifest;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.widget.LinearLayout;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;
import android.widget.Switch;
import android.widget.Toast;

/** Permission requests only follow an explicit action on the corresponding page. */
public final class Features extends Page {
    static final String SHOT = "shot", LIGHT = "light";
    private static final String OTHER_SHOT = "dev.xperia.shotdrop";
    private static final String OTHER_LIGHT = "dev.xperia.shutterlight";

    static void open(Context c, String feature) {
        c.startActivity(new Intent(c,Features.class).putExtra("feature",feature));
    }

    static boolean supportedLight() {
        return Profile.supported(Build.VERSION.SDK_INT,Build.MANUFACTURER,
            Build.MODEL,Build.DISPLAY,android.os.Process.myUid());
    }

    static boolean standaloneLight(Context c) {
        AccessibilityManager manager = c.getSystemService(AccessibilityManager.class);
        for (AccessibilityServiceInfo info : manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (OTHER_LIGHT.equals(info.getResolveInfo().serviceInfo.packageName)) return true;
        }
        return false;
    }

    static String lightStatus(Context c) {
        if (!supportedLight()) return "Unsupported";
        if (standaloneLight(c)) return "Standalone active";
        return ShutterService.running() ? "On" : "Off";
    }

    static String shotStatus(Context c) {
        if (!FeaturePolicy.supportsShots(Build.VERSION.SDK_INT)) return "Unsupported";
        if (!Watch.requested(c)) return "Off";
        return Watch.on(c) ? "On" : "Access needed";
    }

    @Override protected void onResume() {
        super.onResume();
        Watch.reconcile(this);
        render();
    }

    private void render() {
        page.removeAllViews();
        boolean light = LIGHT.equals(getIntent().getStringExtra("feature"));
        header(light ? "Shutter Light" : "Shot Drop",false);
        page.addView(tag(light ? FeaturePolicy.XPERIA : FeaturePolicy.SHOTS));
        if (light) showLight(); else showShots();
    }

    private void settings(LinearLayout box, String label, String action, boolean specific, boolean primary) {
        action(box,label,primary,v -> {
            Intent intent = new Intent(action);
            if (specific) intent.setData(Uri.parse("package:"+getPackageName()));
            launch(intent);
        });
    }

    private void launch(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            Toast.makeText(this,"Open Android Settings manually",Toast.LENGTH_SHORT).show();
        }
    }

    private void showLight() {
        LinearLayout about=panel("Camera button");
        about.addView(text("Double-click for flashlight",17,INK,true),-1,-2);
        note(about,"With Camera closed, press the camera button fully twice to toggle the flashlight. Two clicks can also turn it on in a pocket.",4);
        LinearLayout access=panel("Accessibility");
        if (!supportedLight()) {
            access.addView(text("Unsupported camera key",17,INK,true),-1,-2);
            note(access,"This shortcut is limited to the tested Sony J8110 Android 11 build and owner profile.",4);
            return;
        }
        access.addView(text(lightStatus(this),17,INK,true),-1,-2);
        if (standaloneLight(this)) {
            note(access,"Turn off the standalone Shutter Light service first. Only one shortcut should handle the camera button.",4);
        }
        note(access,"Android sends hardware key events to the Accessibility service. It checks only the full camera press, saves no keys and passes all presses through. It cannot read screen contents or perform gestures.",8);
        note(access,"Use the switch for "+getString(R.string.shutter_label)+" in Accessibility to turn it on or off. No camera, storage or display setup is needed.",12);
        settings(access,"Open Accessibility",Settings.ACTION_ACCESSIBILITY_SETTINGS,false,true);
    }

    private void showShots() {
        LinearLayout shots=panel("Screenshots");
        if (!FeaturePolicy.supportsShots(Build.VERSION.SDK_INT)) {
            shots.addView(text("Android 11 or 12 required",17,INK,true),-1,-2);
            note(shots,"This version does not request photo access on later Android versions.",4);
            return;
        }
        boolean storage = Watch.storage(this), overlay = Settings.canDrawOverlays(this);
        boolean selected = Watch.requested(this);
        Intent standalone = getPackageManager().getLaunchIntentForPackage(OTHER_SHOT);
        Switch toggle = new Switch(this);
        toggle.setText("Show screenshot thumbnails");
        toggle.setTextColor(selected || (storage && overlay) ? INK : SUB);
        toggle.setTextSize(16);
        toggle.setMinHeight(dp(54));
        toggle.setSwitchPadding(dp(10));
        toggle.setChecked(selected);
        toggle.setEnabled(selected || (storage && overlay));
        shots.addView(toggle,-1,-2);
        note(shots,"Hold a new thumbnail to drag it into an app. Tap to share or swipe left to dismiss. Screenshots stay saved.",0);
        toggle.setOnClickListener(v -> {
            toggle.setChecked(selected);
            if (selected) setShot(false);
            else if (standalone == null) setShot(true);
            else new AlertDialog.Builder(this).setTitle("Using standalone Shot Drop?")
                .setMessage("Turn its thumbnail switch off first to avoid two overlays. Blackline cannot read the other app’s switch.")
                .setNegativeButton("Cancel",null)
                .setNeutralButton("Open app",(d,w) -> launch(standalone))
                .setPositiveButton("It’s off, enable here",(d,w) -> setShot(true)).show();
        });
        if (!selected) {
            String step = storage && overlay ? "Ready. Turn on the switch to show thumbnails for new screenshots."
                : "Allow the missing access below, then turn on the switch. Granting access alone won’t start Shot Drop.";
            note(shots,step,12);
        }
        if (standalone != null)
            action(shots,"Open standalone Shot Drop",false,v -> launch(standalone));

        LinearLayout files=panel("Files and media");
        files.addView(text(storage ? "Allowed" : "Needed",17,INK,true),-1,-2);
        note(files,"Android grants read access beyond screenshots. Shot Drop looks for recent images in screenshot folders. Only an app you drop or share with receives the selected image.",4);
        if (!storage) action(files,"Allow media access",true,v ->
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},1));
        settings(files,"Manage app permissions",Settings.ACTION_APPLICATION_DETAILS_SETTINGS,true,false);

        LinearLayout overlays=panel("Display over other apps");
        overlays.addView(text(overlay ? "Allowed" : "Needed",17,INK,true),-1,-2);
        note(overlays,"The floating thumbnail appears above other apps. Select Blackline on the next screen.",4);
        settings(overlays,"Manage overlay access",Settings.ACTION_MANAGE_OVERLAY_PERMISSION,true,storage && !overlay);

        LinearLayout background=panel("While enabled");
        note(background,"Android watches for new images and restores the watch after restart. Turning this off stops the jobs. Android retains permissions until you revoke them using the links above.",0);
        if (selected) {
            note(background,"If thumbnails arrive late, you can also review battery optimization. An exemption applies to all of Blackline and may affect standby.",12);
            settings(background,"Review battery optimization",Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,false,false);
        }
    }

    private void setShot(boolean enable) {
        Watch.set(this,enable);
        render();
    }

    @Override public void onRequestPermissionsResult(int request,String[] names,int[] grants) {
        super.onRequestPermissionsResult(request,names,grants);
        if (request == 1) render();
    }
}
