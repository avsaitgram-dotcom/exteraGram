package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.exteragram.messenger.preferences.LazergramPreferencesActivity;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RadialProgressView;
import org.telegram.ui.LaunchActivity;

import java.math.BigInteger;

/** LAZERGRAM: локальные покупки за ★/GRAM. Сервер не участвует, это симуляция. */
public final class LazerPurchaseRouter {

    private static final BigInteger NANO = BigInteger.valueOf(1_000_000_000L);
    private static boolean busy;

    private LazerPurchaseRouter() {}

    public static boolean enabled() {
        if (!LazerGate.isActivated()) return false;
        return LazerLocalBuyConfig.getLazerBuyEnabled();
    }

    public static boolean blocksReal() {
        return enabled() && LazerLocalBuyConfig.getLazerBuyBlockReal();
    }

    /** Исключения действуют только при выключенном предохранителе. */
    public static boolean interceptsBot(String username) {
        if (!enabled()) return false;
        if (blocksReal()) return true;
        if (!LazerLocalBuyConfig.getLazerBuyBots()) return false;
        if (username == null) return true;
        for (String s : LazerLocalBuyConfig.getLazerBuyBotExceptions().split("[,\\s]+")) {
            if (s.replace("@", "").equalsIgnoreCase(username)) return false;
        }
        return true;
    }

    /** @return false, если локальные покупки выключены и нужно идти штатным путём. */
    public static boolean intercept(Context context, PurchaseRequest request, Runnable onSuccess, Runnable onCancel) {
        if (!enabled()) return false;
        if (context == null || busy || request.amount <= 0) {
            run(onCancel);
            return true;
        }
        final int priority = LazerLocalBuyConfig.getLazerBuyPriority();
        final int method = LazerLocalBuyConfig.getLazerBuyMethod();
        // «★/GRAM → карта»: если баланса не хватает, сразу карта
        if (priority == 0 && split(request, method == 1) == null) {
            card(context, request, onSuccess, onCancel);
            return true;
        }
        final boolean[] chosen = {false};
        final BottomSheet sheet = new BottomSheet(context, false);
        final LinearLayout box = box(context);
        box.addView(text(context, "Оплата LAZERGRAM", 20));
        box.addView(text(context, request.payload + "\n" + price(request) + "\nТолько локально, настоящие средства не тратятся", 15));
        final boolean cardFirst = priority == 1 || (priority == 2 && method == 2);
        final int[] order = cardFirst ? new int[]{2, 0, 1} : method == 1 ? new int[]{1, 0, 2} : new int[]{0, 1, 2};
        final String[] names = {"Оплатить ★", "Оплатить GRAM", "Тестовая карта •••• 4242"};
        for (int m : order) {
            final TextView b = button(context, names[m]);
            final LinearLayout.LayoutParams lpb = new LinearLayout.LayoutParams(-1, dp(48));
            lpb.bottomMargin = dp(8);
            box.addView(b, lpb);
            b.setOnClickListener(v -> {
                if (busy || chosen[0]) return;
                chosen[0] = true;
                if (m == 2) {
                    sheet.dismiss();
                    card(context, request, onSuccess, onCancel);
                    return;
                }
                if (split(request, m == 1) == null) {
                    sheet.dismiss();
                    insufficient(context, onCancel);
                    return;
                }
                busy = true;
                sheet.setCancelable(false);
                sheet.setCanDismissWithSwipe(false);
                box.removeAllViews();
                box.addView(new RadialProgressView(context), new LinearLayout.LayoutParams(dp(56), dp(56)));
                AndroidUtilities.runOnUIThread(() -> {
                    busy = false;
                    try { sheet.dismiss(); } catch (Exception e) { FileLog.e(e); }
                    charge(context, request, m == 1, onSuccess, onCancel);
                }, 1000);
            });
        }
        sheet.setCustomView(box);
        sheet.setOnDismissListener(d -> { if (!chosen[0]) run(onCancel); });
        sheet.show();
        return true;
    }

    private static void card(Context context, PurchaseRequest r, Runnable onSuccess, Runnable onCancel) {
        final LazerPay.Request c = new LazerPay.Request();
        c.title = r.payload;
        c.cardAmount = price(r);
        c.grantText = "Куплено локально (тестовая карта)";
        c.onGrant = () -> {
            run(onSuccess);
            record(r, "Тестовая карта");
            refresh();
            sound(context);
        };
        LazerPayment.card(context, c, onCancel);
    }

    private static String record(PurchaseRequest r, String spent) {
        final String line = LazerPay.formatDate(System.currentTimeMillis()) + " · " + r.payload.replace('\n', ' ') + " · " + spent;
        final String[] old = LazerLocalBuyConfig.getLazerBuyReceipts().split("\n");
        final StringBuilder all = new StringBuilder(line);
        for (int i = 0; i < old.length && i < 29; i++) if (!old[i].isEmpty()) all.append('\n').append(old[i]);
        LazerLocalBuyConfig.setLazerBuyReceipts(all.toString());
        return line;
    }

