package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.ui.ActionBar.Theme;

/** LAZERGRAM: визуальный чек тестовой оплаты (карточка со скруглением). */
public class LazerReceiptView extends LinearLayout {

    public LazerReceiptView(Context context, LazerPay.Receipt r) {
        super(context);
        setOrientation(VERTICAL);
        setPadding(dp(18), dp(16), dp(18), dp(14));
        final GradientDrawable bg = new GradientDrawable();
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), Theme.getColor(Theme.key_divider));
        setBackground(bg);

        final TextView head = new TextView(context);
        head.setText("ЧЕК LAZERGRAM");
        head.setTextSize(12);
        head.setLetterSpacing(0.12f);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
        addView(head);

        row(context, "Товар", r.title, false);
        row(context, "Способ", r.method, false);
        if (!r.last4.isEmpty()) row(context, "Карта", "•••• " + r.last4 + "  ·  " + r.expiry, false);
        row(context, "Сумма", r.amount, true);
        row(context, "Статус", "Исполнен", false);
        row(context, "Дата", LazerPay.formatDate(r.time), false);
        row(context, "Код авторизации", LazerPay.authCode(r.id), false);
        row(context, "ID", r.id, false);

        final TextView foot = new TextView(context);
        foot.setText("Тестовая оплата. Деньги не списывались, данные никуда не отправлялись.");
        foot.setTextSize(12);
        foot.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        foot.setPadding(0, dp(12), 0, 0);
        addView(foot);
    }

    private void row(Context context, String name, String value, boolean bold) {
        final LinearLayout line = new LinearLayout(context);
        line.setOrientation(HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0, dp(9), 0, dp(9));

        final TextView a = new TextView(context);
        a.setText(name);
        a.setTextSize(14);
        a.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        line.addView(a, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 0.38f));

        final TextView b = new TextView(context);
        b.setText(value);
        b.setTextSize(bold ? 16 : 14);
        b.setGravity(Gravity.END);
        b.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        b.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        b.setTextIsSelectable(false);
        line.addView(b, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 0.62f));

        addView(line);
        final View d = new View(context);
        d.setBackgroundColor(Theme.getColor(Theme.key_divider));
        addView(d, new LayoutParams(LayoutParams.MATCH_PARENT, 1));
    }
}
