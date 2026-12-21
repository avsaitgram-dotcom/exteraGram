package com.exteragram.messenger.preferences;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import com.exteragram.messenger.LazerConfig;
import com.exteragram.messenger.LazerMoney;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Gifts.LazerTopUp;
import org.telegram.ui.Stars.LazerPayDialog;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * LAZERGRAM: «Мои деньги». Выглядит как экраны «Звёзды Telegram» и «Заработанные GRAM» в оригинале:
 * крупный баланс, синяя кнопка «Купить звёзды» / «Пополнить через Fragment».
 * Обе кнопки открывают тестовый Checkout. Баланс только на этом устройстве.
 */
public class LazergramMoneyScreen extends BaseFragment {

    private static final int[] STAR_PACKS = {50, 100, 250, 500, 1000, 5000};

    private LinearLayout content;
    private TextView starsValue, gramValue;
    private Switch starsSwitch, gramSwitch;
    private boolean binding;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("Мои деньги");
        actionBar.setAddToContainer(false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        final FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = root;

        final ScrollView scroll = new ScrollView(context);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setPadding(0, ActionBar.getCurrentActionBarHeight() + AndroidUtilities.statusBarHeight, 0, dp(24));
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(4), dp(16), dp(16));
        scroll.addView(content, new ScrollView.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        root.addView(actionBar, new FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        buildStarsCard(context);
        buildGramCard(context);
        buildLocalSection(context);
        refresh();
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    // ------------------------------------------------------------------ вёрстка

    private LinearLayout card(Context c) {
        final LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        final GradientDrawable g = new GradientDrawable();
        g.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        g.setCornerRadius(dp(20));
        l.setBackground(g);
        l.setPadding(dp(18), dp(22), dp(18), dp(18));
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        content.addView(l, lp);
        return l;
    }

    private TextView text(Context c, CharSequence t, int sp, boolean bold, int colorKey) {
        final TextView v = new TextView(c);
        v.setText(t);
        v.setTextSize(sp);
        v.setGravity(Gravity.CENTER);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(Theme.getColor(colorKey));
        return v;
    }

    private LinearLayout balanceRow(Context c, int icon, TextView[] out) {
        final LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        final ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        row.addView(iv, new LinearLayout.LayoutParams(dp(34), dp(34)));
        final TextView value = text(c, "0", 36, true, Theme.key_windowBackgroundWhiteBlackText);
        value.setPadding(dp(10), 0, 0, 0);
        row.addView(value);
        out[0] = value;
        return row;
    }

    private ButtonWithCounterView blueButton(Context c, String label, Runnable onClick) {
        final ButtonWithCounterView b = new ButtonWithCounterView(c, getResourceProvider());
        b.setText(label, false);
        b.setOnClickListener(v -> onClick.run());
        return b;
    }

    private TextView link(Context c, String label, Runnable onClick) {
        final TextView t = text(c, label, 15, false, Theme.key_windowBackgroundWhiteBlueText);
        t.setPadding(dp(12), dp(14), dp(12), dp(4));
        t.setOnClickListener(v -> onClick.run());
        return t;
    }

    private void buildStarsCard(Context c) {
        final LinearLayout card = card(c);
        card.addView(text(c, "Звёзды Telegram", 22, true, Theme.key_windowBackgroundWhiteBlackText));
        final TextView d = text(c, "Звёзды нужны для оплаты контента и услуг. Баланс хранится только на этом устройстве.", 14, false, Theme.key_windowBackgroundWhiteGrayText2);
        d.setPadding(0, dp(6), 0, dp(18));
        card.addView(d);
        final TextView[] out = new TextView[1];
        card.addView(balanceRow(c, R.drawable.star_small_inner, out));
        starsValue = out[0];
        card.addView(text(c, "Ваш баланс", 14, false, Theme.key_windowBackgroundWhiteGrayText2));
        final LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(52));
        bp.topMargin = dp(18);
        card.addView(blueButton(c, "Купить звёзды", this::pickStarsPack), bp);
    }

    private void buildGramCard(Context c) {
        final LinearLayout card = card(c);
        card.addView(text(c, "Заработанные GRAM", 22, true, Theme.key_windowBackgroundWhiteBlackText));
        final TextView d = text(c, "Ваши GRAM, полученные за подарки и рекламу или на Fragment.", 14, false, Theme.key_windowBackgroundWhiteGrayText2);
        d.setPadding(0, dp(6), 0, dp(18));
        card.addView(d);
        final TextView[] out = new TextView[1];
        card.addView(balanceRow(c, R.drawable.diamond, out));
        gramValue = out[0];
        card.addView(text(c, "Ваш баланс", 14, false, Theme.key_windowBackgroundWhiteGrayText2));
        final LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(52));
        bp.topMargin = dp(18);
        card.addView(blueButton(c, "Пополнить через Fragment", () -> {
            if (getParentActivity() != null) LazerTopUp.topUpGram(getParentActivity(), currentAccount);
        }), bp);
        final TextView hint = text(c, "GRAM можно вывести через платформу Fragment.", 13, false, Theme.key_windowBackgroundWhiteGrayText2);
        hint.setPadding(0, dp(12), 0, 0);
        card.addView(hint);
        card.addView(link(c, "Вывести GRAM", () -> {
            if (getParentActivity() != null) LazerPayDialog.withdrawGram(getParentActivity(), currentAccount, this::refresh);
        }));
        card.addView(link(c, "Отправить GRAM", this::askSend));
    }

