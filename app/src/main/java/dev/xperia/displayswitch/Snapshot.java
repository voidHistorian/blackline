// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.StatFs;
import android.telephony.CellSignalStrengthLte;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import static dev.xperia.displayswitch.Readings.MISSING;
import static dev.xperia.displayswitch.Readings.UNKNOWN;

/** One synchronous read. Each panel can be unavailable independently. */
final class Snapshot {
    int percent = MISSING;
    String charging = UNKNOWN;
    String temperature = Readings.temperature(MISSING);
    Readings.Space storage = new Readings.Space(-1, -1);
    Readings.Space ram = new Readings.Space(-1, -1);
    String transport = "Network";
    String validation = UNKNOWN;
    String lte = UNKNOWN;
    int quality = MISSING;

    Snapshot(Context context) {
        try {
            // A null receiver reads the sticky battery intent without subscribing.
            Intent battery = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null && battery.getBooleanExtra(BatteryManager.EXTRA_PRESENT, true)) {
                percent = Readings.percent(battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
                        battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1));
                int plug = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1);
                charging = Readings.charging(battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1), plug);
                String source = Readings.power(plug);
                if (!source.isEmpty()) charging += "  ·  " + source;
                temperature = Readings.temperature(battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, MISSING));
            }
        } catch (RuntimeException unavailable) { /* Keep unknown fields. */ }
        try {
            StatFs data = new StatFs(Environment.getDataDirectory().getPath());
            storage = new Readings.Space(data.getTotalBytes(), data.getAvailableBytes());
        } catch (RuntimeException unavailable) { /* Volume unavailable. */ }
        try {
            ActivityManager manager = context.getSystemService(ActivityManager.class);
            if (manager != null) {
                ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
                manager.getMemoryInfo(memory);
                ram = new Readings.Space(memory.totalMem, memory.availMem);
            }
        } catch (RuntimeException unavailable) { /* System memory unavailable. */ }
        try {
            ConnectivityManager manager = context.getSystemService(ConnectivityManager.class);
            if (manager != null) readNetwork(manager);
        } catch (RuntimeException unavailable) { /* Keep distinct from offline. */ }
        try {
            TelephonyManager phone = context.getSystemService(TelephonyManager.class);
            if (phone != null) lte = readSignal(phone);
        } catch (RuntimeException unavailable) { /* No extra permissions or radio queries. */ }
    }

    private void readNetwork(ConnectivityManager manager) {
        Network active = manager.getActiveNetwork();
        if (active == null) {
            validation = "Offline";
            return;
        }
        NetworkCapabilities caps = manager.getNetworkCapabilities(active);
        if (caps == null) return;
        transport = Readings.transport(caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
        validation = Readings.validation(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL));
    }

    private String readSignal(TelephonyManager phone) {
        int sim = phone.getSimState();
        int best = MISSING;
        if (sim == TelephonyManager.SIM_STATE_READY) {
            SignalStrength last = phone.getSignalStrength();
            if (last != null) {
                for (CellSignalStrengthLte cell : last.getCellSignalStrengths(CellSignalStrengthLte.class)) {
                    int stronger = Readings.strongestLte(best, cell.getRsrp());
                    if (stronger != best) {
                        best = stronger;
                        int q = cell.getRsrq();
                        quality = q == Integer.MAX_VALUE ? MISSING : q;
                    }
                }
            }
        }
        return Readings.signal(sim, best);
    }
}
