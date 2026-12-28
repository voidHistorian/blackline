// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

public final class FeaturePolicyTest {
    public static void main(String[] args) {
        int count = 0;
        for (int flags = 0; flags < 8; flags++) {
            boolean a = (flags & 4) != 0, b = (flags & 2) != 0, c = (flags & 1) != 0;
            for (int api : new int[]{29,30,31,32,33,36}) {
                boolean expected = flags == 7 && api >= 30 && api <= 32;
                if (expected != FeaturePolicy.watch(api,a,b,c))
                    throw new AssertionError("Shot Drop "+flags+" on "+api);
                count++;
            }
            if (FeaturePolicy.flashlight(a,b,c) != (flags == 5))
                throw new AssertionError("Shutter Light "+flags);
            count++;
        }
        System.out.println(count+" opt-in and permission checks passed");
    }
}
