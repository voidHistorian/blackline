// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Read-only. The protected Quick Settings tile is the sole write entry point. */
public final class Overview extends Activity {
    private static final int BASE=0xff10101b, INK=0xfff6f4ff, SUB=0xffc2bed4,
        VIOLET=0xffc0b5ff, MINT=0xff8be5d2;
    private LinearLayout page;

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private TextView line(LinearLayout into, String text, int size, int color, int before) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setLineSpacing(0, 1.12f);
        t.setPadding(0,dp(before),0,0);
        into.addView(t, -1, -2);
        return t;
    }

    private void heading(String text) {
        TextView h = line(page,text,19,INK,25);
        h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setAccessibilityHeading(true);
    }

    private void link(String text, String path) {
        TextView t = line(page,text,16,VIOLET,14);
        t.setPadding(0,dp(14),0,dp(14));
        t.setMinHeight(dp(48));
        t.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(
                    "https://github.com/voidHistorian/av-xperia" + path)));
            } catch (android.content.ActivityNotFoundException missing) {
                android.widget.Toast.makeText(this, "No browser available",
                    android.widget.Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BASE);
        getWindow().setNavigationBarColor(BASE);
        ScrollView view = new ScrollView(this);
        view.setBackgroundColor(BASE);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        view.addView(page,-1,-2);
        setContentView(view);
    }

    @Override protected void onResume() {
        super.onResume();
        page.removeAllViews();
        int pad = Math.max(dp(24), (getResources().getDisplayMetrics().widthPixels-dp(540))/2);
        page.setPadding(pad,dp(24),pad,dp(28));
        line(page,"AV Xperia",30,INK,0).setTypeface(Typeface.DEFAULT_BOLD);
        line(page,Build.MODEL+"   /   Android "+Build.VERSION.RELEASE+"   /   "+Build.DISPLAY,
            13,SUB,6).setTextIsSelectable(true);

        String title="Unsupported", note="The display switch is limited to Sony J8110 on Android 11, build 55.2.A.4.332, in the owner profile.";
        boolean matches=Profile.supported(Build.VERSION.SDK_INT, Build.MANUFACTURER,
            Build.MODEL, Build.DISPLAY, android.os.Process.myUid());
        if (matches) {
            if (checkSelfPermission(DisplayTile.GRANT) != PackageManager.PERMISSION_GRANTED) {
                title="Setup needed";
                note="Review the setup guide before granting secure settings access over USB. The tile uses it to change display size and density.";
            } else try {
                switch (new DisplayTile.Display().read()) {
                    case HIGH:
                        title="4K display";
                        note="3840 × 1644   ·   630 dpi";
                        break;
                    case AUTO:
                        title="Sony Auto";
                        note="2560 × 1096   ·   420 dpi";
                        break;
                    case PARTIAL:
                        title="Reset available";
                        note="Size and density are out of sync. Tap the tile to restore Sony Auto.";
                        break;
                    case CUSTOM:
                        title="Custom size";
                        note="Your settings are outside the tested profiles. Switching is disabled.";
                        break;
                }
            } catch (Exception e) {
                title="Unavailable";
                note="Could not verify the display service. No settings changed.";
            }
        }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20),dp(20),dp(20),dp(22));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff342d63,0xff1d213c});
        bg.setCornerRadius(dp(20));
        card.setBackground(bg);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1,-2);
        layout.topMargin=dp(24);
        page.addView(card,layout);
        line(card,"DISPLAY PROFILE",12,MINT,0).setLetterSpacing(.12f);
        line(card,title,26,INK,10).setTypeface(Typeface.DEFAULT_BOLD);
        line(card,note,16,INK,5);
        if (matches) {
            heading("Switch from Quick Settings");
            line(page,"Swipe down twice and tap 4K display. If missing, tap the pencil and drag the tile into your active set. The screen rotates briefly.",16,SUB,7);
            heading("When to use Auto");
            line(page,"Choose Sony Auto to reduce rendering work or before uninstalling. Supported video can still play in 4K. Apps choose their own stream quality.",16,SUB,7);
        }
        heading("Project");
        link("Setup and recovery  ↗","/blob/main/docs/setup.md");
        link("Display findings  ↗","/blob/main/docs/findings.md");
        link("Source and contributions  ↗","");
        line(page,"AV Xperia 1.2.0   ·   GPLv3   ·   No warranty",13,SUB,8);
    }
}
