// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.res.ColorStateList;
import android.view.Gravity;
import android.webkit.WebView;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Locale;
import java.util.function.Consumer;

/** Session-only transport. Poll playback state only while the user has this panel open. */
final class WebMediaControls extends LinearLayout {
    private final Page page;
    private WebView web;
    private final Consumer<String> notice;
    private final TextView elapsed, length, play, mute, rate, loop, captions, fit, rewind, forward;
    private final SeekBar seek;
    private final Runnable tick = () -> send("state",0);
    private String script;
    private int generation;
    private boolean dragging;
    private double duration, speed = 1;
    private static final double[] SPEEDS = {.5,.75,1,1.25,1.5,1.75,2,2.5,3};

    WebMediaControls(Page page, WebView web, Consumer<String> notice) {
        super(page);
        this.page = page;
        this.web = web;
        this.notice = notice;
        setVisibility(GONE);
        setOrientation(VERTICAL);
        setBackgroundColor(Page.PANEL);
        setPadding(page.dp(8),0,page.dp(8),0);
        LinearLayout timeline = row();
        elapsed = page.text("0:00",12,Page.SUB,true);
        length = page.text("—",12,Page.SUB,true);
        timeline.addView(elapsed);
        seek = new SeekBar(page);
        seek.setMax(1000);
        seek.setContentDescription("Playback position");
        seek.setProgressTintList(ColorStateList.valueOf(Page.ACCENT));
        seek.setThumbTintList(ColorStateList.valueOf(Page.ACCENT));
        timeline.addView(seek,new LayoutParams(0,page.dp(44),1));
        timeline.addView(length);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar b) { dragging = true; }
            public void onProgressChanged(SeekBar b, int p, boolean user) {
                if (user) {
                    elapsed.setText(time(duration * p / 1000));
                    if (!dragging) send("seek",p);
                }
            }
            public void onStopTrackingTouch(SeekBar b) { dragging = false; send("seek",b.getProgress()); }
        });
        LinearLayout main = row();
        rewind = button(main,"−10 s",() -> send("skip",-10),true);
        play = button(main,"Play",() -> send("play",0),true);
        play.setBackground(page.surface(Page.ACCENT,24));
        play.setTextColor(Page.BASE);
        forward = button(main,"+10 s",() -> send("skip",10),true);
        mute = button(main,"Mute",() -> send("mute",0),true);
        HorizontalScrollView rail = new HorizontalScrollView(page);
        LinearLayout extra = new LinearLayout(page);
        rail.addView(extra);
        addView(rail,-1,-2);
        rate = button(extra,"1×",this::chooseSpeed,false);
        loop = button(extra,"Loop",() -> send("loop",0),false);
        captions = button(extra,"CC",() -> send("captions",0),false);
        fit = button(extra,"Fill",() -> send("fit",0),false);
        button(extra,"Site controls",() -> send("controls",0),false);
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(page);
        row.setGravity(Gravity.CENTER_VERTICAL);
        addView(row,-1,-2);
        return row;
    }

    private TextView button(LinearLayout row, String title, Runnable action, boolean stretch) {
        TextView v = page.text(title,14,Page.INK,true);
        v.setGravity(Gravity.CENTER);
        if (!stretch) v.setPadding(page.dp(14),0,page.dp(14),0);
        v.setMinWidth(page.dp(48));
        v.setFilterTouchesWhenObscured(true);
        v.setOnClickListener(view -> action.run());
        row.addView(v,new LayoutParams(stretch ? 0 : -2,page.dp(48),stretch ? 1 : 0));
        return v;
    }

    private void chooseSpeed() {
        PopupMenu menu = new PopupMenu(page,rate);
        for (int i = 0; i < SPEEDS.length; i++)
            menu.getMenu().add(0,i,0,label(SPEEDS[i])).setCheckable(true).setChecked(SPEEDS[i] == speed);
        menu.setOnMenuItemClickListener(item -> { send("rate",SPEEDS[item.getItemId()]); return true; });
        menu.show();
    }

    void bind(WebView tab) {
        close();
        web = tab;
    }

    void close() {
        ++generation;
        dragging = false;
        removeCallbacks(tick);
        setVisibility(GONE);
    }

    private boolean prepare() {
        if (script == null) {
            StringBuilder source = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    getResources().openRawResource(R.raw.player),java.nio.charset.StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null;) source.append(line).append('\n');
                script = source.toString();
            } catch (IOException e) { notice.accept("Player controls unavailable"); return false; }
        }
        return true;
    }

    void cinema(String command, double value, Consumer<JSONArray> callback) {
        if (!prepare()) return;
        web.evaluateJavascript("(" + script + ")(" + JSONObject.quote(command) + "," + value + ")", result -> {
            try {
                if (result != null && result.length() <= 512) {
                    JSONArray state = new JSONArray(result);
                    if (state.optBoolean(8)) { callback.accept(state); return; }
                }
            } catch (JSONException invalid) { /* Embedded player with no accessible video. */ }
            callback.accept(null);
        });
    }

    void toggle() {
        if (getVisibility() == VISIBLE) { close(); return; }
        if (!prepare()) return;
        setVisibility(VISIBLE);
        send("state",0);
    }

    private void send(String command, double value) {
        if (getVisibility() != VISIBLE) return;
        removeCallbacks(tick);
        int request = ++generation;
        web.evaluateJavascript("(" + script + ")(" + JSONObject.quote(command) + "," + value + ")", result -> {
            if (request != generation) return;
            try {
                if (result == null || result.length() > 512) throw new JSONException("No player");
                update(new JSONArray(result));
                postDelayed(tick,600);
            } catch (JSONException invalid) {
                close();
                notice.accept("Start audio or video on the page first. Embedded players may need their own controls.");
            }
        });
    }

    private static String label(double n) {
        return (n == (int)n ? Integer.toString((int)n) : Double.toString(n)) + "×";
    }

    private static String time(double seconds) {
        long t = Math.max(0,(long)seconds);
        return (t >= 3600 ? (t/3600) + ":" : "")
            + String.format(Locale.ROOT,t >= 3600 ? "%02d:%02d" : "%d:%02d",t/60%60,t%60);
    }

    private void update(JSONArray state) throws JSONException {
        double position = state.getDouble(0);
        duration = state.getDouble(1);
        boolean canSeek = duration > 0;
        if (!dragging) {
            seek.setProgress(canSeek ? (int)(1000 * position / duration) : 0);
            elapsed.setText(time(position));
        }
        for (TextView b : new TextView[]{rewind,forward}) {
            b.setEnabled(canSeek);
            b.setAlpha(canSeek ? 1f : .45f);
        }
        seek.setEnabled(canSeek);
        length.setText(canSeek ? time(duration) : "—");
        play.setText(state.getBoolean(2) ? "Play" : "Pause");
        mute.setText(state.getBoolean(3) ? "Unmute" : "Mute");
        speed = state.getDouble(4);
        rate.setText(label(speed));
        rate.setTextColor(Page.ACCENT);
        loop.setText(state.getBoolean(5) ? "Loop on" : "Loop off");
        captions.setVisibility(state.getInt(6) > 0 ? VISIBLE : GONE);
        captions.setText(state.getInt(7) > 0 ? "CC " + state.getInt(7) : "CC off");
        fit.setVisibility(state.getBoolean(8) ? VISIBLE : GONE);
        fit.setText(state.getBoolean(9) ? "Fit" : "Fill");
    }
}
