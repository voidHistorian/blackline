// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;

import java.io.IOException;
import java.net.URL;
import java.util.Locale;

/** One in-app session. No browsing intent receiver, JavaScript bridge or external viewer. */
public final class PrivateBrowser extends Page {
    private final BrowserSession session = new BrowserSession();
    private FrameLayout content;
    private LinearLayout chrome, bar;
    private View welcome;
    private Cinema full;
    private WebChromeClient.CustomViewCallback fullscreen;
    private PrivateKeys.Field address;
    private ProgressBar progress;
    private TextView status;
    private final class Tab extends WebView {
        volatile String site = "";
        Tab() { super(PrivateBrowser.this); }
    }
    private Tab web;
    private final java.util.ArrayDeque<Tab> parents = new java.util.ArrayDeque<>();
    private TextView tabCount, findCount;
    private PrivateKeys keys;
    private ImageButton folder, shield;
    private WebMediaControls media;
    private LinearLayout findBar;
    private PrivateKeys.Field find;
    private final java.util.concurrent.FutureTask<AdRules> rules = new java.util.concurrent.FutureTask<>(
            () -> new AdRules(getResources().openRawResource(R.raw.ad_domains)));
    private final java.util.Set<String> exceptions = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final java.util.concurrent.atomic.AtomicInteger blocked = new java.util.concurrent.atomic.AtomicInteger();
    private volatile String activeHost = "";
    private volatile boolean filterFailed;
    private volatile AdRules.Level level;
    private TextView blockingHint, keyboardStatus;
    private android.content.SharedPreferences browserSettings;
    private PrivateFile temporary;
    private BrowserTransfer transfer;
    private SessionPlayer player;
    private AlertDialog dialog;
    private boolean closed;
    private int sequence;

