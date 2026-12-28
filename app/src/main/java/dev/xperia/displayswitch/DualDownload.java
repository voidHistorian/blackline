// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.IOException;
import java.net.URL;

public final class DualDownload extends Page {
    private EditText link;
    private android.widget.ProgressBar progress;
    private TextView heading, detail, prior;
    private Button sample, both, single;
    private SplitTransfer running;
    private String lastSample;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        header("Dual download", false);
        LinearLayout box = panel(null);
        box.addView(text("Direct HTTPS link", 17, INK, true));
        link = new EditText(this);
        link.setSingleLine();
        link.setTextSize(16);
        link.setTextColor(INK);
        link.setHintTextColor(SUB);
        link.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        link.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        link.setSaveEnabled(false);
        link.setHint("https://…");
        link.setBackground(surface(BASE,14));
        link.setPaddingRelative(dp(14),dp(10),dp(14),dp(10));
        link.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE
                | android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        link.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_network,0,0,0);
        link.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(SUB));
        link.setCompoundDrawablePadding(dp(10));
        link.setMinHeight(dp(52));
        LinearLayout.LayoutParams inputSize = new LinearLayout.LayoutParams(-1,-2);
        inputSize.topMargin = dp(12);
        box.addView(link,inputSize);
        sample = action(box, "Use 10 MiB sample", false, v -> {
            link.setText(SplitTransfer.SAMPLE);
            link.setSelection(0);
            heading.setText("OVHcloud sample");
            detail.setText("Temporary test file. Uses up to 2 MiB of mobile data plus overhead in dual mode.");
        });
        LinearLayout results = panel(null);
        results.addView(heading = text("Ready", 22, INK, true));
        heading.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        progress = new android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        progress.setVisibility(View.GONE);
        results.addView(progress,-1,dp(18));
        detail = note(results, "Use a public link with range support. Allow space for two copies of the file.", 8);
        link.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {}
            public void afterTextChanged(android.text.Editable s) {
                if (running != null) return;
                heading.setText("Ready");
                detail.setText("Use a public link with range support. Allow space for two copies of the file.");
                prior.setVisibility(View.GONE);
            }
        });
        prior = note(results, "", 10);
        prior.setVisibility(View.GONE);
        both = action(results, "Download with both", true, v -> {
            if (running == null) start(true);
            else stop();
        });
        single = action(results, "Wi-Fi only", false, v -> start(false));
        note(page, "Dual mode sends the link over Wi-Fi and mobile data. The server sees both IPs. "
                + "Mobile can carry up to half the file, capped at 32 MiB plus overhead. Charges may apply.", 16);
        note(page, "Keep this page open. Files go to Downloads. The sample is discarded. "
                + "Try Wi-Fi only first to see whether both connections help.", 12);
    }

    private void busy(boolean on) {
        page.setKeepScreenOn(on);
        progress.setVisibility(on ? View.VISIBLE : View.GONE);
        progress.setIndeterminate(on);
        if (on) {
            getSystemService(android.view.inputmethod.InputMethodManager.class)
                    .hideSoftInputFromWindow(link.getWindowToken(),0);
        }
        both.setText(on ? "Cancel" : "Download with both");
        single.setVisibility(on ? View.GONE : View.VISIBLE);
        sample.setEnabled(!on);
        link.setEnabled(!on);
    }

    private void start(boolean dual) {
        if (running != null) return;
        try {
            URL url = FileRanges.parse(link.getText().toString());
            boolean test = SplitTransfer.SAMPLE.equals(url.toExternalForm());
            String label = dual ? "Wi-Fi + mobile" : "Wi-Fi only";
            final int attempt = ++generation;
            SplitTransfer job = new SplitTransfer(this, url, dual, (wifi, cell, size) -> {
                runOnUiThread(() -> {
                    if (running == null || attempt != generation) return;
                    int percent = (int)((wifi + cell) * 100.0 / size);
                    progress.setIndeterminate(false);
                    progress.setProgress(percent);
                    heading.setText(label + "  ·  " + percent + "%");
                    detail.setText(SplitTransfer.breakdown(wifi, cell));
                });
            });
            running = job;
            prior.setVisibility(test && lastSample != null ? View.VISIBLE : View.GONE);
            if (lastSample != null) prior.setText("Previous sample\n" + lastSample);
            heading.setText("Checking link…");
            detail.setText(label);
            busy(true);
            new Thread(() -> {
                try {
                    String report = job.download();
                    runOnUiThread(() -> {
                        if (running != job) return;
                        if (test) lastSample = label + "  ·  " + report.split("\n")[0];
                        complete(label, report);
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        if (running == job) complete("Download stopped", job.stage + " · " + explain(e)
                                + "\n" + job.status());
                    });
                }
            }, "Wi-Fi download").start();
        } catch (IOException | RuntimeException e) {
            complete("Check setup", explain(e));
        }
    }

    private int generation;

    private String explain(Exception e) {
        // Never surface a connection exception containing the URL, address or bearer token.
        if (e.getClass() == IOException.class && e.getStackTrace().length > 0
                && (e.getStackTrace()[0].getClassName().equals(SplitTransfer.class.getName())
                || e.getStackTrace()[0].getClassName().equals(FileRanges.class.getName()))) return e.getMessage();
        if (e instanceof java.net.SocketTimeoutException) return "Connection timed out. Try again later.";
        if (e instanceof java.net.UnknownHostException) return "Could not resolve the server name.";
        if (e instanceof javax.net.ssl.SSLException) return "Secure connection failed (" + e.getClass().getSimpleName() + ").";
        return "Request failed (" + e.getClass().getSimpleName() + "). Check the connection and direct link.";
    }

    private void complete(String title, String message) {
        running = null;
        busy(false);
        heading.setText(title);
        detail.setText(message);
    }

    private void stop() {
        if (running != null) {
            running.cancel();
            complete("Stopped", "Transfer cancelled.");
        }
    }

    @Override protected void onPause() {
        super.onPause();
        stop();
    }
}
