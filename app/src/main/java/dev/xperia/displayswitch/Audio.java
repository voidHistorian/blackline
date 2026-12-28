// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Only inspects output capabilities while this page is visible. */
public final class Audio extends Page {
    private AudioManager manager;
    private LinearLayout outputs;

    private final AudioDeviceCallback changes = new AudioDeviceCallback() {
        @Override public void onAudioDevicesAdded(AudioDeviceInfo[] devices) { refresh(); }
        @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] devices) { refresh(); }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        manager = getSystemService(AudioManager.class);
        header("Audio",false);
        LinearLayout settings=group("Sound settings");
        if ("Sony".equalsIgnoreCase(Build.MANUFACTURER)) {
            shortcut(settings,"Sony audio settings",FeaturePolicy.XPERIA,new Intent(Intent.ACTION_MAIN)
                .setClassName("com.sonyericsson.soundenhancement",
                              "com.sonyericsson.soundenhancement.AudioEffectMenuActivity"));
            shortcut(settings,"Sony Dolby Atmos shortcut",FeaturePolicy.XPERIA,new Intent("com.dolby.LAUNCH_DS_APP").setPackage("com.dolby.daxappui"));
        }
        shortcut(settings,"System sound",new Intent(Settings.ACTION_SOUND_SETTINGS));
        shortcut(settings,"Bluetooth devices",new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
        outputs=group("Available outputs");
        TextView hint=note(page,"These are output capabilities. Playback can use a different rate or format.",10);
        hint.setPadding(dp(8),dp(10),dp(8),0);
        LinearLayout codecs=panel("Bluetooth codecs");
        if (Profile.supported(Build.VERSION.SDK_INT,Build.MANUFACTURER,
                Build.MODEL,Build.DISPLAY,android.os.Process.myUid())) {
            codecs.addView(text("SBC, AAC, aptX, aptX HD and LDAC",17,INK,true),-1,-2);
            note(codecs,"Listed by the tested J8110 firmware.",4);
        }
        note(codecs,"Blackline can’t read the active codec. During playback, check Bluetooth Audio Codec in Android’s Developer options if enabled.",codecs.getChildCount()==0 ? 0 : 12);
    }

    private void shortcut(LinearLayout group, String title, Intent intent) {
        shortcut(group,title,null,intent);
    }

    private void shortcut(LinearLayout group, String title,String scope, Intent intent) {
        taggedRow(group,0,title,null,null,scope,v -> {
            try {
                startActivity(intent);
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                Toast.makeText(this,title+" unavailable on this device",Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override protected void onStart() {
        super.onStart();
        refresh();
        manager.registerAudioDeviceCallback(changes,null);
    }

    @Override protected void onStop() {
        manager.unregisterAudioDeviceCallback(changes);
        super.onStop();
    }

    private void refresh() {
        outputs.removeAllViews();
        AudioDeviceInfo[] devices = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        if (devices.length == 0) row(outputs,"No outputs reported",null,null);
        for (AudioDeviceInfo device : devices) {
            row(outputs,R.drawable.ic_sound,AudioLabels.kind(device.getType()),
                AudioLabels.rates(device.getSampleRates())+"\n"+AudioLabels.formats(device.getEncodings()),null,null);
        }
    }
}
