package org.telegram.ui.Gifts;

import android.app.Activity;
import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.exteragram.messenger.LazerConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;

import java.math.BigDecimal;

/**
 * LAZERGRAM: демо-пополнение. Принимается ТОЛЬКО тестовая карта 4242 4242 4242 4242, 12/36, CVC 000.
 * Ничего никуда не отправляется и не сохраняется, реальные карты и деньги не затрагиваются.
 */
public class LazerTopUp {

    private static final String TEST_CARD = "4242424242424242";
    private static final String TEST_EXPIRY = "12/36";
    private static final String TEST_CVC = "000";

    private static final long[] GRAM_PACKS = {1, 5, 10, 50, 100, 500};
    private static final int GRAM_PRICE_USD = 3; // демо-цена за 1 GRAM

    /** Покупка звёзд из стандартного окна «Купить звёзды». */
    public static void buyStars(Activity activity, int account, long stars, long amountMinor, String currency, Utilities.Callback2<Boolean, String> whenDone) {
        final String price = new BigDecimal(amountMinor).movePointLeft(2).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
                + " " + (currency == null ? "USD" : currency);
        cardDialog(activity, "Купить " + stars + " звёзд", "К оплате: " + price + " (демо, деньги не списываются)", () -> {
            final long now = LazerConfig.getLazerLocalStars();
            LazerConfig.setLazerLocalStars(Math.min(now + stars, 999_999_999_999L));
            LazerConfig.setLazerLocalStarsEnabled(true);
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.starBalanceUpdated);
            if (whenDone != null) {
                whenDone.run(true, null);
            }
        }, "", "", "");
    }

    /** Пополнение GRAM (вместо открытия Fragment). Возвращает false, если локальный GRAM выключен. */
    public static boolean topUpGram(Context context, int account) {
        if (context == null || !LazerConfig.getLazerLocalTonEnabled()) {
            return false;
        }
        final String[] labels = new String[GRAM_PACKS.length];
        for (int i = 0; i < GRAM_PACKS.length; i++) {
            labels[i] = GRAM_PACKS[i] + " GRAM  ·  $" + (GRAM_PACKS[i] * GRAM_PRICE_USD);
        }
        new AlertDialog.Builder(context)
                .setTitle("Пополнить GRAM")
                .setItems(labels, (dialog, which) -> {
                    final long gram = GRAM_PACKS[which];
                    cardDialog(context, "Купить " + gram + " GRAM", "К оплате: $" + (gram * GRAM_PRICE_USD) + " (демо, деньги не списываются)", () -> {
                        final long add = gram * 1_000_000_000L;
                        final long now = LazerConfig.getLazerLocalTonNano();
                        LazerConfig.setLazerLocalTonNano(now > Long.MAX_VALUE - add ? Long.MAX_VALUE : now + add);
                        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.starBalanceUpdated);
                        Toast.makeText(context, "GRAM пополнен: +" + gram, Toast.LENGTH_LONG).show();
                    }, "", "", "");
                })
                .setNegativeButton("Отмена", null)
                .show();
        return true;
    }

    private static void cardDialog(Context context, String title, String priceLine, Runnable onPaid, String num, String exp, String cvc) {
        if (context == null) {
            return;
        }
        final EditText number = field(context, "Номер карты", InputType.TYPE_CLASS_NUMBER);
        final EditText expiry = field(context, "ММ/ГГ", InputType.TYPE_CLASS_NUMBER);
        final EditText code = field(context, "CVC", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        number.addTextChangedListener(new FormatWatcher(number, true));
        expiry.addTextChangedListener(new FormatWatcher(expiry, false));
        number.setText(num);
        expiry.setText(exp);
        code.setText(cvc);

        final TextView info = new TextView(context);
        info.setText(priceLine + "\nТестовая карта: 4242 4242 4242 4242 · 12/36 · 000\nДругие карты не принимаются и нигде не сохраняются.");
        info.setTextSize(14);
        info.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));

        final LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        final int pad = AndroidUtilities.dp(20);
        box.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
        box.addView(info);
        box.addView(number);
        final LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(expiry, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(code, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(row);

        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("Оплатить", (dialog, which) -> {
                    final String n = number.getText().toString().replaceAll("\\D", "");
                    final String e = expiry.getText().toString().trim();
                    final String c = code.getText().toString().trim();
                    if (TEST_CARD.equals(n) && TEST_EXPIRY.equals(e) && TEST_CVC.equals(c)) {
                        onPaid.run();
                    } else {
                        Toast.makeText(context, "Принимается только тестовая карта 4242 4242 4242 4242, 12/36, CVC 000", Toast.LENGTH_LONG).show();
                        // не храним введённое: возвращаем пустую форму
                        cardDialog(context, title, priceLine, onPaid, "", "", "");
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private static EditText field(Context context, String hint, int inputType) {
        final EditText view = new EditText(context);
        view.setHint(hint);
        view.setInputType(inputType);
        view.setSingleLine();
        view.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        view.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        return view;
    }

    /** Авто-пробелы в номере карты (группы по 4) и косая черта в сроке (ММ/ГГ). */
    private static class FormatWatcher implements TextWatcher {
        private final EditText view;
        private final boolean card;
        private boolean busy;

        FormatWatcher(EditText view, boolean card) {
            this.view = view;
            this.card = card;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            if (busy) {
                return;
            }
            busy = true;
            String digits = s.toString().replaceAll("\\D", "");
            final int max = card ? 16 : 4;
            if (digits.length() > max) {
                digits = digits.substring(0, max);
            }
            final StringBuilder out = new StringBuilder();
            for (int i = 0; i < digits.length(); i++) {
                if (card && i > 0 && i % 4 == 0) {
                    out.append(' ');
                } else if (!card && i == 2) {
                    out.append('/');
                }
                out.append(digits.charAt(i));
            }
            final String result = out.toString();
            if (!result.equals(s.toString())) {
                s.replace(0, s.length(), result);
            }
            busy = false;
        }
    }
}
