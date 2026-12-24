package com.exteragram.messenger.preferences;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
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
import com.exteragram.messenger.LazerPay;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Gifts.LazerTopUp;
import org.telegram.ui.Stars.LazerPayDialog;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;
import org.telegram.ui.Wallet.WalletCardComponent;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * LAZERGRAM: «Мои деньги». Выглядит как оригинальный экран «Деньги»: плашка с балансом GRAM,
 * карточка GRAM с наклоном от гироскопа, кнопки «Пополнить» и «Вывести», блок звёзд.
 * Пополнение открывает тестовый Checkout. Баланс только на этом устройстве.
 */
public class LazergramMoneyScreen extends BaseFragment {

    /** Пакеты звёзд. Цена в тенге считается по курсу из «Тестовая оплата». */
    private static final long[] STAR_PACKS = {50, 100, 500, 1000, 5000, 25000, 100000, 900000};

    private LinearLayout content;
    private TextView pill, starsValue, starsKzt, gramKzt;
    private WalletCardComponent card;
    private Switch starsSwitch, gramSwitch;
    private boolean binding;

    @Override
    public boolean onFragmentCreate() {
        if (!com.exteragram.messenger.LazerGate.allow()) return false;
        return super.onFragmentCreate();
    }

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
        scroll.setClipChildren(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setPadding(0, ActionBar.getCurrentActionBarHeight() + AndroidUtilities.statusBarHeight, 0, dp(24));
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setClipChildren(false);
        content.setPadding(dp(12), dp(8), dp(12), dp(16));
        scroll.addView(content, new ScrollView.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        root.addView(actionBar, new FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        buildPill(context);
        buildCard(context);
        buildButtons(context);
        buildFeatures(context);
        buildStarsCard(context);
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

    private GradientDrawable rounded(int radiusDp) {
        final GradientDrawable g = new GradientDrawable();
        g.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private LinearLayout box(Context c, int radiusDp, int topMarginDp) {
        final LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(rounded(radiusDp));
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topMarginDp);
        content.addView(l, lp);
        return l;
    }

    private TextView text(Context c, CharSequence t, int sp, boolean bold, int colorKey) {
        final TextView v = new TextView(c);
        v.setText(t);
        v.setTextSize(sp);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(Theme.getColor(colorKey));
        return v;
    }

    /** Плашка «У вас 💎 N в Заработанных GRAM». */
    private void buildPill(Context c) {
        final LinearLayout p = box(c, 24, 0);
        p.setPadding(dp(18), dp(15), dp(18), dp(15));
        pill = text(c, "", 16, false, Theme.key_windowBackgroundWhiteBlackText);
        p.addView(pill);
    }

    private void buildCard(Context c) {
        card = new WalletCardComponent(c);
        card.setDiamondOnCard(true);
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        content.addView(card, lp);
        gramKzt = text(c, "", 13, false, Theme.key_windowBackgroundWhiteGrayText2);
        gramKzt.setGravity(Gravity.CENTER);
        content.addView(gramKzt);
    }

    private void buildButtons(Context c) {
        final LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final ButtonWithCounterView up = new ButtonWithCounterView(c, getResourceProvider());
        up.setText("Пополнить", false);
        up.setOnClickListener(v -> {
            if (getParentActivity() != null) LazerTopUp.topUpGram(getParentActivity(), currentAccount);
        });
        final ButtonWithCounterView down = new ButtonWithCounterView(c, getResourceProvider());
        down.setText("Вывести", false);
        down.setOnClickListener(v -> {
            if (getParentActivity() != null) LazerPayDialog.withdrawGram(getParentActivity(), currentAccount, this::refresh);
        });
        final LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, dp(52), 1f);
        a.rightMargin = dp(6);
        final LinearLayout.LayoutParams b = new LinearLayout.LayoutParams(0, dp(52), 1f);
        b.leftMargin = dp(6);
        row.addView(up, a);
        row.addView(down, b);
        final LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(10);
        content.addView(row, rp);

        final TextView send = text(c, "Отправить GRAM", 15, true, Theme.key_windowBackgroundWhiteBlueText);
        send.setGravity(Gravity.CENTER);
        send.setPadding(dp(12), dp(14), dp(12), dp(6));
        send.setOnClickListener(v -> askSend());
        content.addView(send);
    }

    private void feature(Context c, LinearLayout parent, String emoji, String title, String desc) {
        final LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(8), dp(12), dp(8), dp(12));
        final TextView icon = text(c, emoji, 26, false, Theme.key_windowBackgroundWhiteBlackText);
        icon.setGravity(Gravity.CENTER);
        row.addView(icon, new LinearLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.WRAP_CONTENT));
        final LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(c, title, 16, true, Theme.key_windowBackgroundWhiteBlackText));
        final TextView d = text(c, desc, 14, false, Theme.key_windowBackgroundWhiteGrayText2);
        d.setPadding(0, dp(3), 0, 0);
        col.addView(d);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        parent.addView(row);
    }

    private void buildFeatures(Context c) {
        final LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(4), dp(10), dp(4), 0);
        feature(c, l, "\u26A1", "Мгновенная отправка", "GRAM так же легко отправить в любой чат, как фотографию или видео.");
        feature(c, l, "\uD83C\uDFF7", "Отсутствие комиссии", "Первые 5 переводов в день бесплатны. Последующие почти ничего не стоят.");
        feature(c, l, "\u2705", "Проверка в блокчейне", "Все транзакции фиксируются, их можно проверить в общедоступном реестре.");
        content.addView(l);
    }

    private void buildStarsCard(Context c) {
        final TextView h = text(c, "ЗВЁЗДЫ TELEGRAM", 13, true, Theme.key_windowBackgroundWhiteBlueHeader);
        h.setLetterSpacing(0.06f);
        h.setPadding(dp(10), dp(22), dp(10), dp(8));
        content.addView(h);

        final LinearLayout card = box(c, 22, 0);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(18), dp(22), dp(18), dp(18));

        final LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        final ImageView iv = new ImageView(c);
        iv.setImageResource(R.drawable.star_small_inner);
        row.addView(iv, new LinearLayout.LayoutParams(dp(34), dp(34)));
        starsValue = text(c, "0", 36, true, Theme.key_windowBackgroundWhiteBlackText);
        starsValue.setPadding(dp(10), 0, 0, 0);
        row.addView(starsValue);
        card.addView(row);

        final TextView bal = text(c, "Ваш баланс", 14, false, Theme.key_windowBackgroundWhiteGrayText2);
        bal.setGravity(Gravity.CENTER);
        card.addView(bal);
        starsKzt = text(c, "", 13, false, Theme.key_windowBackgroundWhiteGrayText2);
        starsKzt.setGravity(Gravity.CENTER);
        card.addView(starsKzt);

        final ButtonWithCounterView buy = new ButtonWithCounterView(c, getResourceProvider());
        buy.setText("Купить звёзды", false);
        buy.setOnClickListener(v -> pickStarsPack());
        final LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(52));
        bp.topMargin = dp(16);
        card.addView(buy, bp);
    }

    private void buildLocalSection(Context c) {
        final TextView h = text(c, "ЛОКАЛЬНЫЕ ДЕНЬГИ", 13, true, Theme.key_windowBackgroundWhiteBlueHeader);
        h.setLetterSpacing(0.06f);
        h.setPadding(dp(10), dp(22), dp(10), dp(8));
        content.addView(h);

        final LinearLayout card = box(c, 22, 0);
        card.setPadding(dp(18), dp(6), dp(18), dp(6));
        starsSwitch = switchRow(c, card, "Локальные звёзды", "Показывать и тратить локальный баланс звёзд", on -> {
            LazerConfig.setLazerLocalStarsEnabled(on);
            notifyBalance();
        });
        gramSwitch = switchRow(c, card, "Локальный GRAM", "Показывать и тратить локальный баланс GRAM", on -> {
            LazerConfig.setLazerLocalTonEnabled(on);
            notifyBalance();
        });
        card.addView(rowButton(c, "Тестовая оплата", "Карта 4242, 3-D Secure, чеки, курс тенге", () -> presentFragment(new LazergramTestPayActivity())));

        final TextView foot = text(c, "Все операции только в локальном балансе. Реальные Stars, TON, банковские карты и деньги не затрагиваются.", 13, false, Theme.key_windowBackgroundWhiteBlueHeader);
        foot.setPadding(dp(10), dp(14), dp(10), 0);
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
        texts.addView(text(c, title, 16, false, Theme.key_windowBackgroundWhiteBlackText));
        texts.addView(text(c, sub, 13, false, Theme.key_windowBackgroundWhiteGrayText2));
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
        row.addView(text(c, title, 16, false, Theme.key_windowBackgroundWhiteBlackText));
        row.addView(text(c, sub, 13, false, Theme.key_windowBackgroundWhiteGrayText2));
        row.setOnClickListener(v -> r.run());
        return row;
    }

    // ------------------------------------------------------------------ логика

    private static String groups(long v) {
        return LazerPay.groups(v);
    }

    private double tonUsdRate() {
        double rate = getMessagesController().config.tonUsdRate.get();
        if (rate <= 0 || Double.isNaN(rate) || Double.isInfinite(rate)) rate = 0.73;
        return rate;
    }

    private void refresh() {
        if (pill == null) return;
        final long nano = LazerConfig.getLazerLocalTonNano();
        final double gram = nano / 1_000_000_000.0;
        final double usd = gram * tonUsdRate();

        final SpannableStringBuilder sb = new SpannableStringBuilder("У вас ");
        final int from = sb.length();
        sb.append("\uD83D\uDC8E ").append(LazerMoney.INSTANCE.gramText());
        sb.setSpan(new ForegroundColorSpan(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText)), from, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(" в Заработанных GRAM");
        pill.setText(sb);

        card.setLazerLocal(
                UserObject.getUserName(getUserConfig().getCurrentUser()).toUpperCase(Locale.ROOT),
                nano,
                String.format(Locale.US, "$%.2f", usd));
        gramKzt.setText("\u2248 " + LazerPay.kzt(usd));

        final long stars = LazerConfig.getLazerLocalStars();
        starsValue.setText(groups(stars));
        starsKzt.setText("\u2248 " + LazerPay.starsKzt(stars));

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
            names[i] = LazerPay.starsPackLabel(STAR_PACKS[i]);
        }
        new AlertDialog.Builder(ctx)
                .setTitle("Купить звёзды")
                .setItems(names, (d, which) -> {
                    final long stars = STAR_PACKS[which];
                    LazerTopUp.buyStars(getParentActivity(), currentAccount, stars, Math.round(stars * LazerPay.STAR_USD * 100), "USD", null);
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
                    if (amount == null || amount.signum() <= 0 || amount.compareTo(new BigDecimal("100000000")) > 0) {
                        BulletinFactory.of(this).createErrorBulletin("Укажи сумму от 0 до 100000000").show();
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
