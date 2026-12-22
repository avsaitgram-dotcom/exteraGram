package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;

/**
 * LAZERGRAM: визуальная банковская карта. 3D-наклон по касанию, переворот тапом,
 * чип, NFC, Visa/Mastercard/МИР, 5 стилей. Рисуется программно, ассетов нет.
 * Наклон и переворот меняют только rotationX/rotationY самого View (аппаратно),
 * а содержимое перерисовывается только когда меняется грань или блик.
 */
public class LazerBankCardView extends View implements SensorEventListener {

    /** Если наклон выглядит «наоборот» на твоём устройстве, поменяй знак. */
    private static final float TILT_SIGN_X = -1f;
    private static final float TILT_SIGN_Y = 1f;
    private static final float MAX_TILT = 12f;

    private LazerPay.Style style = LazerPay.Style.BLACK;
    private LazerPay.Network networkMode = LazerPay.Network.AUTO;
    private String digits = "";
    private String expiry = "";
    private String cvv = "";
    private String holder = "LAZER USER";
    private boolean showCvv = true;

    private float tiltX, tiltY;
    private float flipAngle; // 0 = лицо, 180 = оборот
    private boolean flipped;
    private ValueAnimator flipAnimator, tiltAnimator;
    private float downX, downY;
    private boolean moved;
    private final int touchSlop;
    private float shineX = 0.5f, shineY = 0.3f, shineAlpha;
    private Runnable onFlip;

    // наклон телефона (гироскоп): карта «лежит» на столе и следует за углом телефона
    private SensorManager sensorManager;
    private final float[] rotMatrix = new float[9];
    private final float[] orientation = new float[3];
    private float basePitch, baseRoll;
    private boolean haveBase, touching;
    private float sensorTiltX, sensorTiltY;

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF box = new RectF();
    private final Path clip = new Path();
    private final Matrix shineMatrix = new Matrix();
    private RadialGradient shineShader;
    private LinearGradient bgShader;
    private int cachedW, cachedH;

    public LazerBankCardView(Context context) {
        super(context);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setCameraDistance(getResources().getDisplayMetrics().density * 9000f);
        stroke.setStyle(Paint.Style.STROKE);
        text.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        label.setTypeface(Typeface.DEFAULT_BOLD);
        setClickable(true);
    }

    // ---------- данные ----------

    public void setCardStyle(LazerPay.Style s) { style = s; cachedW = 0; invalidate(); }
    public void setNetworkMode(LazerPay.Network n) { networkMode = n; invalidate(); }
    public void setNumber(String d) { digits = LazerPay.digits(d); if (digits.length() > 16) digits = digits.substring(0, 16); invalidate(); }
    public void setExpiry(String e) { expiry = e == null ? "" : e; invalidate(); }
    public void setCvv(String c) { cvv = LazerPay.digits(c); invalidate(); }
    public void setHolder(String h) { holder = h == null || h.trim().isEmpty() ? "LAZER USER" : h.trim().toUpperCase(); invalidate(); }
    public void setShowCvv(boolean v) { showCvv = v; invalidate(); }
    public void setOnFlipListener(Runnable r) { onFlip = r; }
    public boolean isFlipped() { return flipped; }

