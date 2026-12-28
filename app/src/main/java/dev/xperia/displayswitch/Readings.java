// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.os.BatteryManager;
import android.telephony.TelephonyManager;
import java.text.NumberFormat;

/** Formatting and missing-data rules. Inputs are single readings from Android. */
final class Readings {
    static final String UNKNOWN = "Unavailable";
    static final int MISSING = Integer.MIN_VALUE;

    static int percent(int level, int scale) {
        if (level < 0 || scale <= 0 || level > scale) return MISSING;
        return (int) Math.round(100.0 * level / scale);
    }

    static String batteryLevel(int percent) {
        return percent == MISSING ? "—" : NumberFormat.getPercentInstance().format(percent / 100.0);
    }

    static String charging(int status, int plug) {
        switch (status) {
            case BatteryManager.BATTERY_STATUS_FULL: return "Full";
            case BatteryManager.BATTERY_STATUS_CHARGING: return "Charging";
            case BatteryManager.BATTERY_STATUS_DISCHARGING: return "Discharging";
            case BatteryManager.BATTERY_STATUS_NOT_CHARGING: return "Not charging";
            default: return plug == 0 ? "Unplugged" : UNKNOWN;
        }
    }

    static String power(int plug) {
        switch (plug) {
            case BatteryManager.BATTERY_PLUGGED_USB: return "USB";
            case BatteryManager.BATTERY_PLUGGED_AC: return "AC";
            case BatteryManager.BATTERY_PLUGGED_WIRELESS: return "Wireless";
            default: return plug > 0 ? "Plugged in" : "";
        }
    }

    static String temperature(int tenths) {
        return tenths == MISSING ? "— °C" : decimal(tenths / 10.0, 1) + " °C";
    }

    private static String decimal(double value, int places) {
        NumberFormat n = NumberFormat.getNumberInstance();
        n.setMinimumFractionDigits(places);
        n.setMaximumFractionDigits(places);
        return n.format(value);
    }

    static String size(long bytes) {
        if (bytes < 0) return UNKNOWN;
        if (bytes > 0 && bytes < 10_000_000L) return "<" + decimal(.01, 2) + " GB";
        return decimal(bytes / 1_000_000_000.0, 2) + " GB";
    }

    static final class Space {
        final long total, available, used;
        final float fractionUsed;

        Space(long capacity, long free) {
            boolean valid = capacity > 0 && free >= 0 && free <= capacity;
            total = valid ? capacity : -1;
            available = valid ? free : -1;
            used = valid ? capacity - free : -1;
            fractionUsed = valid ? used / (float) total : 0;
        }
    }

    static String transport(boolean vpn, boolean wifi, boolean mobile, boolean ethernet) {
        if (vpn) return "VPN";
        if (wifi) return "Wi-Fi";
        if (mobile) return "Mobile data";
        if (ethernet) return "Ethernet";
        return "Network";
    }

    static String validation(boolean validated, boolean portal) {
        if (portal) return "Sign-in required";
        return validated ? "Validated" : "Not validated";
    }

    static int strongestLte(int previous, int rsrp) {
        if (rsrp < -140 || rsrp > -43) return previous;
        return Math.max(previous, rsrp);
    }

    static String signal(int sim, int rsrp) {
        switch (sim) {
            case TelephonyManager.SIM_STATE_ABSENT: return "No SIM";
            case TelephonyManager.SIM_STATE_PIN_REQUIRED:
            case TelephonyManager.SIM_STATE_PUK_REQUIRED:
            case TelephonyManager.SIM_STATE_NETWORK_LOCKED: return "SIM locked";
            case TelephonyManager.SIM_STATE_CARD_IO_ERROR: return "SIM error";
            case TelephonyManager.SIM_STATE_NOT_READY: return "SIM not ready";
            case TelephonyManager.SIM_STATE_READY:
                if (strongestLte(MISSING, rsrp) != MISSING) {
                    return NumberFormat.getIntegerInstance().format(rsrp) + " dBm";
                }
                return UNKNOWN;
            default: return UNKNOWN;
        }
    }

    private Readings() {}
}
