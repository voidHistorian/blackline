// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

public final class DashboardActivity extends Page {
    private static final String[] CAMERA_LABELS = {"Sony", "Open Camera", "GCam"};
    private static final String[] CAMERAS = {
            "com.sonyericsson.android.camera", "net.sourceforge.opencamera", "com.android.MGC"
    };

    private final Button[] shortcuts = new Button[CAMERAS.length];
    private TextView updated, charging, transport, validation, signal;
    private ChargeRing ring;
    private Capacity storage, ram;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        int width = getResources().getConfiguration().screenWidthDp;
        header("Dashboard",false);
        LinearLayout controls=row(page,10);
        updated=text(controls,"",14,SUB,false);
        updated.setLayoutParams(weighted(1));
        updated.setPaddingRelative(dp(8),0,dp(8),0);
        Button refresh=button("Refresh",PANEL,25);
        refresh.setPadding(dp(14),dp(10),dp(14),dp(10));
        refresh.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_refresh,0,0,0);
        refresh.setCompoundDrawableTintList(ColorStateList.valueOf(INK));
        refresh.setCompoundDrawablePadding(dp(6));
        refresh.setOnClickListener(v -> refresh());
        controls.addView(refresh,WRAP_CONTENT,WRAP_CONTENT);
        updated.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);

        ring = new ChargeRing();
        int diameter = dp(Math.min(300,Math.max(186,width-88)));
        LinearLayout.LayoutParams gauge = new LinearLayout.LayoutParams(diameter,diameter);
        gauge.gravity=Gravity.CENTER_HORIZONTAL;
        page.addView(ring,gauge);
        charging = text("",15,SUB,true);
        charging.setGravity(Gravity.CENTER);
        page.addView(charging,-1,-2);
        LinearLayout capacity = panel(null);
        storage = new Capacity(capacity, "Storage", "free", INK);
        divider(capacity, 17);
        ram = new Capacity(capacity, "RAM", "available", ACCENT);

        LinearLayout connection = panel(null);
        LinearLayout active = row(connection, 0);
        transport = label(active, "");
        validation = value(active, 15);
        divider(connection, 15);
        LinearLayout cellular = row(connection, 0);
        label(cellular, "Last LTE signal").setCompoundDrawablesRelativeWithIntrinsicBounds(
                R.drawable.ic_mobile, 0, 0, 0);
        signal = value(cellular, 15);
        note(page,"Read on refresh. Android supplies network status. No history is saved.",12)
            .setPadding(dp(8),dp(12),dp(8),0);

        if (!DeviceSupport.displaySupported()) {
            row(group("Camera"),"Open camera","Use the system camera app",v -> {
                try { startActivity(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)); }
                catch (android.content.ActivityNotFoundException | SecurityException e) {
                    Toast.makeText(this,"No camera app available",Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        LinearLayout apps=group("Cameras");
        apps.setOrientation(getResources().getConfiguration().fontScale>1.15f || width<360
                ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        for (int i = 0; i < CAMERAS.length; i++) {
            Button shortcut = button(CAMERA_LABELS[i], PANEL, 16);
            shortcut.setPadding(dp(3), dp(13), dp(3), dp(13));
            shortcut.setCompoundDrawablePadding(dp(8));
            shortcut.setMinHeight(dp(82));
            String target = CAMERAS[i];
            shortcut.setOnClickListener(v -> openCamera(target));
            if (apps.getOrientation()==LinearLayout.HORIZONTAL) apps.addView(shortcut,weighted(1));
            else apps.addView(shortcut,MATCH_PARENT,WRAP_CONTENT);
            shortcuts[i] = shortcut;
        }
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        Snapshot data = new Snapshot(this);
        ring.bind(data.percent,data.temperature);
        charging.setText(data.charging);
        storage.bind(data.storage);
        ram.bind(data.ram);
        transport.setText(data.transport);
        transport.setCompoundDrawablesRelativeWithIntrinsicBounds(
                data.transport.equals("Wi-Fi") ? R.drawable.ic_wifi : R.drawable.ic_network, 0, 0, 0);
        validation.setText(data.validation);
        validation.setTextColor(data.validation.equals("Validated") ? INK : SUB);
        signal.setText(data.lte);
        signal.setTextColor(data.lte.endsWith("dBm") ? INK : SUB);
        for (int i = 0; i < CAMERAS.length; i++) if (shortcuts[i]!=null) bindCamera(i);
        String pattern = DateFormat.is24HourFormat(this) ? "HH:mm:ss" : "h:mm:ss a";
        updated.setText("Updated " + new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date()));
    }

    private Intent launcher(String target) {
        Intent intent = getPackageManager().getLaunchIntentForPackage(target);
        if (intent == null || intent.getComponent() == null
                || !target.equals(intent.getComponent().getPackageName())
                || !Intent.ACTION_MAIN.equals(intent.getAction())) return null;
        return intent;
    }

    private void bindCamera(int i) {
        boolean available = false;
        Drawable icon = null;
        try {
            available = launcher(CAMERAS[i]) != null;
            if (available) icon = getPackageManager().getApplicationIcon(CAMERAS[i]);
        } catch (PackageManager.NameNotFoundException | RuntimeException gone) {
            available = false;
        }
        if (icon != null) icon.setBounds(0, 0, dp(30), dp(30));
        Button button = shortcuts[i];
        button.setEnabled(available);
        button.setAlpha(available ? 1f : .55f);
        button.setCompoundDrawablesRelative(null, icon, null, null);
        button.setContentDescription(CAMERA_LABELS[i] + (available ? " camera" : " unavailable"));
    }

    private void openCamera(String target) {
        try {
            Intent intent = launcher(target);
            if (intent != null) {
                startActivity(intent);
                return;
            }
        } catch (RuntimeException gone) { /* The target may have been removed. */ }
        Toast.makeText(this, "Camera app unavailable", Toast.LENGTH_SHORT).show();
        refresh();
    }

    private final class Capacity {
        private final TextView remaining, used, total;
        private final Meter meter;
        private final String suffix;

        Capacity(LinearLayout panel, String name, String suffix, int color) {
            this.suffix = suffix;
            LinearLayout heading = row(panel, 0);
            text(heading, name, 17, INK, true);
            remaining = value(heading, 16);
            remaining.setTextColor(INK);
            meter = new Meter(color);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(MATCH_PARENT, dp(6));
            size.topMargin = dp(11);
            panel.addView(meter, size);
            LinearLayout numbers = row(panel, 9);
            used = text(numbers, "", 14, SUB, false);
            used.setLayoutParams(weighted(1));
            total = value(numbers, 14);
        }

        void bind(Readings.Space space) {
            boolean valid = space.total >= 0;
            remaining.setText(valid ? Readings.size(space.available) + " " + suffix : Readings.UNKNOWN);
            used.setText(valid ? Readings.size(space.used) + " used" : "—");
            total.setText(valid ? Readings.size(space.total) + " total" : "");
            meter.fraction = valid ? 1-space.fractionUsed : 0;
            meter.invalidate();
        }
    }

    private final class Meter extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int tint;
        private float fraction;

        Meter(int tint) {
            super(DashboardActivity.this);
            this.tint = tint;
        }

        @Override protected void onDraw(Canvas canvas) {
            float r = getHeight() / 2f;
            paint.setColor(DIVIDER);
            canvas.drawRoundRect(0, 0, getWidth(), getHeight(), r, r, paint);
            paint.setColor(tint);
            canvas.drawRoundRect(0, 0, getWidth() * fraction, getHeight(), r, r, paint);
        }
    }

    private final class ChargeRing extends View {
        private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int percent;
        private String temperature;
        ChargeRing() { super(DashboardActivity.this); }

        void bind(int value,String detail) {
            percent=value;
            temperature=detail;
            setContentDescription("Battery "+Readings.batteryLevel(value)+", "+detail);
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            c.scale(getWidth()/300f,getHeight()/300f);
            pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeWidth(1);
            pen.setColor(DIVIDER);
            c.drawCircle(150,150,109,pen);
            for (int i=0;i<=100;i++) {
                c.save();
                c.rotate(-142+i*2.84f,150,150);
                pen.setStrokeWidth(i%10==0 ? 3 : 1.6f);
                pen.setColor(i<=percent ? INK : DIVIDER);
                c.drawLine(150,10,150,i%10==0?33:i%5==0?27:21,pen);
                if (i==0) { pen.setColor(INK); c.drawCircle(150,44,5,pen); }
                if (i==percent) {
                    pen.setStyle(Paint.Style.FILL);
                    c.drawCircle(150,44,6,pen);
                    pen.setStyle(Paint.Style.STROKE);
                }
                c.restore();
            }
            pen.setColor(SUB);
            pen.setStyle(Paint.Style.FILL);
            pen.setTextAlign(Paint.Align.CENTER);
            pen.setTypeface(android.graphics.Typeface.MONOSPACE);
            pen.setTextSize(12);
            c.drawText("B A T T E R Y",150,98,pen);
            c.drawText("0",89,257,pen);
            c.drawText("100",211,257,pen);
            pen.setTypeface(android.graphics.Typeface.DEFAULT);
            pen.setTextSize(15);
            c.drawText(temperature,150,214,pen);
            pen.setColor(INK);
            pen.setTextSize(percent==100 ? 67 : 78);
            String number=percent==Readings.MISSING ? "—" : Integer.toString(percent);
            float half=pen.measureText(number)/2;
            c.drawText(number,144,178,pen);
            pen.setTextSize(24);
            if (percent!=Readings.MISSING) c.drawText("%",157+half,139,pen);
        }
    }

    private LinearLayout row(LinearLayout parent, int top) {
        LinearLayout layout = new LinearLayout(this);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        layout.setBaselineAligned(false);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        size.topMargin = dp(top);
        parent.addView(layout, size);
        return layout;
    }

    private LinearLayout.LayoutParams weighted(float weight) {
        return new LinearLayout.LayoutParams(0, WRAP_CONTENT, weight);
    }

    private void divider(LinearLayout parent, int gap) {
        View line = new View(this);
        line.setBackgroundColor(DIVIDER);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(MATCH_PARENT, dp(1));
        size.setMargins(0, dp(gap), 0, dp(gap));
        parent.addView(line, size);
    }

    private TextView text(LinearLayout parent, String label, int sp, int color, boolean medium) {
        TextView view = text(label,sp,color,medium);
        parent.addView(view, WRAP_CONTENT, WRAP_CONTENT);
        return view;
    }

    private TextView label(LinearLayout parent, String label) {
        TextView view = text(parent, label, 16, INK, true);
        view.setLayoutParams(weighted(1.12f));
        view.setCompoundDrawablePadding(dp(10));
        view.setCompoundDrawableTintList(ColorStateList.valueOf(SUB));
        return view;
    }

    private TextView value(LinearLayout parent, int sp) {
        TextView view = text(parent, "", sp, SUB, false);
        view.setLayoutParams(weighted(1));
        view.setGravity(Gravity.END);
        view.setPadding(dp(6), 0, 0, 0);
        return view;
    }

    private Button button(String label, int color, int radius) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setLetterSpacing(0);
        button.setTextColor(INK);
        button.setMinWidth(0);
        button.setMinHeight(dp(50));
        button.setStateListAnimator(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x20000000),
                surface(color,radius), null));
        return button;
    }
}
