// SPDX-License-Identifier: GPL-3.0-only
package dev.xperia.displayswitch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.DashPathEffect;
import android.view.View;

/** Both profiles use the same panel. The dashed outline is two thirds of each axis. */
final class DisplayArtwork extends View {
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final DashPathEffect dash = new DashPathEffect(new float[]{3.5f,3.5f},0);

    DisplayArtwork(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onDraw(Canvas c) {
        float scale=Math.min(getWidth()/190f,getHeight()/110f);
        c.translate((getWidth()-190*scale)/2,(getHeight()-110*scale)/2);
        c.scale(scale,scale);
        pen.setColor(Page.INK);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(1.1f);
        c.drawRoundRect(10,16,178,88,4,4,pen);
        pen.setAlpha(50);
        for(int i=1;i<12;i++) c.drawLine(10+14*i,16,10+14*i,88,pen);
        for(int i=1;i<6;i++) c.drawLine(10,16+12*i,178,16+12*i,pen);
        pen.setColor(Page.INK);
        pen.setStrokeWidth(1.4f);
        pen.setPathEffect(dash);
        c.drawRect(38,28,150,76,pen);
        pen.setPathEffect(null);
        c.drawLine(4,16,16,16,pen);
        c.drawLine(10,10,10,22,pen);
        c.drawLine(172,88,184,88,pen);
        c.drawLine(178,82,178,94,pen);
        c.drawLine(10,95,10,101,pen);
        c.drawLine(10,101,178,101,pen);
        c.drawLine(178,95,178,101,pen);
        pen.setStyle(Paint.Style.FILL);
        c.drawCircle(94,52,4,pen);
    }
}