    // ---------- размеры ----------

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        final int w = MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(w, Math.round(w / 1.586f)); // ISO/IEC 7810 ID-1
    }

    // ---------- переворот и наклон ----------

    public void flipTo(boolean back, boolean animate) {
        if (flipped == back && flipAnimator == null) return;
        flipped = back;
        if (flipAnimator != null) flipAnimator.cancel();
        final float target = back ? 180f : 0f;
        if (!animate) { flipAngle = target; applyRotation(); return; }
        flipAnimator = ValueAnimator.ofFloat(flipAngle, target);
        flipAnimator.setDuration(480);
        flipAnimator.setInterpolator(new OvershootInterpolator(0.6f));
        flipAnimator.addUpdateListener(a -> { flipAngle = (float) a.getAnimatedValue(); applyRotation(); });
        flipAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) { flipAnimator = null; }
        });
        flipAnimator.start();
        if (onFlip != null) onFlip.run();
    }

    private void applyRotation() {
        setRotationX(tiltX);
        setRotationY(flipAngle + tiltY);
        invalidate(); // грань могла смениться
    }

    private void tiltFromTouch(float x, float y) {
        final float nx = Math.max(-1f, Math.min(1f, (x - getWidth() / 2f) / (getWidth() / 2f)));
        final float ny = Math.max(-1f, Math.min(1f, (y - getHeight() / 2f) / (getHeight() / 2f)));
        tiltY = TILT_SIGN_Y * nx * MAX_TILT;
        tiltX = TILT_SIGN_X * ny * MAX_TILT;
        shineX = (x / getWidth());
        shineY = (y / getHeight());
        shineAlpha = Math.min(1f, (Math.abs(nx) + Math.abs(ny)) * 0.6f + 0.25f);
        applyRotation();
    }

    private void releaseTilt() {
        if (tiltAnimator != null) tiltAnimator.cancel();
        final float fx = tiltX, fy = tiltY, fs = shineAlpha;
        tiltAnimator = ValueAnimator.ofFloat(1f, 0f);
        tiltAnimator.setDuration(420);
        tiltAnimator.setInterpolator(new DecelerateInterpolator());
        tiltAnimator.addUpdateListener(a -> {
            final float k = (float) a.getAnimatedValue();
            tiltX = fx * k; tiltY = fy * k; shineAlpha = fs * k;
            applyRotation();
        });
        tiltAnimator.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                touching = true;
                if (tiltAnimator != null) tiltAnimator.cancel();
                downX = e.getX(); downY = e.getY(); moved = false;
                tiltFromTouch(e.getX(), e.getY());
                return true;
            case MotionEvent.ACTION_MOVE:
                if (Math.hypot(e.getX() - downX, e.getY() - downY) > touchSlop) moved = true;
                tiltFromTouch(e.getX(), e.getY());
                return true;
            case MotionEvent.ACTION_UP:
                touching = false;
                if (!moved) { flipTo(!flipped, true); performClick(); }
                releaseTilt();
                return true;
            case MotionEvent.ACTION_CANCEL:
                touching = false;
                releaseTilt();
                return true;
        }
        return super.onTouchEvent(e);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        sensorManager = (SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager == null) return;
        Sensor sensor = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR);
        if (sensor == null) sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if (sensor != null) {
            haveBase = false;
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values);
        SensorManager.getOrientation(rotMatrix, orientation);
        final float pitch = orientation[1], roll = orientation[2];
        if (!haveBase) { basePitch = pitch; baseRoll = roll; haveBase = true; }
        // базовый угол медленно подтягивается к текущему: карта возвращается в покой, если держишь телефон под другим углом
        basePitch += (pitch - basePitch) * 0.006f;
        baseRoll += (roll - baseRoll) * 0.006f;
        if (touching || tiltAnimator != null && tiltAnimator.isRunning()) return;
        final float ty = clampTilt((float) Math.toDegrees(roll - baseRoll) * 0.7f);
        final float tx = clampTilt((float) Math.toDegrees(pitch - basePitch) * 0.7f);
        sensorTiltY += (TILT_SIGN_Y * ty - sensorTiltY) * 0.18f;
        sensorTiltX += (TILT_SIGN_X * -tx - sensorTiltX) * 0.18f;
        if (Math.abs(sensorTiltY - tiltY) < 0.05f && Math.abs(sensorTiltX - tiltX) < 0.05f) return; // не перерисовываем зря
        tiltX = sensorTiltX;
        tiltY = sensorTiltY;
        shineX = 0.5f + tiltY / (MAX_TILT * 2f);
        shineY = 0.5f + tiltX / (MAX_TILT * 2f);
        shineAlpha = Math.min(1f, (Math.abs(tiltX) + Math.abs(tiltY)) / MAX_TILT * 0.5f);
        applyRotation();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private static float clampTilt(float v) {
        return Math.max(-MAX_TILT, Math.min(MAX_TILT, v));
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (sensorManager != null) sensorManager.unregisterListener(this);
        if (flipAnimator != null) flipAnimator.cancel();
        if (tiltAnimator != null) tiltAnimator.cancel();
    }

    // ---------- рисование ----------

    private boolean showingBack() {
        final float r = ((getRotationY() % 360f) + 360f) % 360f;
        return r > 90f && r < 270f;
    }

    private int textColor() {
        return style == LazerPay.Style.GOLD ? 0xFF3A2A00 : (style == LazerPay.Style.NEON ? 0xFF9CFFFA : Color.WHITE);
    }

    private void buildShaders(int w, int h) {
        cachedW = w; cachedH = h;
        switch (style) {
            case GLASS:
                bgShader = new LinearGradient(0, 0, w, h, 0xFF2A1B6B, 0xFF0A5C8F, Shader.TileMode.CLAMP); break;
            case TON_BLUE:
                bgShader = new LinearGradient(0, 0, w, h, 0xFF0098EA, 0xFF2747B8, Shader.TileMode.CLAMP); break;
            case GOLD:
                bgShader = new LinearGradient(0, 0, w, h, new int[]{0xFFF6E08A, 0xFFD9A93A, 0xFFB8821A}, null, Shader.TileMode.CLAMP); break;
            case NEON:
                bgShader = new LinearGradient(0, 0, w, h, 0xFF14002B, 0xFF001E2E, Shader.TileMode.CLAMP); break;
            default:
                bgShader = new LinearGradient(0, 0, w, h, 0xFF0A0A0E, 0xFF22222E, Shader.TileMode.CLAMP);
        }
        shineShader = new RadialGradient(0, 0, Math.max(w, h) * 0.7f, 0x55FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        final int w = getWidth(), h = getHeight();
        if (w == 0) return;
        if (w != cachedW || h != cachedH || bgShader == null) buildShaders(w, h);

        final boolean back = showingBack();
        canvas.save();
        if (back) canvas.scale(-1f, 1f, w / 2f, h / 2f); // оборот зеркалит View, возвращаем читаемость

        rect.set(0, 0, w, h);
        final float r = h * 0.075f;
        clip.reset();
        clip.addRoundRect(rect, r, r, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);

        bg.setShader(bgShader);
        canvas.drawRect(rect, bg);
        drawStyleDecor(canvas, w, h);
        if (back) drawBack(canvas, w, h); else drawFront(canvas, w, h);

        if (shineAlpha > 0.01f && shineShader != null) {
            shineMatrix.setTranslate(shineX * w, shineY * h);
            shineShader.setLocalMatrix(shineMatrix);
            shine.setShader(shineShader);
            shine.setAlpha((int) (255 * shineAlpha));
            canvas.drawRect(rect, shine);
        }
        canvas.restore();

        stroke.setShader(null);
        stroke.setStrokeWidth(dp(style == LazerPay.Style.NEON ? 2f : 1f));
        stroke.setColor(style == LazerPay.Style.NEON ? 0xFFFF2BD6 : 0x33FFFFFF);
        canvas.drawRoundRect(rect, r, r, stroke);
        canvas.restore();
    }

    private void drawStyleDecor(Canvas c, int w, int h) {
        if (style == LazerPay.Style.GLASS) {
            fill.setShader(null);
            fill.setColor(0x66B16CEA); c.drawCircle(w * 0.2f, h * 0.15f, h * 0.45f, fill);
            fill.setColor(0x663FA9F5); c.drawCircle(w * 0.85f, h * 0.9f, h * 0.55f, fill);
            fill.setColor(0x44EF5DA8); c.drawCircle(w * 0.75f, h * 0.1f, h * 0.3f, fill);
            fill.setColor(0x24FFFFFF); c.drawRect(0, 0, w, h, fill); // матовое «стекло»
        } else if (style == LazerPay.Style.BLACK) {
            fill.setShader(null);
            fill.setColor(0x223FA9F5); c.drawCircle(w * 0.95f, h * 0.05f, h * 0.7f, fill);
        } else if (style == LazerPay.Style.TON_BLUE) {
            fill.setShader(null);
            fill.setColor(0x22FFFFFF); c.drawCircle(w * 0.9f, h * 1.0f, h * 0.8f, fill);
        } else if (style == LazerPay.Style.NEON) {
            fill.setShader(null);
            fill.setColor(0x33FF2BD6); c.drawCircle(w * 0.05f, h * 0.95f, h * 0.5f, fill);
            fill.setColor(0x3300E5FF); c.drawCircle(w * 0.95f, h * 0.05f, h * 0.5f, fill);
        }
    }

    private String shownNumber() {
        final StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            if (i > 0 && i % 4 == 0) sb.append(' ');
            sb.append(i < digits.length() ? digits.charAt(i) : '•');
        }
        return sb.toString();
    }

    private LazerPay.Network effectiveNetwork() {
        return networkMode == LazerPay.Network.AUTO ? LazerPay.detectNetwork(digits) : networkMode;
    }

    private void drawFront(Canvas c, int w, int h) {
        final int tc = textColor();
        final float pad = w * 0.065f;

        label.setShader(null);
        label.setColor(tc); label.setAlpha(210);
        label.setTextSize(h * 0.075f);
        label.setLetterSpacing(0.18f);
        c.drawText("LAZERGRAM", pad, pad + h * 0.075f, label);
        label.setTextSize(h * 0.055f);
        label.setLetterSpacing(0.12f);
        label.setTextAlign(Paint.Align.RIGHT);
        c.drawText("TEST CARD", w - pad, pad + h * 0.07f, label);
        label.setTextAlign(Paint.Align.LEFT);

        drawChip(c, pad, h * 0.30f, h * 0.17f);
        drawNfc(c, pad + h * 0.17f * 1.45f + h * 0.08f, h * 0.30f + h * 0.17f * 0.5f, h * 0.075f, tc);

        text.setShader(null);
        text.setColor(tc);
        if (style == LazerPay.Style.NEON) text.setShadowLayer(dp(6), 0, 0, 0xFF00E5FF); else text.setShadowLayer(0, 0, 0, 0);
        final String num = shownNumber();
        float size = h * 0.105f;
        text.setTextSize(size);
        final float max = w - pad * 2;
        while (text.measureText(num) > max && size > dp(10)) { size -= dp(0.5f); text.setTextSize(size); }
        c.drawText(num, pad, h * 0.63f, text);
        text.setShadowLayer(0, 0, 0, 0);

        label.setColor(tc); label.setAlpha(150);
        label.setTextSize(h * 0.04f); label.setLetterSpacing(0.1f);
        c.drawText("ДЕРЖАТЕЛЬ", pad, h * 0.78f, label);
        c.drawText("СРОК", w * 0.58f, h * 0.78f, label);

        label.setColor(tc); label.setAlpha(255);
        label.setTextSize(h * 0.07f); label.setLetterSpacing(0.06f);
        String name = holder;
        while (label.measureText(name) > w * 0.5f && name.length() > 3) name = name.substring(0, name.length() - 1);
        c.drawText(name, pad, h * 0.89f, label);
        c.drawText(expiry.isEmpty() ? "ММ/ГГ" : expiry, w * 0.58f, h * 0.89f, label);
        label.setLetterSpacing(0f);

        drawNetwork(c, w - pad, h * 0.90f, h * 0.17f, tc);
    }

    private void drawBack(Canvas c, int w, int h) {
        final int tc = textColor();
        fill.setShader(null);
        fill.setColor(0xFF000000); fill.setAlpha(style == LazerPay.Style.GOLD ? 230 : 255);
        c.drawRect(0, h * 0.13f, w, h * 0.13f + h * 0.17f, fill);

        final float pad = w * 0.065f;
        final float py = h * 0.42f, ph = h * 0.16f;
        fill.setColor(0xFFF1F1F1);
        c.drawRect(pad, py, w * 0.66f, py + ph, fill);
        stroke.setShader(null); stroke.setStrokeWidth(dp(1)); stroke.setColor(0x22000000);
        for (int i = 1; i < 4; i++) c.drawLine(pad, py + ph * i / 4f, w * 0.66f, py + ph * i / 4f, stroke);

        box.set(w * 0.70f, py - h * 0.01f, w - pad, py + ph + h * 0.01f);
        fill.setColor(0xFFFFFFFF);
        c.drawRoundRect(box, dp(4), dp(4), fill);
        text.setShader(null); text.setShadowLayer(0, 0, 0, 0);
        text.setColor(0xFF111111);
        text.setTextSize(h * 0.10f);
        final String shown = showCvv ? (cvv.isEmpty() ? "•••" : cvv) : "•••";
        text.setTextAlign(Paint.Align.CENTER);
        c.drawText(shown, box.centerX(), box.centerY() + h * 0.035f, text);
        text.setTextAlign(Paint.Align.LEFT);

        label.setColor(tc); label.setAlpha(170);
        label.setTextSize(h * 0.045f); label.setLetterSpacing(0.1f);
        c.drawText("CVV", w * 0.70f, py - h * 0.035f, label);
        label.setAlpha(150); label.setTextSize(h * 0.05f); label.setLetterSpacing(0f);
        c.drawText("Тестовая карта LAZERGRAM. Деньги не списываются", pad, h * 0.76f, label);
        drawNetwork(c, w - pad, h * 0.92f, h * 0.14f, tc);
    }

    private void drawChip(Canvas c, float x, float y, float ch) {
        final float cw = ch * 1.45f;
        rect.set(x, y, x + cw, y + ch);
        fill.setShader(new LinearGradient(x, y, x + cw, y + ch, 0xFFF3D98B, 0xFFC99A3A, Shader.TileMode.CLAMP));
        c.drawRoundRect(rect, ch * 0.2f, ch * 0.2f, fill);
        fill.setShader(null);
        stroke.setShader(null); stroke.setStrokeWidth(dp(0.8f)); stroke.setColor(0x66000000);
        c.drawLine(x, y + ch / 2, x + cw, y + ch / 2, stroke);
        c.drawLine(x + cw * 0.35f, y, x + cw * 0.35f, y + ch, stroke);
        c.drawLine(x + cw * 0.65f, y, x + cw * 0.65f, y + ch, stroke);
        c.drawRoundRect(rect, ch * 0.2f, ch * 0.2f, stroke);
    }

    private void drawNfc(Canvas c, float cx, float cy, float r, int color) {
        stroke.setShader(null);
        stroke.setColor(color); stroke.setAlpha(220);
        stroke.setStrokeWidth(dp(1.8f));
        stroke.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 1; i <= 4; i++) {
            final float rr = r * i / 2.2f;
            rect.set(cx - rr, cy - rr, cx + rr, cy + rr);
            c.drawArc(rect, -42, 84, false, stroke);
        }
        stroke.setStrokeCap(Paint.Cap.BUTT);
    }

    private void drawNetwork(Canvas c, float right, float baseline, float size, int tc) {
        switch (effectiveNetwork()) {
            case MASTERCARD: {
                final float rr = size * 0.55f;
                fill.setShader(null);
                fill.setColor(0xFFEB001B); c.drawCircle(right - rr * 1.55f, baseline - rr, rr, fill);
                fill.setColor(0xCCF79E1B); c.drawCircle(right - rr, baseline - rr, rr, fill);
                break;
            }
            case MIR: {
                label.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC));
                label.setTextSize(size * 1.15f); label.setLetterSpacing(0.05f);
                label.setTextAlign(Paint.Align.RIGHT);
                final float tw = label.measureText("МИР");
                label.setShader(new LinearGradient(right - tw, 0, right, 0, 0xFF4DB45E, 0xFF0F754E, Shader.TileMode.CLAMP));
                label.setAlpha(255);
                c.drawText("МИР", right, baseline, label);
                label.setShader(null);
                label.setTypeface(Typeface.DEFAULT_BOLD);
                label.setTextAlign(Paint.Align.LEFT); label.setLetterSpacing(0f);
                break;
            }
            default: {
                label.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC));
                label.setTextSize(size * 1.25f); label.setLetterSpacing(0.02f);
                label.setTextAlign(Paint.Align.RIGHT);
                label.setShader(null);
                label.setColor(tc); label.setAlpha(255);
                c.drawText("VISA", right, baseline, label);
                label.setTypeface(Typeface.DEFAULT_BOLD);
                label.setTextAlign(Paint.Align.LEFT); label.setLetterSpacing(0f);
            }
        }
    }
}
