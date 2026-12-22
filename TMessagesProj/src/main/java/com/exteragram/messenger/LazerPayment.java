package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RadialProgressView;

/** LAZERGRAM: единая точка тестовой оплаты. Всё локально, реальных платежей нет. */
public final class LazerPayment {

    private static boolean busy;

    private LazerPayment() {}

    public static void pay(BaseFragment from, LazerPay.Request request) {
        pay(from, request, null);
    }

    /** onSuccess — это request.onGrant; onError вызывается при симуляции отказа. */
    public static void pay(BaseFragment from, LazerPay.Request request, Runnable onError) {
        if (from == null || request == null) return;
        final Context context = from.getParentActivity();
        if (!LazerPayConfig.getLazerPayAuto() || context == null) {
            LazerCheckoutActivity.open(from, request);
            return;
        }
        if (busy) return; // защита от двойного списания
        busy = true;

        if (LazerPayConfig.getLazerPayQuiet()) {
            finish(context, request, onError);
            return;
        }

        final LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(24), dp(24), dp(24), dp(32));
        box.addView(text(context, "Оплата тестовой картой", 20));
        box.addView(text(context, request.title + "\n" + request.cardAmount + "\n•••• 4242 · " + LazerPay.TEST_EXPIRY, 15));
        final RadialProgressView progress = new RadialProgressView(context);
        box.addView(progress, new LinearLayout.LayoutParams(dp(56), dp(56)));

        final BottomSheet sheet = new BottomSheet(context, false);
        sheet.setCustomView(box);
        sheet.setCanDismissWithSwipe(false);
        sheet.setCancelable(false);
        sheet.show();
        AndroidUtilities.runOnUIThread(() -> {
            try { sheet.dismiss(); } catch (Exception e) { FileLog.e(e); }
            finish(context, request, onError);
        }, 1000);
    }

    private static TextView text(Context c, String value, int size) {
        final TextView v = new TextView(c);
        v.setText(value);
        v.setTextSize(size);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, 0, 0, dp(12));
        v.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        return v;
    }

    private static void finish(Context context, LazerPay.Request request, Runnable onError) {
        busy = false;
        if (LazerPayConfig.getLazerPayFail()) {
            final String reason = LazerPayConfig.getLazerPayFailType() == 1 ? "Недостаточно средств" : "Карта отклонена";
            Toast.makeText(context, reason + " (симуляция)", Toast.LENGTH_LONG).show();
            vibrate(context, HapticFeedbackConstants.LONG_PRESS);
            if (onError != null) onError.run();
            return;
        }
        final LazerPay.Receipt r = new LazerPay.Receipt();
        r.id = LazerPay.newReceiptId();
        r.time = System.currentTimeMillis();
        r.title = request.title;
        r.amount = request.cardAmount;
        r.last4 = "4242";
        r.expiry = LazerPay.TEST_EXPIRY;
        r.method = "Автооплата тестовой картой";
        LazerPay.addReceipt(r);
        if (request.onGrant != null) {
            try { request.onGrant.run(); } catch (Throwable t) { FileLog.e(t); }
        }
        vibrate(context, HapticFeedbackConstants.KEYBOARD_TAP);
        Toast.makeText(context, request.grantText.isEmpty() ? "Оплачено" : request.grantText, Toast.LENGTH_SHORT).show();
        if (!LazerPayConfig.getLazerPayQuiet() && LazerPayConfig.getLazerPayShowReceipt()) {
            final BottomSheet sheet = new BottomSheet(context, false);
            sheet.setCustomView(new LazerReceiptView(context, r));
            sheet.show();
        }
    }

    private static void vibrate(Context context, int type) {
        if (!LazerPayConfig.getLazerPaySoundHaptic() || !(context instanceof android.app.Activity)) return;
        final View decor = ((android.app.Activity) context).getWindow().getDecorView();
        decor.performHapticFeedback(type);
    }
}
