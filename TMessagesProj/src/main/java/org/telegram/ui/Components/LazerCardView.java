package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import androidx.annotation.NonNull;

import com.exteragram.messenger.LazerConfig;

/** LAZERGRAM: визуальная карта GRAM с балансом TON. Только на этом устройстве. */
public class LazerCardView extends View {

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint title = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint balance = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private String balanceText = "";

    public LazerCardView(Context context) {
        super(context);
        title.setColor(Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        balance.setColor(Color.WHITE);
        balance.setTypeface(Typeface.DEFAULT_BOLD);
        small.setColor(0xB3FFFFFF);
        update();
    }

    public void update() {
        balanceText = LazerConfig.lazerFormatTon(LazerConfig.getLazerLocalTonNano()) + " TON";
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), dp(196));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        final float left = dp(16), top = dp(8), right = getMeasuredWidth() - dp(16), bottom = getMeasuredHeight() - dp(8);
        rect.set(left, top, right, bottom);
        bg.setShader(new LinearGradient(left, top, right, bottom, 0xFF0098EA, 0xFF6C3CE0, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, dp(18), dp(18), bg);

        title.setTextSize(dp(20));
        canvas.drawText("GRAM", left + dp(18), top + dp(38), title);

        small.setTextSize(dp(12));
        canvas.drawText("Баланс", left + dp(18), top + dp(86), small);

        float size = dp(30);
        balance.setTextSize(size);
        final float maxWidth = right - left - dp(36);
        while (balance.measureText(balanceText) > maxWidth && size > dp(14)) {
            size -= dp(1);
            balance.setTextSize(size);
        }
        canvas.drawText(balanceText, left + dp(18), top + dp(120), balance);

        small.setTextSize(dp(14));
        canvas.drawText("•••• •••• •••• 2026", left + dp(18), bottom - dp(18), small);
    }
}