    private void buildLocalSection(Context c) {
        final TextView h = text(c, "ЛОКАЛЬНЫЕ ДЕНЬГИ", 13, true, Theme.key_windowBackgroundWhiteBlueHeader);
        h.setGravity(Gravity.START);
        h.setLetterSpacing(0.06f);
        h.setPadding(dp(6), dp(22), dp(6), 0);
        content.addView(h);

        final LinearLayout card = card(c);
        card.setGravity(Gravity.START);
        card.setPadding(dp(18), dp(6), dp(18), dp(6));
        starsSwitch = switchRow(c, card, "Локальные звёзды", "Показывать и тратить локальный баланс звёзд", (on) -> {
            LazerConfig.setLazerLocalStarsEnabled(on);
            notifyBalance();
        });
        gramSwitch = switchRow(c, card, "Локальный GRAM", "Показывать и тратить локальный баланс GRAM", (on) -> {
            LazerConfig.setLazerLocalTonEnabled(on);
            notifyBalance();
        });
        card.addView(rowButton(c, "Тестовая оплата", "Карта 4242, 3-D Secure, чеки", () -> presentFragment(new LazergramTestPayActivity())));

        final TextView foot = text(c, "Все операции только в локальном балансе. Реальные Stars, TON, банковские карты и деньги не затрагиваются.", 13, false, Theme.key_windowBackgroundWhiteBlueHeader);
        foot.setGravity(Gravity.START);
        foot.setPadding(dp(6), dp(14), dp(6), 0);
        content.addView(foot);
    }

    private interface Toggle { void set(boolean on); }

    private Switch switchRow(Context c, LinearLayout parent, String title, String sub, Toggle t) {
        final LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(12), 0, dp(12));
        final LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        final TextView a = text(c, title, 16, false, Theme.key_windowBackgroundWhiteBlackText);
        a.setGravity(Gravity.START);
        final TextView b = text(c, sub, 13, false, Theme.key_windowBackgroundWhiteGrayText2);
        b.setGravity(Gravity.START);
        texts.addView(a);
        texts.addView(b);
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final Switch sw = new Switch(c);
        sw.setOnCheckedChangeListener((v, on) -> { if (!binding) t.set(on); });
        row.addView(sw);
        row.setOnClickListener(v -> sw.toggle());
        parent.addView(row);
        return sw;
    }

    private View rowButton(Context c, String title, String sub, Runnable r) {
        final LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(12), 0, dp(12));
        final TextView a = text(c, title, 16, false, Theme.key_windowBackgroundWhiteBlackText);
        a.setGravity(Gravity.START);
        final TextView b = text(c, sub, 13, false, Theme.key_windowBackgroundWhiteGrayText2);
        b.setGravity(Gravity.START);
        row.addView(a);
        row.addView(b);
        row.setOnClickListener(v -> r.run());
        return row;
    }

    // ------------------------------------------------------------------ логика

    private static String groups(long v) {
        return String.format(Locale.US, "%,d", v).replace(',', ' ');
    }

    private void refresh() {
        if (starsValue == null) return;
        starsValue.setText(groups(LazerConfig.getLazerLocalStars()));
        gramValue.setText(LazerMoney.gramText());
        binding = true;
        starsSwitch.setChecked(LazerConfig.getLazerLocalStarsEnabled());
        gramSwitch.setChecked(LazerConfig.getLazerLocalTonEnabled());
        binding = false;
    }

    private void notifyBalance() {
        NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated);
    }

    private void pickStarsPack() {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        final CharSequence[] names = new CharSequence[STAR_PACKS.length];
        for (int i = 0; i < STAR_PACKS.length; i++) {
            names[i] = groups(STAR_PACKS[i]) + " ⭐  ·  $" + String.format(Locale.US, "%.2f", STAR_PACKS[i] * 0.02);
        }
        new AlertDialog.Builder(ctx)
                .setTitle("Купить звёзды")
                .setItems(names, (d, which) -> {
                    final long stars = STAR_PACKS[which];
                    LazerTopUp.buyStars(getParentActivity(), currentAccount, stars, stars * 2, "USD", null);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void askSend() {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditText input = new EditText(ctx);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("Например, 10");
        new AlertDialog.Builder(ctx)
                .setTitle("Сумма отправки в GRAM")
                .setView(input)
                .setPositiveButton("Продолжить", (d, w) -> {
                    BigDecimal amount;
                    try { amount = new BigDecimal(input.getText().toString().trim().replace(',', '.')); } catch (Exception e) { amount = null; }
                    if (amount == null || amount.signum() <= 0 || amount.compareTo(new BigDecimal("100000")) > 0) {
                        BulletinFactory.of(this).createErrorBulletin("Укажи сумму от 0 до 100000").show();
                    } else {
                        confirmSend(amount);
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void confirmSend(BigDecimal amount) {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        final java.math.BigInteger nano = amount.movePointRight(9).toBigInteger();
        if (nano.signum() <= 0 || nano.bitLength() > 62) {
            BulletinFactory.of(this).createErrorBulletin("Неверная сумма").show();
            return;
        }
        final long nanoLong = nano.longValue();
        new AlertDialog.Builder(ctx)
                .setTitle("Подтвердите перевод")
                .setMessage("Отправить " + amount.stripTrailingZeros().toPlainString() + " виртуальных GRAM?\nРеального перевода не будет.")
                .setPositiveButton("Подтвердить", (d, w) -> {
                    if (nanoLong > LazerConfig.getLazerLocalTonNano()) {
                        BulletinFactory.of(this).createErrorBulletin("Недостаточно виртуальных GRAM").show();
                    } else {
                        LazerConfig.setLazerLocalTonNano(LazerConfig.getLazerLocalTonNano() - nanoLong);
                        notifyBalance();
                        refresh();
                        BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, "Демо-перевод выполнен").show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }
}
