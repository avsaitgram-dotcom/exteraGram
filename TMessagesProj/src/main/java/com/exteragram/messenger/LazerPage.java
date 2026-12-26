/*
 * LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 */
package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;

/** Фирменная страница мода с новостями. Не связана с чатами и аккаунтом Telegram. */
public class LazerPage {

    private static final String[] NEWS = {
            "Добро пожаловать в LAZERGRAM!",
            "Визуальные подписчики: включаются в Extra и видны только вам.",
            "Боты за ★: локальная анимация после звёздной реакции. Звёзды списываются настоящие."
    };

    public static void show(Activity activity) {
        if (activity == null || !LazerGate.isActivated()) return;
        final BottomSheet sheet = new BottomSheet(activity, false);
        final LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(20), dp(20), dp(20));

        final ImageView logo = new ImageView(activity);
        logo.setImageResource(R.drawable.lazergram_santa_logo);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        final LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(112), dp(112));
        size.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(logo, size);

        box.addView(text(activity, "LAZERGRAM", 24, Gravity.CENTER));
        box.addView(text(activity, "Страница мода. Это не служебный чат Telegram", 14, Gravity.CENTER));
        for (String item : NEWS) box.addView(text(activity, "• " + item, 16, Gravity.LEFT));

        final String link = LazerExtraConfig.getLazerChannelLink();
        if (link.startsWith("https://t.me/")) {
            final TextView open = text(activity, "Открыть канал", 16, Gravity.CENTER);
            open.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
            open.setOnClickListener(v -> {
                sheet.dismiss();
                Browser.openUrl(activity, link);
            });
            box.addView(open);
        }

        final ScrollView scroll = new ScrollView(activity);
        scroll.addView(box);
        sheet.setCustomView(scroll);
        sheet.show();
    }

    private static TextView text(Activity activity, String value, int size, int gravity) {
        final TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setGravity(gravity);
        view.setPadding(0, dp(8), 0, dp(8));
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        return view;
    }
}
