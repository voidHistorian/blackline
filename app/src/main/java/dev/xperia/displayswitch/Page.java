// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** SHWR Settings primitives. Keep equivalent states aligned with the shared masters. */
abstract class Page extends Activity {
    static final int BASE=0xfffcfcfb, PANEL=0xffeeefeb, DIVIDER=0xffd0d1cc,
        INK=0xff141414, SUB=0xff595957, ACCENT=INK;
    private static final Typeface MEDIUM=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    protected LinearLayout page, rootLayout;

    protected int iconRowHeight() { return 56; }

    protected ImageView glyph(int resource, int color) {
        ImageView icon=new ImageView(this);
        icon.setImageResource(resource);
        icon.setImageTintList(ColorStateList.valueOf(color));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return icon;
    }

    protected void interactive(View v, View.OnClickListener open) {
        v.setFocusable(true);
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(0x20000000),null,surface(INK,0)));
        v.setOnClickListener(open);
    }

    protected int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    protected LinearLayout column() {
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }

    protected GradientDrawable surface(int color, int radius) {
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    protected TextView text(String value, int sp, int color, boolean medium) {
        TextView t=new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (medium) t.setTypeface(MEDIUM);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setIncludeFontPadding(false);
        return t;
    }

    protected void header(String title, boolean showLogo) {
        header(title,showLogo,null);
    }

    protected void header(String title, boolean showLogo, Runnable details) {
        setTitle(title);
        LinearLayout bar=new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        View heading;
        if (showLogo) {
            ImageView logo=new ImageView(this);
            logo.setImageResource(R.drawable.wordmark);
            logo.setImageTintList(ColorStateList.valueOf(INK));
            logo.setContentDescription(title);
            logo.setScaleType(ImageView.ScaleType.FIT_START);
            heading=logo;
        } else {
            heading=text(title,32,INK,false);
        }
        heading.setAccessibilityHeading(true);
        heading.setPaddingRelative(dp(6),dp(8),dp(8),dp(8));
        bar.addView(heading,new LinearLayout.LayoutParams(0,showLogo ? dp(40) : -2,1));
        ImageButton close=new ImageButton(this,null,android.R.attr.borderlessButtonStyle);
        close.setImageResource(details == null ? R.drawable.ic_close : R.drawable.ic_settings);
        close.setImageTintList(ColorStateList.valueOf(INK));
        close.setBackground(new RippleDrawable(ColorStateList.valueOf(0x20000000),surface(PANEL,24),null));
        close.setPadding(dp(13),dp(13),dp(13),dp(13));
        close.setContentDescription(details==null ? "Close "+title : "Settings and project");
        close.setOnClickListener(v -> { if (details==null) finish(); else details.run(); });
        bar.addView(close,dp(48),dp(48));
        page.addView(bar,-1,-2);
    }

    protected LinearLayout group(String title) {
        if (title != null) {
            TextView h=text(title,14,SUB,true);
            h.setAccessibilityHeading(true);
            h.setPaddingRelative(dp(8),dp(24),0,dp(10));
            page.addView(h,-1,-2);
        }
        LinearLayout box=column();
        box.setBackground(surface(PANEL,22));
        box.setClipToOutline(true);
        LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,-2);
        if (title == null) size.topMargin=dp(16);
        page.addView(box,size);
        return box;
    }

    protected LinearLayout panel(String title) {
        LinearLayout box=group(title);
        box.setPadding(dp(20),dp(18),dp(20),dp(18));
        return box;
    }

    protected TextView note(LinearLayout parent, String copy, int top) {
        TextView t=text(copy,14,SUB,false);
        t.setPadding(0,dp(top),0,0);
        parent.addView(t,-1,-2);
        return t;
    }

    protected void row(LinearLayout group, String title, String detail, View.OnClickListener open) {
        row(group,0,title,detail,null,open);
    }

    protected void row(LinearLayout group, int icon, String title, String detail,
                       String state, View.OnClickListener open) {
        taggedRow(group,icon,title,detail,state,null,open);
    }

    protected TextView tag(String label) {
        TextView mark=text(label,11,INK,false);
        mark.setTypeface(Typeface.MONOSPACE);
        mark.setLetterSpacing(.08f);
        mark.setPadding(dp(7),dp(4),dp(7),dp(4));
        GradientDrawable outline=surface(BASE,5);
        outline.setStroke(Math.max(1,dp(1)),DIVIDER);
        mark.setBackground(outline);
        mark.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        return mark;
    }

    protected void taggedRow(LinearLayout group,int icon,String title,String detail,
                             String state,String scope,View.OnClickListener open) {
        if (group.getChildCount()>0) {
            View line=new View(this);
            line.setBackgroundColor(DIVIDER);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,Math.max(1,dp(1)/2));
            p.setMarginStart(dp(icon==0 ? 20 : 62));
            p.setMarginEnd(dp(18));
            group.addView(line,p);
        }
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int vertical=dp(icon==0 ? 16 : 13);
        row.setMinimumHeight(dp(icon==0 ? 56 : iconRowHeight()));
        row.setPaddingRelative(dp(icon==0 ? 20 : 14),vertical,dp(open==null ? 20 : 12),vertical);
        if (icon!=0) {
            ImageView symbol=glyph(icon,INK);
            symbol.setPadding(dp(7),dp(7),dp(7),dp(7));
            LinearLayout.LayoutParams bounds=new LinearLayout.LayoutParams(dp(36),dp(36));
            bounds.setMarginEnd(dp(12));
            row.addView(symbol,bounds);
        }
        LinearLayout words=column();
        if (scope!=null) {
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);
            p.bottomMargin=dp(6);
            words.addView(tag(scope),p);
        }
        words.addView(text(title,17,INK,true),-1,-2);
        if (detail!=null) note(words,detail,3).setPaddingRelative(0,dp(3),open==null ? 0 : dp(8),0);
        boolean inline=state!=null && state.length()<=12 &&
            getResources().getConfiguration().screenWidthDp>=350 &&
            getResources().getConfiguration().fontScale<=1.15f;
        if (state!=null && !inline) note(words,state,4);
        row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        if (inline) {
            TextView label=text(state,14,"On".equals(state) ? ACCENT : SUB,true);
            label.setPaddingRelative(dp(4),0,dp(4),0);
            row.addView(label);
        }
        if (open!=null) {
            interactive(row,open);
            ImageView arrow=glyph(R.drawable.ic_next,SUB);
            row.addView(arrow,dp(24),dp(24));
        }
        group.addView(row,-1,-2);
    }

    protected Button action(LinearLayout parent, String label, boolean primary, View.OnClickListener onClick) {
        Button b=new Button(this,null,android.R.attr.borderlessButtonStyle);
        b.setText(label);
        b.setAllCaps(false);
        b.setLetterSpacing(0);
        b.setTextSize(15);
        b.setTextColor(primary ? BASE : INK);
        b.setStateListAnimator(null);
        b.setMinHeight(dp(50));
        b.setPadding(dp(10),dp(10),dp(10),dp(10));
        if (primary) b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x30000000),
                surface(INK,15),null));
        b.setOnClickListener(onClick);
        b.setFilterTouchesWhenObscured(true);
        LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,-2);
        size.topMargin=dp(primary ? 14 : 6);
        parent.addView(b,size);
        return b;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setBackgroundDrawable(surface(BASE,0));
        ScrollView scroll=new ScrollView(this);
        scroll.setId(android.R.id.list);
        page=column();
        int pad=Math.max(dp(18),(getResources().getDisplayMetrics().widthPixels-dp(540))/2);
        page.setPadding(pad,dp(18),pad,dp(28));
        scroll.addView(page,-1,-2);
        rootLayout=column();
        rootLayout.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(rootLayout);
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            // Android 15+ draws under system bars. The content frame also hosts the
            // replacement browser layout and fullscreen video, so inset it once.
            View root=findViewById(android.R.id.content);
            root.setOnApplyWindowInsetsListener((view,insets) -> {
                android.graphics.Insets safe=insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(safe.left,safe.top,safe.right,safe.bottom);
                return WindowInsets.CONSUMED;
            });
            root.requestApplyInsets();
        }
    }
}
