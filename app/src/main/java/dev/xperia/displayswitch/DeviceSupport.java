// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.os.Build;
import android.os.Bundle;
import android.widget.LinearLayout;

/** Keep product scope separate from whether a particular permission is currently granted. */
public final class DeviceSupport extends Page {
    static boolean displaySupported() {
        return Profile.supported(Build.VERSION.SDK_INT,Build.MANUFACTURER,Build.MODEL,
                Build.DISPLAY,android.os.Process.myUid());
    }

    static void configureSonyServices(android.content.Context context) {
        // Android 12+ uses resource-qualified defaults. Never toggle a supported owner's services.
        if (Build.VERSION.SDK_INT!=30 || displaySupported()) return;
        android.content.pm.PackageManager pm=context.getPackageManager();
        for (Class<?> service:new Class<?>[]{DisplayTile.class,ShutterService.class}) {
            android.content.ComponentName name=new android.content.ComponentName(context,service);
            if (pm.getComponentEnabledSetting(name)!=android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
                pm.setComponentEnabledSetting(name,android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        android.content.pm.PackageManager.DONT_KILL_APP);
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        header("Device support",false);
        LinearLayout device=panel(null);
        device.addView(text(Build.MODEL,23,INK,true));
        note(device,"Android "+Build.VERSION.RELEASE+" · Blackline "+Updates.version(this),5);
        LinearLayout shared=group("General tools");
        row(shared,"Display","Read the current mode and open Android display settings.",null);
        row(shared,"Dashboard and audio","Read device status and audio outputs.",null);
        row(shared,"Private browser","Media support depends on the site and player.",null);
        row(shared,"Network check and Dual download","Dual download requires both connections and a compatible server.",null);

        LinearLayout limited=group("Device requirements");
        String deviceNote="Xperia 1 J8110 · Android 11\n55.2.A.4.332 · Owner profile";
        taggedRow(limited,0,"4K display switch",deviceNote,availability(displaySupported()),FeaturePolicy.XPERIA,null);
        taggedRow(limited,0,"Shutter Light",deviceNote,availability(Features.supportedLight()),FeaturePolicy.XPERIA,null);
        taggedRow(limited,0,"Shot Drop","Requires media access and permission to appear over other apps.",
                availability(FeaturePolicy.supportsShots(Build.VERSION.SDK_INT)),FeaturePolicy.SHOTS,null);
        note(page,"Support describes compatibility. Each shortcut has its own permissions.",14);
    }

    private String availability(boolean supported) {
        return supported ? "Supported" : "Unsupported";
    }
}
