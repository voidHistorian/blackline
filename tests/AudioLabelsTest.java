// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.media.AudioDeviceInfo;
import android.media.AudioFormat;

public final class AudioLabelsTest {
    private static void expect(String expected, String actual) {
        if (!expected.equals(actual)) throw new AssertionError(expected+" != "+actual);
    }

    public static void main(String[] args) {
        expect("44.1, 48, 192 kHz",AudioLabels.rates(new int[]{192000,44100,48000,44100}));
        expect("11.025 kHz",AudioLabels.rates(new int[]{11025}));
        expect("Any sample rate reported",AudioLabels.rates(new int[]{}));
        expect("Sample rate unknown",AudioLabels.rates(new int[]{0,-1}));
        expect("Any encoding reported",AudioLabels.formats(new int[]{}));
        expect("16-bit PCM · Float PCM · Other format",AudioLabels.formats(new int[]{
            AudioFormat.ENCODING_PCM_16BIT,AudioFormat.ENCODING_PCM_FLOAT,
            AudioFormat.ENCODING_PCM_16BIT,9000,9001}));
        expect("Bluetooth media",AudioLabels.kind(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP));
        expect("USB headset",AudioLabels.kind(AudioDeviceInfo.TYPE_USB_HEADSET));
        expect("Other output",AudioLabels.kind(-1));
        System.out.println("9 audio label checks passed");
    }
}
