// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import java.util.Collections;

/**
 * The floating thumbnail. Hold to drag, tap to share, swipe left to dismiss, slide up or down to move.
 * After a few seconds it tucks into a blank edge tab, so the next screenshot does not contain this one.
 */
final class Bubble {
    static final int WIDTH = 84, HEIGHT = 132;
    private static final int PAD = 10, PEEK = 22, TAB = Page.ACCENT;
    private static final long STAY = 120_000, TUCK = 6_000, HOLD = 300, DRAG_LIMIT = 60_000;

    final Uri uri;
    Runnable onClosed, onDragOver;
    private final Context context;
    private final WindowManager windows;
    private final WindowManager.LayoutParams params;
    private final FrameLayout root;
    private final ImageView card;
    private final float density;
    private final Bitmap picture;
    private boolean attached, dragging, tucked;
    private final Runnable expire = this::close;
    private final Runnable tuck = () -> setTucked(true);
    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { close(); }
    };

    Bubble(Context context, Uri uri, Bitmap picture) {
        this.context = context;
        this.uri = uri;
        this.picture = picture;
        windows = context.getSystemService(WindowManager.class);
        density = context.getResources().getDisplayMetrics().density;
        card = new ImageView(context);
        card.setImageBitmap(picture);
        card.setScaleType(ImageView.ScaleType.CENTER_CROP);
        card.setContentDescription(context.getString(R.string.thumb));
        GradientDrawable edge = new GradientDrawable();
        edge.setCornerRadius(dp(14));
        edge.setStroke(dp(2), Color.WHITE);
        card.setForeground(edge);
        card.setBackgroundColor(Color.BLACK);
        card.setElevation(dp(6));
        card.setClipToOutline(true);
        card.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(14));
            }
        });
        root = new FrameLayout(context);
        FrameLayout.LayoutParams inside = new FrameLayout.LayoutParams(dp(WIDTH), dp(HEIGHT));
        inside.setMargins(dp(PAD), dp(PAD), dp(PAD), dp(PAD));
        root.addView(card, inside);
        params = new WindowManager.LayoutParams(dp(WIDTH + 2 * PAD), dp(HEIGHT + 2 * PAD),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT);
        params.setTitle("Shot Drop");
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = dp(4);
        params.y = restingTop();
        card.setOnTouchListener(new Touch());
        card.setOnClickListener(v -> {
            if (tucked) { setTucked(false); tuckLater(); } else share();
        });
        root.setOnDragListener((v, e) -> {
            if (dragging && e.getAction() == DragEvent.ACTION_DRAG_EXITED) setTouchable(false);
            if (dragging && e.getAction() == DragEvent.ACTION_DRAG_ENDED) dragEnded(e.getResult());
            // Letting go on the thumbnail itself is a change of mind, not a drop.
            return e.getAction() != DragEvent.ACTION_DROP;
        });
    }

    /** Above where a message box sits when the keyboard is open. */
    private int restingTop() {
        Point size = new Point();
        windows.getDefaultDisplay().getRealSize(size);
        return Math.max(dp(24), Math.round(size.y * 0.56f) - params.height);
    }

    boolean open() {
        try {
            windows.addView(root, params);
        } catch (RuntimeException e) {
            return false;
        }
        attached = true;
        context.registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
            root.setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, r - l, b - t))));
        card.setAlpha(0f);
        card.setTranslationX(-dp(40));
        card.animate().alpha(1f).translationX(0).setDuration(220).start();
        root.postDelayed(expire, STAY);
        tuckLater();
        return true;
    }

    /** The screen was rotated. */
    void reposition() {
        if (!attached) return;
        params.y = restingTop();
        windows.updateViewLayout(root, params);
    }

    private void tuckLater() {
        root.removeCallbacks(tuck);
        root.postDelayed(tuck, TUCK);
    }

    private void setTucked(boolean value) {
        if (!attached) return;
        tucked = value;
        if (value) card.setImageDrawable(new ColorDrawable(TAB)); else card.setImageBitmap(picture);
        params.x = restingLeft();
        windows.updateViewLayout(root, params);
    }

    private int restingLeft() { return tucked ? dp(PEEK - WIDTH - PAD) : dp(4); }

    private void setTouchable(boolean value) {
        if (value) params.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        else params.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        windows.updateViewLayout(root, params);
    }

    boolean dragging() { return dragging; }
    void close() { close(true); }

    void close(boolean tell) {
        if (attached) {
            attached = false;
            root.removeCallbacks(expire);
            root.removeCallbacks(tuck);
            context.unregisterReceiver(screenOff);
            windows.removeViewImmediate(root);
        }
        dragging = false;
        Runnable closed = onClosed;
        onClosed = null;
        if (tell && closed != null) closed.run();
    }

    private void startDrag() {
        if (!attached) return;
        root.removeCallbacks(tuck);
        card.setImageBitmap(picture);
        ClipData clip = ClipData.newUri(context.getContentResolver(), "Screenshot", uri);
        boolean started;
        try {
            started = card.startDragAndDrop(clip, new Shadow(card), null,
                View.DRAG_FLAG_GLOBAL | View.DRAG_FLAG_GLOBAL_URI_READ);
        } catch (RuntimeException e) {
            started = false;
        }
        if (!started) { setTucked(false); tuckLater(); return; }
        dragging = true;
        root.removeCallbacks(expire);
        root.postDelayed(expire, DRAG_LIMIT);
        card.setAlpha(0f);
    }

    private void dragEnded(boolean accepted) {
        dragging = false;
        if (accepted) { close(); return; }
        if (!attached) return;
        setTouchable(true);
        setTucked(false);
        tuckLater();
        card.animate().alpha(1f).setDuration(150).start();
        root.removeCallbacks(expire);
        root.postDelayed(expire, STAY);
        if (onDragOver != null) onDragOver.run();
    }

    private void share() {
        Intent send = new Intent(Intent.ACTION_SEND).setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newUri(context.getContentResolver(), "Screenshot", uri));
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        close();
    }

    private int dp(float value) { return Math.round(value * density); }

    private final class Touch implements View.OnTouchListener {
        private final int slop = ViewConfiguration.get(context).getScaledTouchSlop();
        private float downX, downY;
        private int startX, startY;
        private boolean moving, held;
        private final Runnable hold = () -> {
            held = true;
            card.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            startDrag();
        };

        @Override public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getRawX(); downY = e.getRawY();
                    startX = params.x; startY = params.y;
                    moving = held = false;
                    root.removeCallbacks(tuck);
                    v.postDelayed(hold, HOLD);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                    if (held) return true;
                    if (!moving && Math.hypot(dx, dy) > (tucked ? slop / 2 : slop)) { moving = true; v.removeCallbacks(hold); }
                    if (moving) place(startX + Math.round(Math.min(0, dx)), startY + Math.round(dy));
                    return true;
                case MotionEvent.ACTION_UP:
                    v.removeCallbacks(hold);
                    if (held) return true;
                    if (!moving) v.performClick();
                    else if (startX - params.x > Math.max(dp(tucked ? 4 : WIDTH / 3), Math.abs(e.getRawY() - downY))) close();
                    else { place(restingLeft(), params.y); if (!tucked) tuckLater(); }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    v.removeCallbacks(hold);
                    if (!held) { place(restingLeft(), params.y); if (!tucked) tuckLater(); }
                    return true;
                default:
                    return true;
            }
        }

        private void place(int x, int y) {
            if (!attached) return;
            Point size = new Point();
            windows.getDefaultDisplay().getRealSize(size);
            params.x = x;
            params.y = Math.max(0, Math.min(y, size.y - params.height));
            windows.updateViewLayout(root, params);
        }
    }

    /** Lifts the picture above the finger so the drop target stays visible. */
    private final class Shadow extends View.DragShadowBuilder {
        Shadow(View v) { super(v); }
        @Override public void onProvideShadowMetrics(Point size, Point touch) {
            super.onProvideShadowMetrics(size, touch);
            touch.set(size.x / 2, Math.round(size.y * 0.8f));
        }
        @Override public void onDrawShadow(Canvas canvas) {
            // Rounded outlines are ignored in software drawing, so clip here.
            Path round = new Path();
            round.addRoundRect(0, 0, card.getWidth(), card.getHeight(), dp(14), dp(14), Path.Direction.CW);
            canvas.clipPath(round);
            super.onDrawShadow(canvas);
        }
    }
}
