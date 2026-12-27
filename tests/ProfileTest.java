// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

public final class ProfileTest {
    private static void require(boolean result) {
        if (!result) throw new AssertionError();
    }
    public static void main(String[] args) {
        String build = "55.2.A.4.332";
        require(Profile.supported(30,"Sony","J8110",build,10234));
        require(!Profile.supported(31,"Sony","J8110",build,10234));
        require(!Profile.supported(30,"Sony","J9110",build,10234));
        require(!Profile.supported(30,"Sony","802SO",build,10234));
        require(!Profile.supported(30,"Sony","J8110","55.2.A.4.333",10234));
        require(!Profile.supported(30,"Sony","J8110",build,100000));
        require(!Profile.supported(30,"Other","J8110",build,10234));
        require(Profile.classify(1096,2560,420) == Profile.AUTO);
        require(Profile.classify(1644,3840,630) == Profile.HIGH);
        require(Profile.classify(1644,3840,420) == Profile.PARTIAL);
        require(Profile.classify(1096,2560,630) == Profile.PARTIAL);
        require(Profile.classify(1644,3840,600) == Profile.CUSTOM);
        require(Profile.classify(1080,2520,420) == Profile.CUSTOM);
        require(Profile.classify(3840,1644,630) == Profile.CUSTOM);
        System.out.println("14 device and profile checks passed");
    }
}
