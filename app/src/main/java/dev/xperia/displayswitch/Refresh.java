// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

/** Give Sony Quickstep a display change after updating the logical bounds. */
public final class Refresh extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        boolean high = getIntent().getBooleanExtra("high", false);
        int originalRotation = getDisplay().getRotation();
        boolean portrait = getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT;
        setRequestedOrientation(portrait ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE :
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        TextView label = new TextView(this);
        label.setGravity(Gravity.CENTER);
        label.setBackgroundColor(Color.BLACK);
        label.setTextColor(0xffd3ceff);
        label.setTextSize(21);
        // Keep the message upright during the brief orientation change.
        label.getViewTreeObserver().addOnPreDrawListener(() -> {
            float angle = 90f * (originalRotation - getDisplay().getRotation());
            if (label.getRotation() != angle) label.setRotation(angle);
            return true;
        });
        label.setText(high ? "4K display" : "Sony Auto");
        setContentView(label);
        WindowManager.LayoutParams p = getWindow().getAttributes();
        p.preferredDisplayModeId = high ? 2 : 1;
        p.rotationAnimation = WindowManager.LayoutParams.ROTATION_ANIMATION_JUMPCUT;
        getWindow().setAttributes(p);
        label.postDelayed(() -> {
            finish();
            overridePendingTransition(0, 0);
        }, 1120);
    }
}
