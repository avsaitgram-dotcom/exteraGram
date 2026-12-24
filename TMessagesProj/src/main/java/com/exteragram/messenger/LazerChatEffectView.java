package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Лёгкий оверлей фона чата: 40 точек, без аллокаций в onDraw, около 30 кадров в секунду. */
public class LazerChatEffectView extends View {

    private static final int COUNT = 40;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] x = new float[COUNT];
    private final float[] y = new float[COUNT];
    private final float[] speed = new float[COUNT];

    public LazerChatEffectView(Context context) {
        super(context);
        final java.util.Random random = new java.util.Random(7);
        for (int i = 0; i < COUNT; i++) {
            x[i] = random.nextFloat();
            y[i] = random.nextFloat();
            speed[i] = 0.4f + random.nextFloat();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final int effect = LazerExtraConfig.getLazerChatEffect();
        if (effect <= 0 || !LazerStyle.getLazerVisuals()) return;
        final long now = android.os.SystemClock.uptimeMillis();
        for (int i = 0; i < COUNT; i++) {
            float px = x[i] * getWidth();
            float py = y[i] * getHeight();
            if (effect == 1) {
                py = (py + now * 0.03f * speed[i]) % Math.max(1, getHeight());
                paint.setColor(0xB0FFFFFF);
            } else if (effect == 2) {
                final int alpha = 60 + (int) (150 * Math.abs(Math.sin(now * 0.001 * speed[i] + i)));
                paint.setColor((alpha << 24) | 0x00FFE08A);
            } else {
                px = (px + now * 0.015f * speed[i]) % Math.max(1, getWidth());
                paint.setColor(i % 2 == 0 ? 0x90FF2D55 : 0x9000E5FF);
            }
            canvas.drawCircle(px, py, dp(1) + speed[i] * dp(1), paint);
        }
        postInvalidateDelayed(33);
    }
}
