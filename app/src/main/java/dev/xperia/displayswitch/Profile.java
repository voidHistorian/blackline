// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

enum Profile {
    AUTO, HIGH, PARTIAL, CUSTOM;

    static boolean supported(int api, String maker, String model, String build, int uid) {
        return api == 30 && "Sony".equalsIgnoreCase(maker) && "J8110".equals(model)
                && "55.2.A.4.332".equals(build) && uid >= 0 && uid < 100000;
    }

    static Profile classify(int width, int height, int dpi) {
        boolean normal = width == 1096 && height == 2560;
        boolean high = width == 1644 && height == 3840;
        if (normal && dpi == 420) return AUTO;
        if (high && dpi == 630) return HIGH;
        if ((normal && dpi == 630) || (high && dpi == 420)) return PARTIAL;
        return CUSTOM;
    }
}
