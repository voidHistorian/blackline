// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

/** A display grant is never a prerequisite for a separate utility. */
final class FeaturePolicy {
    static final String XPERIA="XPERIA ONLY";
    static final String SHOTS="ANDROID 11–12";

    static boolean supportsShots(int api) {
        return api >= 30 && api <= 32;
    }

    static boolean watch(int api, boolean requested, boolean storage, boolean overlay) {
        return supportsShots(api) && requested && storage && overlay;
    }

    static boolean flashlight(boolean supported, boolean standalone, boolean authorized) {
        return supported && !standalone && authorized;
    }
}
