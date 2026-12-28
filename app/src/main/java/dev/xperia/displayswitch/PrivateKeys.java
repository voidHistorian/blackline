// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

/** Session-only input for app fields. Never attaches to web content or registers as an IME. */
final class PrivateKeys extends LinearLayout {
    static final class Field extends EditText {
        private boolean local;
        Field(Page page) { super(page); }
        @Override public InputConnection onCreateInputConnection(EditorInfo info) {
            return local ? null : super.onCreateInputConnection(info);
        }
        @Override public boolean onCheckIsTextEditor() {
            return !local && super.onCheckIsTextEditor();
        }
        @Override public boolean onTextContextMenuItem(int id) {
            return !local && super.onTextContextMenuItem(id);
        }
        @Override public boolean onDragEvent(android.view.DragEvent event) {
            return !local && super.onDragEvent(event);
        }
    }

    private final Page page;
    private final Field address, find;
    private final View bar;
    private final Runnable submit;
    private final InputMethodManager ime;
    private Field target;
    private boolean symbols, shift;

    PrivateKeys(Page page, Field address, Field find, View bar, Runnable submit) {
        super(page);
        this.page=page;
        this.address=address;
        this.find=find;
        this.bar=bar;
        this.submit=submit;
        ime=page.getSystemService(InputMethodManager.class);
        setOrientation(VERTICAL);
        setBackgroundColor(Page.PANEL);
        setPadding(page.dp(2),page.dp(4),page.dp(2),page.dp(6));
        setVisibility(GONE);
        for (Field f : new Field[]{address,find}) {
            f.setOnFocusChangeListener((v,focused) -> {
                if (focused && enabled()) reveal(f);
                else if (!focused && target==f) hide();
            });
            f.setOnClickListener(v -> { if (enabled()) reveal(f); });
        }
    }

    boolean enabled() { return address.local; }

    void enable(boolean on) {
        hide();
        for (Field f : new Field[]{address,find}) {
            ime.hideSoftInputFromWindow(f.getWindowToken(),0);
            f.clearFocus();
            f.local=on;
            f.setLongClickable(!on);
            f.setShowSoftInputOnFocus(!on);
            ime.restartInput(f);
        }
    }

    void focus(Field field) {
        field.requestFocus();
        if (enabled() && target!=field) reveal(field);
        if (!enabled()) field.post(() -> {
            if (field.hasFocus() && !enabled()) ime.showSoftInput(field,InputMethodManager.SHOW_IMPLICIT);
        });
    }

    void hide() {
        target=null;
        symbols=shift=false;
        setVisibility(GONE);
        bar.setVisibility(VISIBLE);
    }

    private void reveal(Field f) {
        ime.hideSoftInputFromWindow(f.getWindowToken(),0);
        target=f;
        bar.setVisibility(GONE);
        setVisibility(VISIBLE);
        layoutKeys();
    }

    private void layoutKeys() {
        removeAllViews();
        String[] lines=symbols ? new String[]{"1234567890","@#$%&-+()","!?:;='\"_~","[]{}<>\\^|*`"}
                : new String[]{"qwertyuiop","asdfghjkl","zxcvbnm"};
        for (int i=0;i<lines.length;i++) {
            LinearLayout row=row();
            if (i==2 && !symbols) key(row,"⇧","Shift",1.5f,() -> { shift=!shift; layoutKeys(); });
            String chars=shift ? lines[i].toUpperCase(Locale.ROOT) : lines[i];
            for (int j=0;j<chars.length();j++) {
                String c=chars.substring(j,j+1);
                key(row,c,c,1,() -> type(c));
            }
            if (i==lines.length-1) key(row,"⌫","Delete",1.5f,() -> type(""));
        }
        LinearLayout last=row();
        key(last,symbols?"ABC":"123","Switch layout",1.5f,() -> { symbols=!symbols; shift=false; layoutKeys(); });
        for (String c:new String[]{"/",","," ","."})
            key(last,c.equals(" ")?"Space":c,c.equals(" ")?"Space":c,c.equals(" ")?3:1,() -> type(c));
        key(last,target==address?"Go":"Find",target==address?"Go":"Next match",1.6f,submit);
    }

    private LinearLayout row() {
        LinearLayout row=new LinearLayout(page);
        addView(row,-1,-2);
        return row;
    }

    private void key(LinearLayout row,String label,String description,float weight,Runnable action) {
        TextView key=page.text(label,label.length()>1?14:18,Page.INK,false);
        key.setContentDescription(description);
        key.setGravity(Gravity.CENTER);
        key.setBackground(page.surface(Page.BASE,7));
        key.setFilterTouchesWhenObscured(true);
        page.interactive(key,v -> { if (target!=null && target.hasFocus()) action.run(); });
        key.setFocusable(false);
        LayoutParams size=new LayoutParams(0,page.dp(getResources().getConfiguration().screenHeightDp<500?38:50),weight);
        size.setMargins(page.dp(2),page.dp(3),page.dp(2),page.dp(3));
        row.addView(key,size);
    }

    private void type(String value) {
        int a=target.getSelectionStart(), b=target.getSelectionEnd();
        if (a<0 || b<0) return;
        int start=Math.min(a,b);
        if (value.isEmpty() && a==b && a>0)
            start=Character.offsetByCodePoints(target.getText(),a,-1);
        target.getText().replace(start,Math.max(a,b),value);
        if (shift) { shift=false; layoutKeys(); }
    }
}
