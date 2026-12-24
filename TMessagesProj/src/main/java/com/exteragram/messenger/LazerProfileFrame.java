package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.view.View;

/** Рамка и свечение внутри границ аватара: клики и открытие фото не меняются. */
public final class LazerProfileFrame {

    private static final int[] COLORS = {0xFFFF2D55, 0xFF2AABEE, 0xFFFFC53D};
    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF rect = new RectF();

    private LazerProfileFrame() {}

    public static void draw(Canvas canvas, View view, float radius) {
        final boolean frame = LazerProfileConfig.getLazerProfileFrameEnabled();
        final boolean glow = LazerProfileConfig.getLazerProfileGlow();
        if (!LazerStyle.getLazerVisuals() || (!frame && !glow)) return;
        final int style = Math.max(0, Math.min(3, LazerProfileConfig.getLazerProfileFrameStyle()));
        final float width = dp(Math.max(1, Math.min(6, LazerProfileConfig.getLazerProfileFrameWidth())));
        paint.setStyle(Paint.Style.STROKE);
        paint.setShader(style == 3 ? new SweepGradient(view.getWidth() / 2f, view.getHeight() / 2f,
                new int[]{COLORS[0], COLORS[1], COLORS[2], COLORS[0]}, null) : null);
        final int color = style == 3 ? 0xFFFFFFFF : COLORS[style];
        if (glow) {
            for (int i = 3; i >= 1; i--) {
                stroke(canvas, view, radius, width * (i + 1), color, 0x30);
            }
        }
        if (frame) stroke(canvas, view, radius, width, color, 0xFF);
        paint.setShader(null);
    }

    private static void stroke(Canvas canvas, View view, float radius, float width, int color, int alpha) {
        paint.setColor(color);
        paint.setAlpha(alpha);
        paint.setStrokeWidth(width);
        rect.set(width / 2f, width / 2f, view.getWidth() - width / 2f, view.getHeight() - width / 2f);
        final float r = Math.max(0, radius - width / 2f);
        canvas.drawRoundRect(rect, r, r, paint);
    }
}
