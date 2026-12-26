/*
 * LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 */
package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.R;
import org.telegram.ui.LaunchActivity;

import java.util.LinkedHashMap;
import java.util.Map;

/** PORTALMODS: переход между уже установленными приложениями. */
public class LazergramPortalActivity extends Activity {

    /** Проверьте эти значения по установленным у вас версиям. */
    public static final String EXTERAGRAM_PACKAGE = "com.exteragram.messenger";
    public static final String AYUGRAM_PACKAGE = "com.radolyn.ayugram";

    private static final int NEON = 0xFF7C5CFF;
    private static final int DRAWER_WIDTH_DP = 260;

    private FrameLayout root;
    private LazerStore store;
    private LinearLayout list;
    private LinearLayout drawer;
    private View shade;
    private ValueAnimator animator;
    private boolean busy;
    private float downX;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!LazerGate.isActivated() || !LazerExtraConfig.getLazerPortalEnabled()) {
            finish();
            return;
        }
        getWindow().setStatusBarColor(0xFF080A14);
        getWindow().setNavigationBarColor(0xFF080A14);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR == 0 ? 0 : 0
            );
        }

        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF080A14);
        root.setFitsSystemWindows(true);

        final LinearLayout page = column();
        page.setPadding(dp(16), dp(12), dp(16), dp(16));
        final TextView menu = text("☰", 28);
        menu.setOnClickListener(v -> openDrawer(true));
        page.addView(menu, new LinearLayout.LayoutParams(dp(48), dp(48)));
        final TextView title = text("PORTALMODS", 32);
        title.setGravity(Gravity.CENTER);
        title.setShadowLayer(dp(12), 0, 0, NEON);
        page.addView(title);
        store = new LazerStore(this, page);
        list = column();
        page.addView(list);
        page.addView(text("PORTALMODS — только переход между установленными приложениями. Моды берутся только из официальных источников, установку подтверждаете вы", 13));
        final ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        root.addView(scroll);

        shade = new View(this);
        shade.setBackgroundColor(0x99000000);
        shade.setVisibility(View.GONE);
        shade.setOnClickListener(v -> openDrawer(false));
        root.addView(shade);

        drawer = column();
        drawer.setBackground(card(0xF2141830));
        drawer.setPadding(dp(20), dp(32), dp(20), dp(20));
        drawer.setClickable(true);
        item("Выход в LAZERGRAM", this::exit);
        item("Обновить список", this::refresh);
        item("Настройки портала", () -> {
            Toast.makeText(this, "Extra → PORTALMODS (локально)", Toast.LENGTH_LONG).show();
            finish();
        });
        item("О программе", () -> message("PORTALMODS для LAZERGRAM. Запускает только установленные приложения."));
        root.addView(drawer, new FrameLayout.LayoutParams(dp(DRAWER_WIDTH_DP), -1, Gravity.LEFT));
        drawer.setTranslationX(-dp(DRAWER_WIDTH_DP));
        setContentView(root);

        if (!LazerExtraConfig.getLazerPortalWarned()) {
            new AlertDialog.Builder(this)
                    .setTitle("PORTALMODS")
                    .setMessage("PORTALMODS — это портал между установленными модами. Он не скачивает APK и не изменяет другие приложения. Ускорение — визуальная анимация")
                    .setCancelable(false)
                    .setPositiveButton("Понятно", (d, w) -> LazerExtraConfig.setLazerPortalWarned(true))
                    .show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        busy = false;
        if (list != null) refresh();
    }

    private void refresh() {
        if (list == null) return;
        list.removeAllViews();
        final Map<String, String> apps = new LinkedHashMap<>();
        apps.put(getPackageName(), "LAZERGRAM");
        apps.put(EXTERAGRAM_PACKAGE, "ExteraGram");
        apps.put(AYUGRAM_PACKAGE, "AyuGram");
        for (String value : LazerExtraConfig.getLazerPortalCustomPackages().split("[;\n]+")) {
            final String name = value.trim();
            // официальный Telegram в список не входит
            if (!name.isEmpty()
                    && !name.equals("org.telegram.messenger")
                    && !name.equals("org.telegram.messenger.web")
                    && !apps.containsKey(name)) {
                apps.put(name, null);
            }
        }
        for (Map.Entry<String, String> app : apps.entrySet()) {
            addCard(app.getKey(), app.getValue());
        }
    }

    private void addCard(String pkg, String title) {
        final PackageManager pm = getPackageManager();
        final boolean current = pkg.equals(getPackageName());
        boolean installed = true;
        Drawable icon = null;
        try {
            pm.getPackageInfo(pkg, 0);
            icon = pm.getApplicationIcon(pkg);
            if (title == null) {
                title = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
            }
        } catch (PackageManager.NameNotFoundException e) {
            installed = false;
        }

        final LinearLayout card = column();
        card.setBackground(card(0xCC171B2E));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));

        final ImageView image = new ImageView(this);
        if (current) image.setImageResource(R.drawable.lazergram_santa_logo);
        else if (icon != null) image.setImageDrawable(icon);
        else image.setImageResource(android.R.drawable.sym_def_app_icon);
        card.addView(image, new LinearLayout.LayoutParams(dp(52), dp(52)));

        card.addView(text(title != null ? title : pkg, 20));
        card.addView(text(pkg, 12));
        card.addView(text(current ? "Текущее" : installed ? "Установлен" : "Не установлен · APK не найден", 14));

        if (!current) {
            final TextView enter = text("Войти через портал", 16);
            enter.setGravity(Gravity.CENTER);
            enter.setBackground(card(installed ? 0xFF35277A : 0xFF222536));
            enter.setEnabled(installed);
            enter.setAlpha(installed ? 1f : .4f);
            enter.setOnClickListener(v -> enter(pkg));
            card.addView(enter);
        }

        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(10), 0, dp(10));
        list.addView(card, lp);
    }

    private void enter(String pkg) {
        final Intent intent = getPackageManager().getLaunchIntentForPackage(pkg);
        if (intent == null) {
            message("Это приложение нельзя запустить.");
            return;
        }
        play(false, () -> {
            if (isFinishing() || isDestroyed()) return;
            try {
                startActivity(intent);
            } catch (Exception e) {
                message("Не удалось запустить приложение.");
            }
        });
    }

    private void exit() {
        openDrawer(false);
        play(true, () -> {
            if (isFinishing() || isDestroyed()) return;
            try {
                Intent i = new Intent(this, LaunchActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(i);
            } catch (Exception ignored) {
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, android.R.anim.fade_in, android.R.anim.fade_out);
            } else {
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            }
            finish();
        });
    }

    /** Ускорение: разлёт звёзд и самолётик; при выходе в конце вспышка. */
    private void play(boolean leaving, Runnable end) {
        if (busy) return;
        busy = true;
        final Warp warp = new Warp(leaving);
        root.addView(warp);
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1100);
        animator.addUpdateListener(a -> {
            warp.progress = (float) a.getAnimatedValue();
            warp.invalidate();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (isFinishing() || isDestroyed()) {
                    busy = false;
                    return;
                }
                root.removeView(warp);
                busy = false;
                end.run();
            }
        });
        animator.start();
    }

    private class Warp extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean leaving;
        float progress;

        Warp(boolean leaving) {
            super(LazergramPortalActivity.this);
            this.leaving = leaving;
            setClickable(true);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float w = getWidth(), h = getHeight();
            canvas.drawColor(Color.argb((int) (230 * Math.min(1f, progress * 3)), 8, 10, 20));
            paint.setStrokeWidth(dp(2));
            paint.setColor(NEON);
            for (int i = 0; i < 90; i++) {
                final double angle = i * 2.39996;
                final float far = (float) Math.hypot(w, h) / 2f;
                final float r = ((i * 37 % 90) / 90f + progress * 1.5f) % 1f * far;
                final float tail = dp(4) + progress * dp(40);
                final float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
                canvas.drawLine(w / 2 + cos * r, h / 2 + sin * r, w / 2 + cos * (r + tail), h / 2 + sin * (r + tail), paint);
            }
            paint.setColor(Color.WHITE);
            paint.setTextSize(dp(56));
            canvas.drawText("✈️", w * (.35f + .7f * progress * progress), h * (.7f - .75f * progress * progress), paint);
            if (leaving && progress > .8f) {
                canvas.drawColor(Color.argb((int) (255 * (progress - .8f) * 5), 230, 225, 255));
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (store != null) store.onResult(requestCode, resultCode, data);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (drawer != null && !busy) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
            } else if (event.getAction() == MotionEvent.ACTION_UP) {
                if (downX < dp(48) && event.getX() - downX > dp(64)) openDrawer(true);
                else if (shade != null && shade.getVisibility() == View.VISIBLE && downX - event.getX() > dp(64)) openDrawer(false);
            }
        }
        return super.dispatchTouchEvent(event);
    }

    private void openDrawer(boolean open) {
        if (shade == null || drawer == null) return;
        shade.setVisibility(open ? View.VISIBLE : View.GONE);
        drawer.animate().translationX(open ? 0 : -dp(DRAWER_WIDTH_DP)).setDuration(220).start();
    }

    @Override
    public void onBackPressed() {
        if (shade != null && shade.getVisibility() == View.VISIBLE) openDrawer(false);
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (store != null) store.destroy();
        if (animator != null) {
            animator.removeAllListeners();
            animator.cancel();
            animator = null;
        }
        if (drawer != null) drawer.animate().cancel();
        super.onDestroy();
    }

    private void item(String title, Runnable action) {
        final TextView view = text(title, 17);
        view.setOnClickListener(v -> {
            openDrawer(false);
            action.run();
        });
        drawer.addView(view);
    }

    private void message(String value) {
        new AlertDialog.Builder(this).setMessage(value).setPositiveButton("OK", null).show();
    }

    private LinearLayout column() {
        final LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private TextView text(String value, int size) {
        final TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(Color.WHITE);
        view.setPadding(0, dp(8), 0, dp(8));
        return view;
    }

    private GradientDrawable card(int color) {
        final GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(18));
        shape.setStroke(dp(1), NEON);
        return shape;
    }
}
