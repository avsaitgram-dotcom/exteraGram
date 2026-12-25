/*
 * LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 */
package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.LaunchActivity;

/** Локальная анимация «отзывов ботов». Ничего не отправляет и не меняет баланс. */
public class LazerBots {

    public static void onStarsSent(int stars) {
        if (stars <= 0 || !LazerGate.isActivated() || !LazerExtraConfig.getLazerFakeBotsEnabled()) return;
        LazerExtraConfig.setLazerFakeStars((int) Math.min(1_000_000_000L, (long) LazerExtraConfig.getLazerFakeStars() + stars));
        AndroidUtilities.runOnUIThread(() -> show(stars));
    }

    private static void show(int stars) {
        if (LaunchActivity.instance == null) return;
        final ViewGroup root = LaunchActivity.instance.findViewById(android.R.id.content);
        if (root == null) return;
        final TextView view = new TextView(LaunchActivity.instance);
        view.setText("🤖 Бот 1: ЛУЧШИЙ МОД\n🤖 Бот 2: ЛУЧШИЙ МОД\n🤖 Бот 3: ЛУЧШИЙ МОД\n\n⭐ +" + stars
                + " (всего " + LazerExtraConfig.getLazerFakeStars() + ")\nТолько визуально");
        view.setTextSize(15);
        view.setTextColor(0xFFFFFFFF);
        view.setPadding(dp(16), dp(12), dp(16), dp(12));
        final GradientDrawable background = new GradientDrawable();
        background.setColor(0xEE171B2E);
        background.setCornerRadius(dp(16));
        background.setStroke(dp(2), 0xFF7C5CFF);
        view.setBackground(background);
        final FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        lp.setMargins(dp(16), AndroidUtilities.statusBarHeight + dp(64), dp(16), 0);
        root.addView(view, lp);
        AndroidUtilities.runOnUIThread(() -> root.removeView(view), 5000);
    }
}
