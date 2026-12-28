// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.app.AlertDialog;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Only the protected Quick Settings tile writes display profiles. */
public final class Overview extends Page {
    @Override protected int iconRowHeight() { return 74; }

    @Override protected void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        DeviceSupport.configureSonyServices(this);
        LinearLayout dock = new LinearLayout(this);
        int pad = Math.max(dp(18),(getResources().getDisplayMetrics().widthPixels-dp(540))/2);
        dock.setPadding(pad,dp(8),pad,dp(12));
        LinearLayout launch = new LinearLayout(this);
        launch.setGravity(Gravity.CENTER_VERTICAL);
        launch.setMinimumHeight(dp(58));
        launch.setBackground(surface(INK,14));
        launch.setClipToOutline(true);
        launch.setPaddingRelative(dp(21),dp(12),dp(18),dp(12));
        launch.addView(glyph(R.drawable.browser_mask,BASE),dp(24),dp(24));
        TextView label=text("Private browser",17,BASE,true);
        label.setPaddingRelative(dp(14),0,0,0);
        launch.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        ImageView arrow=glyph(R.drawable.browser_back,BASE);
        arrow.setRotation(180);
        launch.addView(arrow,dp(24),dp(24));
        interactive(launch,v -> BrowserSession.open(this));
        dock.addView(launch,-1,-2);
        rootLayout.addView(dock,-1,-2);
    }

    private TextView caption(String title) {
        TextView label=text(title,12,SUB,false);
        label.setTypeface(android.graphics.Typeface.MONOSPACE);
        label.setLetterSpacing(.09f);
        return label;
    }

    private void display(String title, String detail, String help) {
        LinearLayout box=group(null);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setMinimumHeight(dp(148));
        box.setPadding(dp(18),dp(16),dp(16),dp(16));
        box.setBackground(surface(PANEL,15));
        LinearLayout body=column();
        if (help!=null) body.addView(tag(FeaturePolicy.XPERIA));
        else body.addView(caption("DISPLAY MODE"));
        TextView profile=text(title,"4K".equals(title)?56:30,INK,false);
        profile.setLetterSpacing(-.04f);
        profile.setPadding(0,dp(6),0,dp(5));
        body.addView(profile);
        body.addView(text(detail,14,SUB,false));
        box.addView(body,new LinearLayout.LayoutParams(0,-2,1.12f));
        if (help!=null) {
            box.addView(new DisplayArtwork(this),new LinearLayout.LayoutParams(0,dp(105),1));
            interactive(box,v -> {
                LinearLayout info=column();
                info.setPadding(dp(24),dp(12),dp(24),0);
                LinearLayout compare=column();
                boolean stacked=getResources().getConfiguration().screenWidthDp<395
                    || getResources().getConfiguration().fontScale>1.08f;
                compare.setBackground(surface(PANEL,18));
                compare.setPadding(dp(12),dp(16),dp(12),dp(16));
                compare.setGravity(Gravity.CENTER_VERTICAL);
                info.addView(compare,-1,-2);
                LinearLayout values=column();
                if (stacked) {
                    compare.addView(new DisplayArtwork(this),-1,dp(106));
                    compare.addView(values,-1,-2);
                } else {
                    compare.setOrientation(LinearLayout.HORIZONTAL);
                    compare.addView(new DisplayArtwork(this),new LinearLayout.LayoutParams(0,dp(100),1));
                    values.setPaddingRelative(dp(10),0,0,0);
                    compare.addView(values,new LinearLayout.LayoutParams(0,-2,1.36f));
                }
                values.addView(text("4K · solid",16,INK,true));
                note(values,"3840 × 1644 · 630 dpi",4);
                TextView auto=text("Sony Auto · dashed",16,INK,true);
                auto.setPadding(0,dp(16),0,0);
                values.addView(auto);
                note(values,"2560 × 1096 · 420 dpi",4);
                note(info,"Xperia 1 · J8110 · Android 11",18);
                note(info,help,8);
                action(info,"Display settings",false,button -> systemDisplay());
                showPanel("Display",info);
            });
        } else {
            box.addView(glyph(R.drawable.ic_next,SUB),dp(24),dp(24));
            interactive(box,v -> displayModes());
        }
    }

    private void showPanel(String title,LinearLayout box) {
        android.widget.ScrollView scroll=new android.widget.ScrollView(this);
        scroll.addView(box,-1,-2);
        new AlertDialog.Builder(this).setTitle(title).setView(scroll).setPositiveButton("Done",null).show();
    }

    private void displayModes() {
        android.view.Display screen=getDisplay();
        if (screen==null) return;
        LinearLayout info=column();
        info.setPadding(dp(22),dp(16),dp(22),0);
        info.addView(text("Reported modes",18,INK,true));
        java.util.Set<String> modes=new java.util.LinkedHashSet<>();
        for (android.view.Display.Mode mode:screen.getSupportedModes()) {
            int w=mode.getPhysicalWidth(), h=mode.getPhysicalHeight();
            modes.add(Math.max(w,h)+" × "+Math.min(w,h)+" · "+Math.round(mode.getRefreshRate())+" Hz");
        }
        for (String mode:modes) note(info,mode,8);
        note(info,"Android controls the active resolution and refresh rate. Availability varies by app and power mode.",16);
        action(info,"Display settings",true,v -> systemDisplay());
        showPanel("Display",info);
    }

    private void systemDisplay() {
        try { startActivity(new Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS)); }
        catch (android.content.ActivityNotFoundException | SecurityException missing) {
            android.widget.Toast.makeText(this,"Open Display in Android settings",android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void currentMode() {
        android.view.Display screen=getDisplay();
        if (screen==null) { display("Unavailable","Display mode could not be read",null); return; }
        android.view.Display.Mode mode=screen.getMode();
        int a=mode.getPhysicalWidth(), b=mode.getPhysicalHeight();
        display(Math.round(mode.getRefreshRate())+" Hz",Math.max(a,b)+" × "+Math.min(a,b)+" px",null);
    }

    private void link(LinearLayout box, String title, String path) {
        row(box,title,null,v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(
                    "https://github.com/" + UpdateRelease.REPO + path)));
            } catch (android.content.ActivityNotFoundException missing) {
                android.widget.Toast.makeText(this,"No browser available",android.widget.Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        Watch.reconcile(this);
        page.removeAllViews();
        header(getString(R.string.app_name),true,this::settings);

        if (!DeviceSupport.displaySupported()) currentMode();
        else displayProfile();
        tools();
    }

    private void displayProfile() {
        String title="Unavailable", note="";
        boolean standard=false;
        if (checkSelfPermission(DisplayTile.GRANT) != PackageManager.PERMISSION_GRANTED) {
            title="Setup needed";
            note="Review the setup guide before granting secure settings access over USB. The tile uses it to change display size and density.";
        } else try {
            switch (new DisplayTile.Display().read()) {
                case HIGH:
                    standard=true;
                    title="4K";
                    note="3840 × 1644 px";
                    break;
                case AUTO:
                    standard=true;
                    title="Sony Auto";
                    note="2560 × 1096 px";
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

        if (standard) {
            display(title,note,"Switch in Quick Settings. Before uninstalling, return to Sony Auto.");
        } else {
            LinearLayout profile=panel("Display profile");
            profile.addView(tag(FeaturePolicy.XPERIA));
            profile.addView(text(title,20,INK,true),-1,-2);
            note(profile,note,6);
        }
    }

    private void metric(LinearLayout parent,String title,String reading,float fraction) {
        LinearLayout block=column();
        block.setBackground(surface(PANEL,13));
        block.setClipToOutline(true);
        block.setPadding(dp(16),dp(16),dp(16),dp(16));
        block.addView(caption(title));
        TextView value=text(reading,26,INK,true);
        value.setPadding(0,dp(7),0,dp(13));
        value.setLetterSpacing(-.03f);
        block.addView(value);
        block.addView(new View(this) {
            private final android.graphics.Paint paint=new android.graphics.Paint();
            @Override protected void onDraw(android.graphics.Canvas c) {
                float step=getWidth()/40f;
                for(int i=0;i<40;i++) {
                    paint.setColor(i<Math.round(40*fraction) ? INK : DIVIDER);
                    c.drawRect(i*step,0,(i+.54f)*step,getHeight(),paint);
                }
            }
        },-1,dp(16));
        interactive(block,v -> startActivity(new Intent(this,DashboardActivity.class)));
        block.setContentDescription(title+" "+reading+". Open dashboard");
        LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,-1,1);
        if (parent.getChildCount()>0) size.setMarginStart(dp(9));
        parent.addView(block,size);
    }

    private void tools() {
        Snapshot data=new Snapshot(this);
        LinearLayout pair=new LinearLayout(this);
        pair.setBaselineAligned(false);
        pair.setPadding(0,dp(9),0,0);
        page.addView(pair,-1,-2);
        metric(pair,"BATTERY",Readings.batteryLevel(data.percent),Math.max(0,data.percent)/100f);
        Readings.Space space=data.storage;
        String free=space.available<0 ? "—" : space.available<1_000_000_000L
                ? Readings.size(space.available) : Math.round(space.available/1e9)+" GB";
        metric(pair,"FREE SPACE",free,space.total>0 ? 1-space.fractionUsed : 0);
        TextView title=caption("TOOLS");
        title.setPadding(dp(6),dp(26),0,0);
        page.addView(title);
        LinearLayout tools=group(null);
        row(tools,R.drawable.ic_network,"Network check",null,data.transport,
            v -> startActivity(new Intent(this,NetworkCheck.class)));
        row(tools,R.drawable.ic_dual,"Dual download",null,"Wi-Fi + data",
            v -> startActivity(new Intent(this,DualDownload.class)));
        row(tools,R.drawable.ic_sound,"Audio",null,"Outputs",
            v -> startActivity(new Intent(this,Audio.class)));
        if (FeaturePolicy.supportsShots(Build.VERSION.SDK_INT) || Features.supportedLight()) {
            String light=Features.lightStatus(this),shot=Features.shotStatus(this);
            int count=("On".equals(light)?1:0)+("On".equals(shot)?1:0);
            String state="Access needed".equals(shot) ? "Check access" : count==0 ? "Off" : count+" on";
            row(tools,R.drawable.ic_shutter,"Shortcuts",null,state,v -> shortcuts());
        }
    }

    private void shortcuts() {
        LinearLayout list=column();
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Shortcuts").setView(list)
                .setNegativeButton("Close",null).create();
        if (Features.supportedLight()) taggedRow(list,0,"Shutter Light","Double-press the camera button",Features.lightStatus(this),
            FeaturePolicy.XPERIA,v -> { dialog.dismiss(); Features.open(this,Features.LIGHT); });
        if (FeaturePolicy.supportsShots(Build.VERSION.SDK_INT)) taggedRow(list,0,"Shot Drop","Drag or share screenshots",Features.shotStatus(this),
            FeaturePolicy.SHOTS,v -> { dialog.dismiss(); Features.open(this,Features.SHOT); });
        dialog.show();
    }

    private void settings() {
        LinearLayout project=column();
        project.setPadding(0,dp(10),0,0);
        row(project,"App updates",Updates.version(this),v -> startActivity(new Intent(this,Updates.class)));
        row(project,"Device support","Availability and requirements",v -> startActivity(new Intent(this,DeviceSupport.class)));
        row(project,"Device dashboard","Battery, storage and RAM",v -> startActivity(new Intent(this,DashboardActivity.class)));
        link(project,"Setup and recovery","/blob/main/docs/setup.md");
        if (DeviceSupport.displaySupported()) link(project,"Display findings","/blob/main/docs/findings.md");
        link(project,"Source and contributions","");
        LinearLayout footer=column();
        footer.setPaddingRelative(dp(22),dp(18),dp(18),0);
        project.addView(footer,-1,-2);
        note(footer,Build.MODEL+" · Android "+Build.VERSION.RELEASE+" · "+Build.DISPLAY,0)
            .setTextIsSelectable(true);
        note(footer,"Blackline · voidHistorian",8);
        note(footer,"GPLv3 · No warranty",4);
        showPanel("Settings",project);
    }
}
