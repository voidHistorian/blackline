// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.Context;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.MediaDataSource;
import android.media.MediaPlayer;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.FrameLayout;
import android.widget.MediaController;
import android.widget.TextView;

/** Plays an in-memory file without a local URL, provider or playable file on disk. */
final class SessionPlayer extends FrameLayout implements MediaController.MediaPlayerControl {
    private final MediaPlayer player = new MediaPlayer();
    private final MediaController controls;
    private final TextView label;
    private final SurfaceView surface;
    private boolean ready, closed, fill;
    private final Runnable failure;

    SessionPlayer(Context context, PrivateFile file, Runnable failure) {
        super(context);
        this.failure = failure;
        setBackgroundColor(Color.BLACK);
        controls = new MediaController(context);
        controls.setMediaPlayer(this);
        controls.setAnchorView(this);
        surface = new SurfaceView(context);
        surface.setSecure(true);
        addView(surface, new LayoutParams(-1, -1, Gravity.CENTER));
        label = new TextView(context);
        label.setGravity(Gravity.CENTER);
        label.setTextColor(Color.WHITE);
        label.setText("Preparing media…");
        addView(label, -1, -1);
        setOnClickListener(v -> { if (ready) controls.show(3200); });
        surface.getHolder().addCallback(new SurfaceHolder.Callback() {
            public void surfaceCreated(SurfaceHolder holder) {
                if (!closed) player.setDisplay(holder);
            }
            public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) { }
            public void surfaceDestroyed(SurfaceHolder holder) {
                if (!closed) player.setDisplay(null);
            }
        });
        player.setOnErrorListener((mp, what, extra) -> { unavailable(); return true; });
        player.setOnPreparedListener(mp -> {
            if (closed) return;
            ready = true;
            label.setText(mp.getVideoWidth() > 0 ? "" : "Audio");
            resize();
            controls.show(3200);
        });
        player.setOnVideoSizeChangedListener((mp, w, h) -> resize());
        player.setOnCompletionListener(mp -> { if (ready) controls.show(3200); });
        try {
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build());
            player.setDataSource(new MediaDataSource() {
                @Override public int readAt(long pos, byte[] dst, int offset, int size) {
                    return file.readAt(pos, dst, offset, size);
                }
                @Override public long getSize() { return file.size(); }
                @Override public void close() {}
            });
            // Wait for the control's window token before showing the player.
            post(() -> { if (!closed) player.prepareAsync(); });
        } catch (Exception unsupported) { unavailable(); }
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) { resize(); }

    void hideControls() { controls.hide(); }
    void fill(boolean on) { fill = on; resize(); }
    void skip(int seconds) {
        if (ready) seekTo(Math.max(0,Math.min(getDuration(),getCurrentPosition()+1000*seconds)));
    }
    boolean speed(float rate) {
        if (!ready) return false;
        boolean playing = isPlaying();
        try {
            player.setPlaybackParams(player.getPlaybackParams().setSpeed(rate));
            return true;
        } catch (RuntimeException unavailable) { return false; }
        finally { if (!playing) pause(); }
    }

    private void resize() {
        if (!ready || getWidth() <= 0 || getHeight() <= 0) return;
        int w = player.getVideoWidth(), h = player.getVideoHeight();
        if (w <= 0 || h <= 0) return;
        float x = (float)getWidth()/w, y = (float)getHeight()/h;
        float scale = fill ? Math.max(x,y) : Math.min(x,y);
        surface.setLayoutParams(new LayoutParams(Math.round(w * scale), Math.round(h * scale), Gravity.CENTER));
    }

    private void unavailable() {
        failure.run();
        label.setText("Cannot play this format");
        release();
    }

    void release() {
        if (closed) return;
        closed = true;
        ready = false;
        controls.hide();
        player.release();
    }

    @Override public void start() { if (ready) player.start(); }
    @Override public void pause() { if (ready && player.isPlaying()) player.pause(); }
    @Override public int getDuration() { return ready ? player.getDuration() : 0; }
    @Override public int getCurrentPosition() { return ready ? player.getCurrentPosition() : 0; }
    @Override public void seekTo(int pos) { if (ready) player.seekTo(pos); }
    @Override public boolean isPlaying() { return ready && player.isPlaying(); }
    @Override public int getBufferPercentage() { return 100; }
    @Override public boolean canPause() { return ready; }
    @Override public boolean canSeekBackward() { return ready; }
    @Override public boolean canSeekForward() { return ready; }
    @Override public int getAudioSessionId() { return ready ? player.getAudioSessionId() : 0; }
}
