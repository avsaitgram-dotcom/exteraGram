package org.telegram.ui.Stars;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.exteragram.messenger.LazerConfig;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;

/**
 * LAZERGRAM: окно "оплаты" для пополнения локальных звёзд и GRAM.
 * Принимает ТОЛЬКО тестовую карту 4242 4242 4242 4242, 12/36, CVV 000. Ничего никуда не отправляется и не сохраняется,
 * настоящие карты отклоняются. Пополняется только локальный (визуальный) баланс на этом устройстве.
 */
public class LazerPayDialog {

    private static final long MAX_STARS = 999_999_999_999L;
    private static final long MAX_TON_NANO = 9_000_000_000L * 1_000_000_000L;

    public interface OnPaid {
        void paid();
    }

    /** Окно ввода карты. onPaid вызывается, только если введена тестовая карта. */
    public static void show(Context ctx, String title, String amountLine, OnPaid onPaid) {
        show(ctx, title, amountLine, onPaid, null);
    }

    public static void show(Context ctx, String title, String amountLine, OnPaid onPaid, Runnable onDismiss) {
        if (!com.exteragram.messenger.LazerGate.isActivated()) return;
        final TextView info = new TextView(ctx);
        info.setText(amountLine + "\n\nТестовая карта: 4242 4242 4242 4242, срок 12/36, CVV 000. Настоящие карты не принимаются, данные никуда не отправляются.");
        info.setTextSize(14);

        final EditText card = new EditText(ctx);
        card.setHint("Номер карты");
        card.setInputType(InputType.TYPE_CLASS_NUMBER);
        card.setSingleLine();
        card.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
        card.addTextChangedListener(new TextWatcher() {
            private boolean busy;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                if (busy) return;
                busy = true;
                final String digits = e.toString().replaceAll("[^0-9]", "");
                final StringBuilder sb = new StringBuilder();
                for (int i = 0; i < digits.length() && i < 23; i++) {
                    if (i > 0 && i % 4 == 0) sb.append(' ');
                    sb.append(digits.charAt(i));
                }
                e.replace(0, e.length(), sb.toString());
                busy = false;
            }
        });

        final EditText exp = new EditText(ctx);
        exp.setHint("Срок ММ/ГГ");
        exp.setInputType(InputType.TYPE_CLASS_TEXT);
        exp.setSingleLine();
        exp.setFilters(new InputFilter[]{new InputFilter.LengthFilter(10)});

        final EditText cvv = new EditText(ctx);
        cvv.setHint("CVV");
        cvv.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        cvv.setSingleLine();
        cvv.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});

        final LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(info);
        box.addView(card);
        box.addView(exp);
        box.addView(cvv);

        final AlertDialog dialog = new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("Оплатить", (d, w) -> {
                    // принимаем любые разделители: цифры карты, срока и CVV склеиваются и сравниваются с тестовыми
                    final String all = digitsOnly(card.getText().toString()) + digitsOnly(exp.getText().toString()) + digitsOnly(cvv.getText().toString());
                    final boolean ok = all.equals("4242424242424242" + "1236" + "000")
                            || all.equals("4242424242424242" + "122036" + "000");
                    if (ok) {
                        onPaid.paid();
                    } else {
                        BulletinFactory.global().createErrorBulletin("Принимается только тестовая карта 4242 4242 4242 4242, 12/36, CVV 000").show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
        if (onDismiss != null) dialog.setOnDismissListener(x -> onDismiss.run());
    }

    private static String digitsOnly(String v) {
        return v == null ? "" : v.replaceAll("[^0-9]", "");
    }

    /** Вывод GRAM: уменьшает локальный баланс. Деньги никуда не уходят. */
    public static void withdrawGram(Context ctx, int account, Runnable done) {
        if (!com.exteragram.messenger.LazerGate.isActivated()) return;
        final TextView info = new TextView(ctx);
        info.setText("Демо-вывод: деньги никуда не отправляются, уменьшается только локальный баланс. Доступно: "
                + java.math.BigDecimal.valueOf(LazerConfig.getLazerLocalTonNano()).movePointLeft(9).stripTrailingZeros().toPlainString() + " GRAM");
        info.setTextSize(14);
        final EditText amount = new EditText(ctx);
        amount.setHint("Сумма в GRAM");
        amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amount.setSingleLine();
        final LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(info);
        box.addView(amount);
        new AlertDialog.Builder(ctx)
                .setTitle("Вывести GRAM")
                .setView(box)
                .setPositiveButton("Вывести", (d, w) -> {
                    final java.math.BigDecimal value;
                    try {
                        value = new java.math.BigDecimal(amount.getText().toString().trim().replace(',', '.'));
                    } catch (Exception e) {
                        return;
                    }
                    if (value.signum() <= 0) return;
                    final long nano = value.movePointRight(9).longValue();
                    final long balance = LazerConfig.getLazerLocalTonNano();
                    if (nano > balance) {
                        BulletinFactory.global().createErrorBulletin("Недостаточно локального баланса").show();
                        return;
                    }
                    LazerConfig.setLazerLocalTonNano(balance - nano);
                    NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.starBalanceUpdated);
                    BulletinFactory.global().createSimpleBulletin(R.raw.contact_check, "Выведено " + value.stripTrailingZeros().toPlainString() + " GRAM (демо)").show();
                    if (done != null) done.run();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    /** Покупка звёзд: пополняет локальный баланс звёзд. */
    public static void buyStars(Context ctx, int account, long stars, Runnable done) {
        show(ctx, "Купить звёзды", "К оплате: " + stars + " ⭐", () -> {
            LazerConfig.setLazerLocalStars(Math.min(MAX_STARS, LazerConfig.getLazerLocalStars() + stars));
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.starBalanceUpdated);
            BulletinFactory.global().createSimpleBulletin(R.raw.contact_check, "Баланс пополнен: +" + stars + " ⭐ (локально)").show();
            if (done != null) done.run();
        });
    }

    /** Пополнение GRAM (TON): выбор суммы, потом тот же ввод карты. Вместо открытия Fragment. */
    public static void topUpGram(Context ctx, int account) {
        if (!com.exteragram.messenger.LazerGate.isActivated()) return;
        if (org.telegram.ui.Gifts.LazerTopUp.topUpGram(ctx, account)) return;
        final long[] amounts = {10, 50, 100, 500, 1000, 10000};
        final CharSequence[] names = new CharSequence[amounts.length];
        for (int i = 0; i < amounts.length; i++) names[i] = amounts[i] + " GRAM";
        new AlertDialog.Builder(ctx)
                .setTitle("Пополнить GRAM")
                .setItems(names, (d, which) -> {
                    final long gram = amounts[which];
                    show(ctx, "Пополнить GRAM", "К оплате: " + gram + " GRAM", () -> {
                        LazerConfig.setLazerLocalTonEnabled(true);
                        LazerConfig.setLazerLocalTonNano(Math.min(MAX_TON_NANO, LazerConfig.getLazerLocalTonNano() + gram * 1_000_000_000L));
                        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.starBalanceUpdated);
                        BulletinFactory.global().createSimpleBulletin(R.raw.contact_check, "Баланс пополнен: +" + gram + " GRAM (локально)").show();
                    });
                })
                .setNegativeButton("Отмена", null)
                .show();
    }
}
