// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

public final class DoubleClickTest {
    private static final DoubleClick click = new DoubleClick();
    private static int checks;
    private static void check(boolean valid) {
        if (!valid) throw new AssertionError("Failed check " + (checks + 1));
        checks++;
    }
    private static boolean pulse(long at, long width) {
        click.press(at);
        return click.release(at, at + width);
    }
    public static void main(String[] args) {
        check(!click.release(30, 80));                    // unpaired release
        check(!pulse(100, 80));                           // single
        check(pulse(310, 80));                            // double
        check(!pulse(460, 60));                           // no overlapping triple
        check(pulse(600, 50));                            // next double
        check(!pulse(800, 600));                          // long
        check(!pulse(1500, 70));
        check(!pulse(1700, 450));                         // held second press
        check(!pulse(2300, 70));
        check(!pulse(2800, 70));                          // slow second press
        check(pulse(3020, 50));                           // new pair
        check(!pulse(3500, 40));
        click.reset();                                    // camera or torch changed
        check(!pulse(3660, 40));
        click.press(3820);
        click.reset();                                    // repeat or cancellation
        check(!click.release(3820, 3860));
        check(!pulse(4000, 90));
        click.press(4140);
        check(!click.release(4141, 4210));                // missed down
        check(!pulse(4700, 50));
        check(!pulse(4740, 90));                          // overlapping times
        click.reset();
        check(!pulse(6000, DoubleClick.MAX_HOLD_MS));
        check(pulse(6300 + DoubleClick.MAX_GAP_MS, 60));
        check(!pulse(8000, 100));
        check(!pulse(8101 + DoubleClick.MAX_GAP_MS, 50));
        System.out.println(checks + " click checks passed.");
    }
}