    private static void refresh() {
        final int account = UserConfig.selectedAccount;
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.starBalanceUpdated);
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_ALL);
    }

    private static void sound(Context context) {
        if (!LazerLocalBuyConfig.getLazerBuyHaptic()) return;
        try {
            final android.media.ToneGenerator tone = new android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 70);
            tone.startTone(android.media.ToneGenerator.TONE_PROP_ACK, 150);
            AndroidUtilities.runOnUIThread(tone::release, 400);
        } catch (Exception e) {
            FileLog.e(e);
        }
        if (context instanceof android.app.Activity) {
            ((android.app.Activity) context).getWindow().getDecorView().performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        }
    }

    /** {звёзды, нано GRAM} к списанию или null, если средств не хватает. */
    private static long[] split(PurchaseRequest r, boolean gramFirst) {
        final BigInteger rate = BigInteger.valueOf(Math.max(1, LazerLocalBuyConfig.getLazerBuyRate()));
        final long starsBal = LazerConfig.getLazerLocalStarsEnabled() ? Math.max(0, LazerConfig.getLazerLocalStars()) : 0;
        final long tonBal = LazerConfig.getLazerLocalTonEnabled() ? Math.max(0, LazerConfig.getLazerLocalTonNano()) : 0;
        final boolean inStars = r.currency != PurchaseRequest.Currency.GRAM && r.currency != PurchaseRequest.Currency.TON;
        if (r.nativeOnly || !LazerLocalBuyConfig.getLazerBuyConvert()) {
            if (inStars) return starsBal >= r.amount ? new long[]{r.amount, 0} : null;
            return tonBal >= r.amount ? new long[]{0, r.amount} : null;
        }
        // общая единица: 1 звезда = 1e9, 1 нано GRAM = rate
        final BigInteger price = BigInteger.valueOf(r.amount).multiply(inStars ? NANO : rate);
        final BigInteger s = BigInteger.valueOf(starsBal);
        final BigInteger t = BigInteger.valueOf(tonBal);
        BigInteger stars, ton;
        if (gramFirst) {
            ton = t.min(ceil(price, rate));
            stars = ceil(price.subtract(ton.multiply(rate)).max(BigInteger.ZERO), NANO);
        } else {
            stars = s.min(price.divide(NANO));
            ton = ceil(price.subtract(stars.multiply(NANO)), rate);
            if (ton.compareTo(t) > 0) {
                stars = ceil(price, NANO);
                ton = BigInteger.ZERO;
            }
        }
        if (stars.compareTo(s) > 0 || ton.compareTo(t) > 0) return null;
        return new long[]{stars.longValue(), ton.longValue()};
    }

    private static BigInteger ceil(BigInteger a, BigInteger b) {
        return a.add(b).subtract(BigInteger.ONE).divide(b);
    }

    private static void charge(Context context, PurchaseRequest r, boolean gramFirst, Runnable onSuccess, Runnable onCancel) {
        final long[] parts = split(r, gramFirst);
        if (parts == null) {
            insufficient(context, onCancel);
            return;
        }
        LazerConfig.setLazerLocalStars(LazerConfig.getLazerLocalStars() - parts[0]);
        LazerConfig.setLazerLocalTonNano(LazerConfig.getLazerLocalTonNano() - parts[1]);
        final String spent = (parts[0] > 0 ? parts[0] + " ★ " : "") + (parts[1] > 0 ? gram(parts[1]) + " GRAM" : "");
        final String line = record(r, spent.trim());
        run(onSuccess);
        refresh();
        sound(context);
        Toast.makeText(context, LazerLocalBuyConfig.getLazerBuyReceipt() ? "Чек: " + line : "Куплено локально", Toast.LENGTH_LONG).show();
    }

    private static void insufficient(Context context, Runnable onCancel) {
        final BottomSheet sheet = new BottomSheet(context, false);
        final LinearLayout box = box(context);
        box.addView(text(context, "Недостаточно локальных звёзд/GRAM", 18));
        final TextView top = button(context, "Пополнить локально");
        top.setOnClickListener(v -> {
            sheet.dismiss();
            final BaseFragment f = LaunchActivity.getSafeLastFragment();
            if (f != null) f.presentFragment(new LazergramPreferencesActivity());
        });
        box.addView(top, new LinearLayout.LayoutParams(-1, dp(48)));
        final TextView cancel = text(context, "Отмена", 16);
        cancel.setPadding(0, dp(16), 0, 0);
        cancel.setOnClickListener(v -> sheet.dismiss());
        box.addView(cancel);
        sheet.setCustomView(box);
        sheet.setOnDismissListener(d -> run(onCancel)); // без повторной попытки: цикла нет
        sheet.show();
    }

    public static String gram(long nano) {
        return java.math.BigDecimal.valueOf(nano).movePointLeft(9).stripTrailingZeros().toPlainString();
    }

    private static String price(PurchaseRequest r) {
        return r.currency == PurchaseRequest.Currency.GRAM || r.currency == PurchaseRequest.Currency.TON
                ? gram(r.amount) + " GRAM" : r.amount + " ★";
    }

    private static void run(Runnable r) {
        if (r == null) return;
        try { r.run(); } catch (Throwable t) { FileLog.e(t); }
    }

    private static LinearLayout box(Context c) {
        final LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(dp(24), dp(24), dp(24), dp(24));
        return l;
    }

    private static TextView text(Context c, String value, int size) {
        final TextView v = new TextView(c);
        v.setText(value);
        v.setTextSize(size);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, 0, 0, dp(14));
        v.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        return v;
    }

    private static TextView button(Context c, String value) {
        final TextView v = new TextView(c);
        v.setText(value);
        v.setTextSize(16);
        v.setGravity(Gravity.CENTER);
        v.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        v.setBackground(Theme.createSimpleSelectorRoundRectDrawable(dp(12), Theme.getColor(Theme.key_featuredStickers_addButton), Theme.getColor(Theme.key_featuredStickers_addButtonPressed)));
        return v;
    }
}
