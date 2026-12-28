// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;

final class AudioLabels {
    private AudioLabels() {}

    static String rates(int[] values) {
        Set<Integer> sorted = new TreeSet<>();
        for (int rate : values) if (rate > 0) sorted.add(rate);
        if (sorted.isEmpty()) return values.length == 0 ? "Any sample rate reported" : "Sample rate unknown";
        Set<String> labels = new LinkedHashSet<>();
        for (int rate : sorted) {
            labels.add(java.math.BigDecimal.valueOf(rate,3).stripTrailingZeros().toPlainString());
        }
        return String.join(", ",labels)+" kHz";
    }

    static String formats(int[] values) {
        if (values.length == 0) return "Any encoding reported";
        Set<String> labels = new LinkedHashSet<>();
        for (int value : values) {
            switch (value) {
                case AudioFormat.ENCODING_PCM_8BIT: labels.add("8-bit PCM"); break;
                case AudioFormat.ENCODING_PCM_16BIT: labels.add("16-bit PCM"); break;
                case AudioFormat.ENCODING_PCM_24BIT_PACKED: labels.add("24-bit PCM"); break;
                case AudioFormat.ENCODING_PCM_32BIT: labels.add("32-bit PCM"); break;
                case AudioFormat.ENCODING_PCM_FLOAT: labels.add("Float PCM"); break;
                case AudioFormat.ENCODING_AC3: labels.add("AC-3"); break;
                case AudioFormat.ENCODING_E_AC3: labels.add("E-AC-3"); break;
                case AudioFormat.ENCODING_E_AC3_JOC: labels.add("E-AC-3 JOC"); break;
                case AudioFormat.ENCODING_DOLBY_TRUEHD: labels.add("Dolby TrueHD"); break;
                case AudioFormat.ENCODING_AC4: labels.add("AC-4"); break;
                case AudioFormat.ENCODING_DTS: labels.add("DTS"); break;
                case AudioFormat.ENCODING_DTS_HD: labels.add("DTS-HD"); break;
                case AudioFormat.ENCODING_AAC_LC: labels.add("AAC LC"); break;
                case AudioFormat.ENCODING_MP3: labels.add("MP3"); break;
                case AudioFormat.ENCODING_IEC61937: labels.add("IEC 61937"); break;
                default: labels.add("Other format");
            }
        }
        return String.join(" · ",labels);
    }

    static String kind(int type) {
        switch (type) {
            case AudioDeviceInfo.TYPE_BUILTIN_EARPIECE: return "Earpiece";
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER: return "Built-in speaker";
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE: return "Built-in speaker (safe)";
            case AudioDeviceInfo.TYPE_WIRED_HEADSET: return "Wired headset";
            case AudioDeviceInfo.TYPE_WIRED_HEADPHONES: return "Wired headphones";
            case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP: return "Bluetooth media";
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO: return "Bluetooth calls";
            case AudioDeviceInfo.TYPE_HEARING_AID: return "Hearing aid";
            case AudioDeviceInfo.TYPE_USB_ACCESSORY: return "USB accessory";
            case AudioDeviceInfo.TYPE_USB_DEVICE: return "USB audio";
            case AudioDeviceInfo.TYPE_USB_HEADSET: return "USB headset";
            case AudioDeviceInfo.TYPE_HDMI: return "HDMI";
            case AudioDeviceInfo.TYPE_HDMI_ARC: return "HDMI ARC";
            case AudioDeviceInfo.TYPE_LINE_ANALOG: return "Analog line out";
            case AudioDeviceInfo.TYPE_LINE_DIGITAL: return "Digital line out";
            case AudioDeviceInfo.TYPE_TELEPHONY: return "Phone calls";
            case AudioDeviceInfo.TYPE_REMOTE_SUBMIX: return "Remote audio";
            default: return "Other output";
        }
    }
}
