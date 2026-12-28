// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import java.util.Locale;
import static dev.xperia.displayswitch.Readings.*;
import static android.os.BatteryManager.*;
import static android.telephony.TelephonyManager.*;

public final class ReadingsTest {
    static int checks;

    private static void expect(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError("Expected " + expected + ", saw " + actual);
        checks++;
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.US);
        expect(MISSING, percent(-1, 100));
        expect(MISSING, percent(1, 0));
        expect(MISSING, percent(110, 100));
        expect(0, percent(0, 100));
        expect(33, percent(1, 3));
        expect(100, percent(Integer.MAX_VALUE, Integer.MAX_VALUE));
        expect("—", batteryLevel(MISSING));
        expect("98%", batteryLevel(98));
        expect("Full", charging(BATTERY_STATUS_FULL, 1));
        expect("Not charging", charging(BATTERY_STATUS_NOT_CHARGING, 2));
        expect("Charging", charging(BATTERY_STATUS_CHARGING, 2));
        expect("Discharging", charging(BATTERY_STATUS_DISCHARGING, 0));
        expect("Unplugged", charging(-1, 0));
        expect(UNKNOWN, charging(-1, -1));
        expect("", power(0));
        expect("USB", power(BATTERY_PLUGGED_USB));
        expect("AC", power(BATTERY_PLUGGED_AC));
        expect("Wireless", power(BATTERY_PLUGGED_WIRELESS));
        expect("— °C", temperature(MISSING));
        expect("0.0 °C", temperature(0));
        expect("-1.2 °C", temperature(-12));
        expect("32.7 °C", temperature(327));

        Space volume = new Space(50_000_000_000L, 31_280_000_000L);
        expect("31.28 GB", size(volume.available));
        expect("18.72 GB", size(volume.used));
        expect("50.00 GB", size(volume.total));
        expect(0.5f, new Space(100, 50).fractionUsed);
        expect(1f, new Space(100, 0).fractionUsed);
        expect(0f, new Space(100, 100).fractionUsed);
        expect(-1L, new Space(0, 0).used);
        expect(-1L, new Space(50, 51).total);
        expect(-1L, new Space(50, -1).available);
        expect(UNKNOWN, size(-1));
        expect("0.00 GB", size(0));
        expect("<0.01 GB", size(1));
        expect("0.01 GB", size(10_000_000L));

        expect("VPN", transport(true, true, true, false));
        expect("Wi-Fi", transport(false, true, false, false));
        expect("Mobile data", transport(false, false, true, false));
        expect("Ethernet", transport(false, false, false, true));
        expect("Network", transport(false, false, false, false));
        expect("Validated", validation(true, false));
        expect("Sign-in required", validation(false, true));
        expect("Not validated", validation(false, false));
        expect("No SIM", signal(SIM_STATE_ABSENT, -98));
        expect("SIM not ready", signal(SIM_STATE_NOT_READY, -98));
        expect("SIM locked", signal(SIM_STATE_PIN_REQUIRED, -98));
        expect("SIM error", signal(SIM_STATE_CARD_IO_ERROR, -98));
        expect(UNKNOWN, signal(SIM_STATE_UNKNOWN, -98));
        expect(UNKNOWN, signal(SIM_STATE_READY, MISSING));
        expect(UNKNOWN, signal(SIM_STATE_READY, Integer.MAX_VALUE));
        expect(UNKNOWN, signal(SIM_STATE_READY, -141));
        expect(UNKNOWN, signal(SIM_STATE_READY, -42));
        expect("-140 dBm", signal(SIM_STATE_READY, -140));
        expect("-43 dBm", signal(SIM_STATE_READY, -43));
        int best = MISSING;
        for (int sample : new int[]{-110, -93, -114, 0, Integer.MAX_VALUE}) best = strongestLte(best, sample);
        expect("-93 dBm", signal(SIM_STATE_READY, best));
        Locale.setDefault(Locale.GERMANY);
        expect("31,28 GB", size(volume.available));
        expect("29,8 °C", temperature(298));
        System.out.println(checks + " dashboard checks passed.");
    }
}