    @Override protected void onCreate(Bundle state) {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        super.onCreate(null);
        if (state != null) { finish(); return; }
        try {
            session.begin(this);
            build();
            if (android.os.Build.VERSION.SDK_INT >= 33)
                getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                        android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::back);
        } catch (RuntimeException unavailable) {
            Toast.makeText(this, "Private browsing unavailable", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void build() {
        browserSettings = getSharedPreferences("browser_settings",MODE_PRIVATE);
        level = AdRules.Level.saved(browserSettings.getString("blocking",null));
        new Thread(rules,"Local ad rules").start();
        chrome = column();
        chrome.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        chrome.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        chrome.setSaveFromParentEnabled(false);
        setContentView(chrome);
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(8),dp(8),dp(4),dp(8));
        tabCount = text("",14,INK,true);
        tabCount.setGravity(Gravity.CENTER);
        tabCount.setBackground(surface(PANEL,12));
        tabCount.setVisibility(View.GONE);
        tabCount.setFilterTouchesWhenObscured(true);
        tabCount.setOnClickListener(v -> closeTab());
        top.addView(tabCount,dp(48),dp(48));
        address = new PrivateKeys.Field(this);
        address.setTextSize(16);
        address.setSingleLine(true);
        address.setHint("Search or URL");
        address.setHintTextColor(SUB);
        address.setTextColor(INK);
        address.setSelectAllOnFocus(true);
        address.setBackground(surface(PANEL,24));
        address.setPaddingRelative(dp(14),0,dp(12),0);
        address.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.browser_mask,0,0,0);
        address.setCompoundDrawableTintList(ColorStateList.valueOf(ACCENT));
        address.setCompoundDrawablePadding(dp(8));
        address.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        address.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
                | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        address.setSaveEnabled(false);
        address.setOnEditorActionListener((v, action, key) -> {
            if (key != null && key.getAction() != android.view.KeyEvent.ACTION_DOWN) return true;
            go(); return true;
        });
        top.addView(address, new LinearLayout.LayoutParams(0,dp(48),1));
        icon(top, R.drawable.browser_back, "Go", v -> go(), false).setRotation(180);
        shield = icon(top,R.drawable.browser_shield,"Blocking and page tools",v -> tools(),false);
        shield.setImageTintList(ColorStateList.valueOf(ACCENT));
        icon(top, R.drawable.ic_close, "End private session", v -> finish(), false);
        progress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(ColorStateList.valueOf(ACCENT));
        chrome.addView(progress,-1,dp(2));
        progress.setVisibility(View.INVISIBLE);
        content = new FrameLayout(this);
        chrome.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        web = new Tab();
        content.addView(web,-1,-1);
        buildFindBar();
        configure(web);
        LinearLayout intro = column();
        intro.setGravity(Gravity.CENTER);
        int inset = dp(20);
        intro.setPadding(inset,dp(24),inset,dp(24));
        ImageView mask = glyph(R.drawable.browser_mask,ACCENT);
        mask.setBackground(surface(PANEL,36));
        mask.setPadding(dp(16),dp(16),dp(16),dp(16));
        intro.addView(mask,dp(72),dp(72));
        TextView title = text("Private browser",29,INK,false);
        title.setAccessibilityHeading(true);
        title.setPadding(0,dp(16),0,dp(10));
        intro.addView(title);
        TextView privacy = text("Leaving closes your pages and clears temporary files. Saved downloads stay on this phone.",15,SUB,false);
        privacy.setGravity(Gravity.CENTER);
        privacy.setLineSpacing(dp(3),1);
        privacy.setPadding(dp(10),0,dp(10),dp(18));
        intro.addView(privacy,-1,-2);
        LinearLayout protection = new LinearLayout(this);
        protection.setGravity(Gravity.CENTER_VERTICAL);
        protection.setPaddingRelative(dp(16),dp(16),dp(12),dp(16));
        protection.setBackground(surface(PANEL,22));
        protection.setClipToOutline(true);
        protection.addView(glyph(R.drawable.browser_shield,ACCENT),dp(24),dp(24));
        LinearLayout words = column();
        words.setPaddingRelative(dp(12),0,dp(8),0);
        words.addView(text("Ad and tracker blocking",16,INK,true));
        blockingHint = note(words,"",4);
        protection.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        protection.addView(glyph(R.drawable.ic_next,SUB),dp(24),dp(24));
        interactive(protection,v -> chooseLevel());
        intro.addView(protection,-1,-2);
        updateLevelLabel();
        keyboardStatus = text("In-app keyboard · Off",15,INK,true);
        keyboardStatus.setGravity(Gravity.CENTER);
        keyboardStatus.setMinimumHeight(dp(48));
        keyboardStatus.setFilterTouchesWhenObscured(true);
        interactive(keyboardStatus,v -> keyboardChoice());
        intro.addView(keyboardStatus,-1,-2);
        Button start = action(intro,"Search or enter address",true,v -> {
            keys.focus(address);
        });
        start.setCompoundDrawablesRelativeWithIntrinsicBounds(0,0,R.drawable.ic_next,0);
        start.setCompoundDrawableTintList(ColorStateList.valueOf(BASE));
        start.setPaddingRelative(dp(35),dp(10),dp(11),dp(10));
        TextView disclosure = note(intro,"Searches go to DuckDuckGo. Sites and your network can still see activity.",16);
        disclosure.setGravity(Gravity.CENTER);
        disclosure.setLineSpacing(dp(2),1);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addOnLayoutChangeListener((view,l,t,r,b,oldL,oldT,oldR,oldB) -> {
            int pad = Math.max(dp(20),(r-l-dp(460))/2);
            if (intro.getPaddingLeft()!=pad) intro.setPadding(pad,dp(24),pad,dp(24));
        });
        scroll.addView(intro);
        content.addView(welcome=scroll,-1,-1);
        status = text("",14,ACCENT,true);
        status.setPadding(dp(16),dp(10),dp(16),dp(10));
        status.setVisibility(View.GONE);
        status.setOnClickListener(v -> { if (transfer != null) stopTransfer(); else status.setVisibility(View.GONE); });
        chrome.addView(status,-1,-2);
        media = new WebMediaControls(this,web,this::notice);
        chrome.addView(media,-1,-2);
        bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER);
        bar.setBackgroundColor(PANEL);
        chrome.addView(top,-1,-2);
        chrome.addView(bar,-1,dp(54));
        icon(bar,R.drawable.browser_back,"Back",v -> back(),true);
        icon(bar,R.drawable.browser_back,"Forward",v -> { if (web.canGoForward()) web.goForward(); },true).setRotation(180);
        icon(bar,R.drawable.browser_reload,"Reload",v -> { if (web.getUrl() != null) web.reload(); },true);
        icon(bar,R.drawable.browser_play,"Media controls",v -> { closeFind(); media.toggle(); },true);
        icon(bar,R.drawable.browser_download,"Download current address",v -> {
            String url = address.hasFocus() ? address.getText().toString().trim() : web.getUrl();
            choose(url);
        },true);
        folder = icon(bar,R.drawable.browser_folder,"Temporary file",v -> showFile(),true);
        keys = new PrivateKeys(this,address,find,bar,
                () -> { if (find.hasFocus()) web.findNext(true); else go(); });
        chrome.addView(keys,-1,-2);
        chrome.setFocusableInTouchMode(true);
        chrome.requestFocus();
    }

    private ImageButton icon(LinearLayout parent, int id, String label, View.OnClickListener click, boolean stretch) {
        ImageButton b = new ImageButton(this,null,android.R.attr.borderlessButtonStyle);
        b.setImageResource(id);
        b.setImageTintList(ColorStateList.valueOf(INK));
        b.setContentDescription(label);
        b.setFilterTouchesWhenObscured(true);
        b.setOnClickListener(click);
        parent.addView(b,new LinearLayout.LayoutParams(stretch ? 0 : dp(48),dp(48),stretch ? 1 : 0));
        return b;
    }

    private void go() {
        String url = PrivateFile.address(address.getText().toString());
        if (url == null) { notice("Enter a valid HTTPS address or search."); return; }
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(address.getWindowToken(),0);
        keys.hide();
        chrome.requestFocus();
        web.loadUrl(url);
    }

    private void notice(String text) {
        if (closed || transfer != null) return;
        status.setText(text);
        status.setVisibility(View.VISIBLE);
    }

    @SuppressWarnings("deprecation")
    private void configure(Tab tab) {
        WebView.setWebContentsDebuggingEnabled(false);
        tab.setBackgroundColor(BASE);
        tab.setSaveEnabled(false);
        tab.setSaveFromParentEnabled(false);
        WebSettings s = tab.getSettings();
        s.setAllowContentAccess(false);
        s.setAllowFileAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setSaveFormData(false);
        s.setSavePassword(false);
        s.setGeolocationEnabled(false);
        s.setSafeBrowsingEnabled(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setDomStorageEnabled(true);
        s.setJavaScriptEnabled(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(tab,false);
        ServiceWorkerWebSettings sw = ServiceWorkerController.getInstance().getServiceWorkerWebSettings();
        sw.setBlockNetworkLoads(true);
        sw.setAllowContentAccess(false);
        sw.setAllowFileAccess(false);
        tab.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (request.isForMainFrame() || exceptions.contains(tab.site)) return null;
                android.net.Uri uri = request.getUrl();
                if (!"https".equalsIgnoreCase(uri.getScheme()) && !"http".equalsIgnoreCase(uri.getScheme()))
                    return null;
                try {
                    if (!filterFailed && !rules.get().blocks(uri.getHost(),level)) return null;
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException unavailable) {
                    filterFailed = true;
                    runOnUiThread(() -> {
                        if (closed) return;
                        shield.setImageTintList(ColorStateList.valueOf(SUB));
                        updateLevelLabel();
                        notice("Filter unavailable. Page resources are paused. Reopen the browser.");
                    });
                }
                blocked.incrementAndGet();
                return new WebResourceResponse("text/plain","UTF-8",204,"No Content",
                        java.util.Collections.singletonMap("Cache-Control","no-store"),
                        new java.io.ByteArrayInputStream(new byte[0]));
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                return PrivateFile.web(request.getUrl().toString()) == null;
            }
            @Override public void onPageStarted(WebView v, String url, Bitmap icon) {
                tab.site = hostOf(url);
                if (closed || v != web) return;
                if (full != null) exitFull();
                media.close();
                closeFind();
                updateSite(url);
                welcome.setVisibility(View.GONE);
                if (transfer == null) status.setVisibility(View.GONE);
                address.clearFocus();
                showAddress(url);
            }
            @Override public void doUpdateVisitedHistory(WebView v, String url, boolean reload) {
                if (v == web && !closed && !address.hasFocus()) showAddress(url);
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (v == web && r.isForMainFrame()) notice("Could not load this page. Check the link and connection.");
            }
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail reason) {
                if (web == v) web = null;
                parents.remove(v);
                content.removeView(v);
                v.destroy();
                finish();
                return true;
            }
        });
        tab.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onCreateWindow(WebView from, boolean dialogWindow,
                    boolean userGesture, android.os.Message result) {
                if (!userGesture || from != web || closed || isFinishing() || !hasWindowFocus()
                        || full != null || !(result.obj instanceof WebView.WebViewTransport)) return false;
                if (parents.size() >= 3) {
                    notice("Four private tabs open. Tap the tab count to close this tab.");
                    return false;
                }
                Tab child = new Tab();
                configure(child);
                pausePage();
                closeFind();
                web.onPause();
                web.setVisibility(View.GONE);
                parents.push(web);
                content.addView(child,-1,-1);
                selectTab(child);
                ((WebView.WebViewTransport)result.obj).setWebView(child);
                result.sendToTarget();
                return true;
            }
            @Override public void onCloseWindow(WebView window) {
                if (window == web && !parents.isEmpty()) closeTab();
            }
            @Override public void onProgressChanged(WebView v, int value) {
                if (v != web || closed) return;
                progress.setProgress(value);
                progress.setVisibility(value >= 100 ? View.INVISIBLE : View.VISIBLE);
            }
            @Override public void onPermissionRequest(PermissionRequest r) { r.deny(); }
            @Override public boolean onConsoleMessage(ConsoleMessage ignored) { return true; }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<android.net.Uri[]> result,
                    FileChooserParams params) { result.onReceiveValue(null); return true; }
            @Override public void onShowCustomView(View view, CustomViewCallback callback) {
                if (tab != web || closed || full != null) { callback.onCustomViewHidden(); return; }
                fullscreen = callback;
                enterFull(view);
            }
            @Override public void onHideCustomView() { if (tab == web) exitFull(); }
        });
        tab.setFindListener((index,total,done) -> {
            if (tab == web && done) findCount.setText(total == 0 ? "0" : (index+1) + "/" + total);
        });
        tab.setDownloadListener((url, agent, disposition, mime, length) -> {
            if (tab == web && !closed) choose(url);
        });
        tab.setOnLongClickListener(v -> {
            WebView.HitTestResult hit = web.getHitTestResult();
            if (hit == null || PrivateFile.web(hit.getExtra()) == null) return false;
            choose(hit.getExtra());
            return true;
        });
    }

    private void selectTab(Tab tab) {
        keys.hide();
        chrome.requestFocus();
        web = tab;
        media.bind(tab);
        tab.setVisibility(View.VISIBLE);
        tabCount.setVisibility(parents.isEmpty() ? View.GONE : View.VISIBLE);
        tabCount.setText((parents.size()+1) + " ×");
        tabCount.setContentDescription("Close private tab " + (parents.size()+1) + " and return to previous tab");
        welcome.setVisibility(View.GONE);
        progress.setVisibility(View.INVISIBLE);
        if (transfer == null) status.setVisibility(View.GONE);
        updateSite(tab.getUrl());
        showAddress(tab.getUrl());
    }

    private void closeTab() {
        if (parents.isEmpty() || closed) return;
        exitFull();
        closeFind();
        Tab child = web;
        selectTab(parents.pop());
        content.removeView(child);
        child.destroy();
        web.onResume();
    }

    private void showAddress(String url) {
        address.setText(PrivateFile.web(url) == null ? "" : url);
        address.setSelection(0);
    }

    private void enterFull(View view) {
        media.close();
        closeFind();
        keys.hide();
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(chrome.getWindowToken(),0);
        full = new Cinema(this,view,media,this::exitFull);
        chrome.setVisibility(View.GONE);
        addContentView(full,new FrameLayout.LayoutParams(-1,-1));
        full.start();
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (!focus && full != null) full.brightness(false);
    }

    private void exitFull() {
        if (full == null) return;
        WebChromeClient.CustomViewCallback callback = fullscreen;
        full.release();
        if (player != null) { player.release(); player = null; }
        if (full.getParent() instanceof android.view.ViewGroup)
            ((android.view.ViewGroup)full.getParent()).removeView(full);
        full = null;
        fullscreen = null;
        chrome.setVisibility(View.VISIBLE);
        if (callback != null) callback.onCustomViewHidden();
    }

    private void show(AlertDialog.Builder builder) {
        if (closed || isFinishing() || dialog != null) return;
        dialog = builder.create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.setOnDismissListener(d -> { if (dialog == d) dialog = null; });
        dialog.show();
    }

    private String hostOf(String url) {
        java.net.URI uri = PrivateFile.web(url);
        return AdRules.normalize(uri == null ? null : uri.getHost());
    }

    private void updateSite(String url) {
        activeHost = web.site = hostOf(url);
        shield.setImageTintList(ColorStateList.valueOf(
                filterFailed || exceptions.contains(activeHost) ? SUB : ACCENT));
    }

    private void updateLevelLabel() {
        blockingHint.setText(filterFailed ? "Filter unavailable. Reopen the browser."
                : level.label + "  ·  On-device filtering");
        shield.setContentDescription("Blocking and page tools · " + (filterFailed ? "Unavailable" : level.label));
    }

    private void chooseLevel() {
        AdRules.Level[] levels = AdRules.Level.values();
        String[] labels = new String[levels.length];
        for (int i = 0; i < levels.length; i++)
            labels[i] = levels[i].label + "\n" + levels[i].detail;
        show(new AlertDialog.Builder(this).setTitle("Ad and tracker blocking")
                .setSingleChoiceItems(labels,level.ordinal(),(picker,index) -> {
                    picker.dismiss();
                    AdRules.Level choice = levels[index];
                    if (choice == level) return;
                    // Closing the activity kills this process. Finish this one preference write first.
                    boolean saved = browserSettings.edit().putString("blocking",choice.name()).commit();
                    level = choice;
                    updateLevelLabel();
                    if (!activeHost.isEmpty() && !exceptions.contains(activeHost)) web.reload();
                    if (!saved) Toast.makeText(this,"Could not save level for next session",Toast.LENGTH_SHORT).show();
                }).setNegativeButton("Cancel",null));
    }

    private void tools() {
        String host = activeHost;
        boolean paused = exceptions.contains(host);
        boolean canSwitch = !host.isEmpty() && !filterFailed;
        String title = filterFailed ? "Ad blocking unavailable" : "Blocked this session · " + blocked.get();
        String toggle = paused ? "Resume blocking on " : "Pause blocking on ";
        String strength = "Blocking level · " + level.label;
        String keyboard = "In-app keyboard · " + (keys.enabled() ? "On" : "Off");
        String[] items = canSwitch
                ? new String[]{strength, toggle + host, "Find on page", "Text size", keyboard, "Privacy and blocking"}
                : new String[]{strength, "Find on page", "Text size", keyboard, "Privacy and blocking"};
        show(new AlertDialog.Builder(this).setTitle(title).setItems(items,(d,i) -> {
            dialog = null;
            if (i == 0) { chooseLevel(); return; }
            int action = canSwitch ? i - 2 : i - 1;
            if (action == -1) {
                if (!host.equals(activeHost)) return;
                if (paused) exceptions.remove(host); else exceptions.add(host);
                updateSite(web.getUrl());
                web.reload();
            } else if (action == 0) {
                media.close();
                findBar.setVisibility(View.VISIBLE);
                keys.focus(find);
            } else if (action == 1) {
                int[] sizes = {80,90,100,110,125,150,175,200};
                String[] labels = new String[sizes.length];
                int selected = 2;
                for (int j=0; j<sizes.length; j++) {
                    labels[j] = sizes[j] + "%";
                    if (web.getSettings().getTextZoom() == sizes[j]) selected = j;
                }
                show(new AlertDialog.Builder(this).setTitle("Page text size")
                        .setSingleChoiceItems(labels,selected,(picker,index) -> {
                            web.getSettings().setTextZoom(sizes[index]);
                            picker.dismiss();
                        }));
            } else if (action == 2) {
                keyboardChoice();
            } else {
                show(new AlertDialog.Builder(this).setTitle("Privacy and blocking")
                        .setMessage("Blackline saves your blocking level. The blocked count and site pauses "
                                + "last for this session only. Pausing reloads the page.\n\n"
                                + "HaGeZi lists are checked on the phone. Some ads can still appear. "
                                + "Sites, search providers and your network can see activity.\n\n"
                                + "Blackline keeps no browsing log. WebView can write temporary site data. "
                                + "Closing clears the session, but a crash can leave files until next launch. "
                                + "Copies saved to Downloads stay on the phone.")
                        .setPositiveButton("Done",null));
            }
        }).setNegativeButton("Close",null));
    }

    private void keyboardChoice() {
        show(new AlertDialog.Builder(this).setTitle("In-app keyboard")
            .setMessage("Use Blackline keys for the address and Find fields this session. English letters, numbers and symbols only. No suggestions or clipboard.\n\nWebsite forms still use your system keyboard. Sites and search providers receive what you submit.")
            .setPositiveButton(keys.enabled() ? "Use system keyboard" : "Use Blackline keys",
                (d,i) -> {
                    keys.enable(!keys.enabled());
                    keyboardStatus.setText("In-app keyboard · " + (keys.enabled() ? "On" : "Off"));
                    keys.focus(findBar.getVisibility() == View.VISIBLE ? find : address);
                })
            .setNegativeButton("Cancel",null));
    }

    private void buildFindBar() {
        findBar = new LinearLayout(this);
        findBar.setGravity(Gravity.CENTER_VERTICAL);
        findBar.setPadding(dp(12),0,0,0);
        findBar.setVisibility(View.GONE);
        chrome.addView(findBar,-1,-2);
        find = new PrivateKeys.Field(this);
        find.setSingleLine(true);
        find.setSaveEnabled(false);
        find.setHint("Find on page");
        find.setTextColor(INK);
        find.setHintTextColor(SUB);
        find.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        find.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
                | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        findBar.addView(find,new LinearLayout.LayoutParams(0,dp(48),1));
        TextView count = text("",13,SUB,true);
        findBar.addView(count);
        findCount = count;
        find.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {}
            public void afterTextChanged(android.text.Editable s) {
                if (s.length() > 0) web.findAllAsync(s.toString());
                else { web.clearMatches(); count.setText(""); }
            }
        });
        find.setOnEditorActionListener((v,action,key) -> { web.findNext(true); return true; });
        icon(findBar,R.drawable.browser_back,"Previous match",v -> web.findNext(false),false);
        icon(findBar,R.drawable.browser_back,"Next match",v -> web.findNext(true),false).setRotation(180);
        icon(findBar,R.drawable.ic_close,"Close find",v -> closeFind(),false);
    }

    private void closeFind() {
        if (findBar.getVisibility() != View.VISIBLE) return;
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(find.getWindowToken(),0);
        find.setText("");
        findBar.setVisibility(View.GONE);
    }

    private void choose(String value) {
        if (closed || transfer != null || dialog != null || full != null) return;
        final URL url;
        try { url = PrivateFile.download(value); }
        catch (IOException invalid) { notice("Use a direct HTTPS file link."); return; }
        String copy = url.getHost() + "\n" + FileRanges.filename(url)
            + "\n\nTemporary keeps one file in memory up to 32 MiB. "
            + (temporary == null ? "" : "This replaces your previous temporary file. ")
            + "Save to Downloads makes a public copy with no app size limit. Stay in the browser until it finishes.";
        CheckBox awake = new CheckBox(this);
        awake.setText("Keep screen on during this transfer");
        awake.setPaddingRelative(dp(8),dp(8),dp(8),dp(8));
        show(new AlertDialog.Builder(this).setTitle("Download file?").setMessage(copy).setView(awake)
            .setPositiveButton("Temporary",(d,i) -> start(url,false,awake.isChecked()))
            .setNeutralButton("Save to Downloads",(d,i) -> start(url,true,awake.isChecked()))
            .setNegativeButton("Cancel",null));
    }

    private void start(URL url, boolean save, boolean keepAwake) {
        if (transfer != null || closed) return;
        if (!save) discard();
        String cookie = url != null && PrivateFile.sameOrigin(web.getUrl(), url)
                ? CookieManager.getInstance().getCookie(url.toExternalForm()) : null;
        int id = ++sequence;
        PrivateFile source = temporary;
        BrowserTransfer task = new BrowserTransfer(getContentResolver(), bytes -> runOnUiThread(() -> {
            if (id == sequence && transfer != null) {
                long expected = transfer.expected;
                String percent = expected > 0 ? (int)(bytes * 100.0 / expected) + "%  ·  " : "";
                status.setText(percent + String.format(Locale.getDefault(),"%.1f MiB  ·  Tap to cancel",bytes / 1048576.0));
            }
        }));
        transfer = task;
        chrome.setKeepScreenOn(keepAwake);
        status.setText("Downloading  ·  Tap to cancel");
        status.setVisibility(View.VISIBLE);
        status.setMinHeight(dp(48));
        new Thread(() -> {
            try {
                PrivateFile result;
                if (url != null) result = task.fetch(url,cookie,save);
                else { task.save(source); result = null; }
                runOnUiThread(() -> {
                    if (transfer != task || closed) {
                        if (result != null) result.erase();
                        return;
                    }
                    transfer = null;
                    chrome.setKeepScreenOn(false);
                    if (result != null) {
                        temporary = result;
                        folder.setImageTintList(ColorStateList.valueOf(ACCENT));
                        notice("Temporary file ready. Open the folder to view or save.");
                    } else notice("Saved in Downloads. This copy stays after closing.");
                });
            } catch (IOException | RuntimeException error) {
                runOnUiThread(() -> {
                    if (transfer != task || closed) return;
                    transfer = null;
                    chrome.setKeepScreenOn(false);
                    notice("Download failed. Check free space, the temporary file limit or the direct HTTPS link.");
                });
            }
        },"Private download").start();
    }

    private void stopTransfer() {
        if (transfer == null) return;
        chrome.setKeepScreenOn(false);
        transfer.cancel();
        transfer = null;
        notice("Transfer stopped");
    }

    private void discard() {
        if (temporary == null) return;
        temporary.erase();
        temporary = null;
        folder.setImageTintList(ColorStateList.valueOf(INK));
        notice("Temporary file removed");
    }

    private void showFile() {
        if (transfer != null) return;
        if (temporary == null) { notice("No temporary file. Hold a file link to download it."); return; }
        AlertDialog.Builder offer = new AlertDialog.Builder(this).setTitle("Temporary file")
            .setMessage(temporary.name + "\n" + String.format(Locale.getDefault(),"%.2f MiB",temporary.size()/1048576.0)
                    + "\n\nA saved copy in Downloads is visible outside the browser.")
            .setNeutralButton("Discard",(d,i) -> discard())
            .setPositiveButton("Save a copy",(d,i) -> start(null,true,false));
        if (temporary.type.startsWith("audio/") || temporary.type.startsWith("video/")
                || temporary.type.startsWith("image/")) {
            offer.setNegativeButton("Preview",(d,i) -> {
                dialog = null;
                preview();
            });
        } else offer.setNegativeButton("Close",null);
        show(offer);
    }

    private void preview() {
        if (temporary == null || closed || isFinishing()) return;
        View view;
        if (temporary.type.startsWith("image/")) {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(temporary.stream(),null,bounds);
            bounds.inJustDecodeBounds = false;
            bounds.inSampleSize = 1;
            while (Math.max(bounds.outWidth,bounds.outHeight) / bounds.inSampleSize > 1600)
                bounds.inSampleSize *= 2;
            Bitmap bitmap = BitmapFactory.decodeStream(temporary.stream(),null,bounds);
            if (bitmap == null) { notice("Cannot preview this image"); return; }
            ImageView picture = new ImageView(this);
            picture.setImageBitmap(bitmap);
            picture.setContentDescription("Temporary image");
            view = picture;
        } else {
            pausePage();
            view = player = new SessionPlayer(this,temporary,() -> {
                if (full != null) full.brightness(false);
            });
            if (temporary.type.startsWith("video/")) {
                enterFull(view);
                return;
            }
        }
        FrameLayout box = new FrameLayout(this);
        box.addView(view,-1,Math.min(dp(400),getResources().getDisplayMetrics().heightPixels / 2));
        show(new AlertDialog.Builder(this).setView(box).setPositiveButton("Close",null));
        if (dialog != null) dialog.setOnDismissListener(d -> {
            if (player != null) player.release();
            player = null;
            dialog = null;
        });
    }

    private void pausePage() {
        if (web != null) web.evaluateJavascript(
            "document.querySelectorAll('video,audio').forEach(e=>e.pause())",null);
    }

    @Override public void onBackPressed() { back(); }

    private void back() {
        if (full != null) exitFull();
        else if (keys != null && keys.isShown()) { keys.hide(); chrome.requestFocus(); }
        else if (findBar != null && findBar.getVisibility() == View.VISIBLE) closeFind();
        else if (media != null && media.getVisibility() == View.VISIBLE) media.close();
        else if (web != null && web.canGoBack()) web.goBack();
        else if (!parents.isEmpty()) closeTab();
        else finish();
    }

    @Override protected void onPause() {
        if (media != null) media.close();
        if (full != null) full.brightness(false);
        if (player != null) player.pause();
        if (web != null) { pausePage(); web.onPause(); }
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override protected void onSaveInstanceState(Bundle state) { /* No history or form restoration. */ }

    @Override protected void onStop() {
        super.onStop();
        if (!isFinishing()) finish();
    }

    @Override protected void onDestroy() {
        closed = true;
        if (media != null) media.close();
        if (dialog != null) dialog.dismiss();
        exitFull();
        if (player != null) player.release();
        stopTransfer();
        discard();
        while (!parents.isEmpty()) {
            Tab tab = parents.pop();
            content.removeView(tab);
            tab.destroy();
        }
        if (web != null) {
            web.stopLoading();
            web.clearHistory();
            web.clearCache(true);
            web.clearFormData();
            web.clearSslPreferences();
            CookieManager.getInstance().removeAllCookies(null);
            WebStorage.getInstance().deleteAllData();
            content.removeView(web);
            web.destroy();
            web = null;
        }
        super.onDestroy();
        session.end(getApplicationContext());
    }
}
