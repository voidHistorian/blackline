// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.view.*;
import android.widget.*;

/** A transient overlay. Brightness belongs only to this window. Volume always belongs to Android. */
final class Cinema extends FrameLayout {
    private final Page page;
    private final View video;
    private final WebMediaControls media;
    private final SessionPlayer file;
    private final Window window;
    private final float previous;
    private final int orientation;
    private final WindowInsetsController insets;
    private final int behavior;
    private final HorizontalScrollView tools;
    private final TextView size, max, speed, cc, lock;
    private final ScaleGestureDetector pinch;
    private final GestureDetector taps;
    private final Runnable hide = () -> hideTools();
    private boolean filled, locked, boosting, done, multi, skip, controllable;
    private double aspect;
    private float spread;
    private final float[] rates = {1,1.25f,1.5f,1.75f,2,.5f,.75f};
    private int rate;

    Cinema(Page page, View video, WebMediaControls media, Runnable exit) {
        super(page);
        this.page=page;
        this.video=video;
        this.media=media;
        file=video instanceof SessionPlayer ? (SessionPlayer)video : null;
        window=page.getWindow();
        previous=window.getAttributes().screenBrightness;
        orientation=page.getRequestedOrientation();
        insets=window.getInsetsController();
        behavior=insets.getSystemBarsBehavior();
        setBackgroundColor(Color.BLACK);
        addView(video,-1,-1);
        tools=new HorizontalScrollView(page);
        tools.setHorizontalScrollBarEnabled(false);
        tools.setBackground(page.surface(0xd5111111,24));
        LinearLayout actions=new LinearLayout(page);
        tools.addView(actions);
        addView(tools,new LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        ((LayoutParams)tools.getLayoutParams()).topMargin=page.dp(12);
        button(actions,"Exit",v -> exit.run());
        size=button(actions,"Fill",v -> fill(!filled));
        max=button(actions,"Max",v -> brightness(!boosting));
        max.setContentDescription("Maximum brightness");
        lock=button(actions,"Lock",v -> lock());
        speed=button(actions,"1×",v -> nextRate());
        cc=button(actions,"CC",v -> send("captions",0));
        cc.setVisibility(GONE);
        button(actions,"Rotate",v -> page.setRequestedOrientation(getWidth()>getHeight()
                ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT : ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE));
        pinch=new ScaleGestureDetector(page,new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScaleBegin(ScaleGestureDetector d) { spread=1; return true; }
            @Override public boolean onScale(ScaleGestureDetector d) {
                spread*=d.getScaleFactor();
                if (spread>1.09f || spread<.92f) { fill(spread>1); spread=1; }
                return true;
            }
        });
        pinch.setQuickScaleEnabled(false);
        taps=new GestureDetector(page,new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent event) { return true; }
            @Override public boolean onDoubleTap(MotionEvent event) {
                if (!controllable || multi || done || locked) return false;
                int seconds=event.getX()<getWidth()*.36 ? -10 : event.getX()>getWidth()*.64 ? 10 : 0;
                if (seconds==0) return false;
                skip=true;
                if (file!=null) file.skip(seconds); else send("skip",seconds);
                showTools();
                return true;
            }
        });
        controllable=file!=null;
        if (file==null) send("state",0);
    }

    void start() {
        insets.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        insets.hide(WindowInsets.Type.systemBars());
        page.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        showTools();
    }

    private TextView button(LinearLayout actions,String label,OnClickListener action) {
        TextView b=page.text(label,14,Color.WHITE,true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(page.dp(14),0,page.dp(14),0);
        b.setMinWidth(page.dp(52));
        b.setFilterTouchesWhenObscured(true);
        b.setOnClickListener(v -> { showTools(); action.onClick(v); });
        actions.addView(b,-2,page.dp(48));
        return b;
    }

    private void send(String command,double value) {
        media.cinema(command,value,state -> {
            if (done) return;
            controllable=state!=null;
            speed.setVisibility(controllable ? VISIBLE : GONE);
            cc.setVisibility(controllable && state.optInt(6)>0 ? VISIBLE : GONE);
            if (!controllable) return;
            cc.setText(state.optInt(7)>0 ? "CC "+state.optInt(7) : "CC");
            float current=(float)state.optDouble(4,1);
            for (int i=0;i<rates.length;i++) if (current==rates[i]) rate=i;
            speed.setText(label(current));
            double w=state.optDouble(10), h=state.optDouble(11);
            if (w>0 && h>0 && w<=32768 && h<=32768) { aspect=w/h; resize(); }
        });
    }

    private String label(float value) { return (value==(int)value ? Integer.toString((int)value) : Float.toString(value))+"×"; }

    private void nextRate() {
        int next=(rate+1)%rates.length;
        if (file==null) send("rate",rates[next]);
        else if (file.speed(rates[next])) { rate=next; speed.setText(label(rates[rate])); }
    }

    void fill(boolean on) {
        if (done) return;
        filled=on;
        size.setText(on ? "Fit" : "Fill");
        size.setContentDescription(on ? "Fit entire picture" : "Fill screen and crop edges");
        if (file!=null) file.fill(on);
        else { resize(); if (on) send("state",0); }
        showTools();
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH) { resize(); }

    private void resize() {
        if (file!=null || getHeight()==0 || getWidth()==0) return;
        // Cross-origin frames may not expose dimensions. Use a modest 16:9 crop for those players.
        double source=aspect>0 ? aspect : 16.0/9;
        double screen=(double)getWidth()/getHeight();
        float scale=filled ? (float)Math.min(2.5,Math.max(screen/source,source/screen)) : 1;
        video.setScaleX(scale);
        video.setScaleY(scale);
    }

    void brightness(boolean on) {
        if (boosting==on || (on && (done || !page.hasWindowFocus()))) return;
        boosting=on;
        WindowManager.LayoutParams p=window.getAttributes();
        p.screenBrightness=on ? WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL : previous;
        window.setAttributes(p);
        max.setText(on ? "Max ✓" : "Max");
        max.setContentDescription(on ? "Restore brightness" : "Maximum brightness");
    }

    private void lock() {
        locked=!locked;
        lock.setText(locked ? "Unlock" : "Lock");
        LinearLayout actions=(LinearLayout)lock.getParent();
        for (int i=0;i<actions.getChildCount();i++) {
            View v=actions.getChildAt(i);
            if (v!=lock) { v.setEnabled(!locked); v.setAlpha(locked ? .35f : 1); }
        }
        if (locked) {
            if (file!=null) file.hideControls();
            hideTools();
        } else showTools();
    }

    private void hideTools() { tools.setVisibility(INVISIBLE); }
    private void showTools() {
        tools.setVisibility(VISIBLE);
        removeCallbacks(hide);
        if (!page.getSystemService(android.view.accessibility.AccessibilityManager.class).isTouchExplorationEnabled())
            postDelayed(hide,3600);
    }

    private boolean onBar;
    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action=event.getActionMasked();
        if (action==MotionEvent.ACTION_DOWN) {
            multi=skip=false;
            onBar=tools.getVisibility()==VISIBLE && event.getX()>=tools.getLeft() && event.getX()<tools.getRight()
                && event.getY()>=tools.getTop() && event.getY()<tools.getBottom();
            showTools();
        }
        if (!onBar) {
            if (locked) return true;
            if (event.getPointerCount()>1 && !multi) {
                multi=true;
                MotionEvent cancel=MotionEvent.obtain(event);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                taps.onTouchEvent(cancel);
                cancel.recycle();
            }
            pinch.onTouchEvent(event);
            if (!multi) taps.onTouchEvent(event);
            if (multi || skip) return true;
        }
        super.dispatchTouchEvent(event);
        return true;
    }

    void release() {
        done=true;
        removeCallbacks(hide);
        if (boosting) brightness(false);
        video.setScaleX(1);
        video.setScaleY(1);
        removeView(video);
        insets.show(WindowInsets.Type.systemBars());
        insets.setSystemBarsBehavior(behavior);
        page.setRequestedOrientation(orientation);
    }
}
