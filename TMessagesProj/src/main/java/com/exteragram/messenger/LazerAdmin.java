/*
 * LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 */
package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;

/** Локальная админ-панель: кнопка с самолётиком и два окна. Сеть не используется. */
public class LazerAdmin {

    private static final String TAG = "lazer_admin_button";

    /** Добавляет или убирает кнопку по текущему состоянию. */
    public static void sync(Activity activity) {
        if (activity == null) return;
        final ViewGroup root = activity.findViewById(android.R.id.content);
        if (root == null) return;
        final View old = root.findViewWithTag(TAG);
        if (!LazerGate.canShowAdmin()) {
            if (old != null) root.removeView(old);
            return;
        }
        if (old != null) return;
        final ImageView button = new ImageView(activity);
        button.setTag(TAG);
        button.setImageResource(R.drawable.msg_send);
        button.setScaleType(ImageView.ScaleType.CENTER);
        button.setBackground(Theme.createSimpleSelectorCircleDrawable(dp(52),
                Theme.getColor(Theme.key_featuredStickers_addButton), Theme.getColor(Theme.key_featuredStickers_addButtonPressed)));
        button.setContentDescription("Админ-панель");
        button.setOnClickListener(v -> {
            if (!SharedConfig.appLocked) openPanel(activity, null);
        });
        final FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(52), dp(52), Gravity.LEFT | Gravity.CENTER_VERTICAL);
        lp.leftMargin = dp(12);
        root.addView(button, lp);
    }

    public static void openPanel(Activity activity, Runnable changed) {
        if (activity == null || !LazerGate.canShowAdmin()) {
            sync(activity);
            return;
        }
        final BottomSheet sheet = new BottomSheet(activity, false);
        final LinearLayout box = box(activity);
        box.addView(text(activity, "Админ-панель (локально)", 20));
        box.addView(text(activity, "Только локально. Серверные права не меняются", 15));
        box.addView(button(activity, "Заблокировать админ-панель", () -> {
            LazerGate.resetAdmin();
            sync(activity);
            sheet.dismiss();
            if (changed != null) changed.run();
        }));
        box.addView(button(activity, "Закрыть", sheet::dismiss));
        sheet.setCustomView(box);
        sheet.show();
    }

    public static void openUnlock(Activity activity, Runnable changed) {
        if (activity == null || !LazerGate.isActivated()) return;
        final BottomSheet sheet = new BottomSheet(activity, true);
        sheet.setCanDismissWithSwipe(false);
        final LinearLayout box = box(activity);
        box.addView(text(activity, "Админ-панель", 20));
        box.addView(text(activity, "Введите ключ доступа", 15));
        final EditText field = new EditText(activity);
        field.setSingleLine();
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        box.addView(field, new LinearLayout.LayoutParams(-1, -2));
        box.addView(button(activity, "Разблокировать", () -> {
            if (LazerGate.tryUnlockAdmin(field.getText().toString())) {
                Toast.makeText(activity, "Доступ открыт", Toast.LENGTH_SHORT).show();
                AndroidUtilities.hideKeyboard(field);
                sheet.dismiss();
                sync(activity);
                if (changed != null) changed.run();
            } else {
                final long left = LazerGate.adminLockRemainingMs();
                Toast.makeText(activity, left > 0 ? "Слишком много попыток. Подождите " + ((left + 59999) / 60000) + " мин." : "Неверный ключ",
                        Toast.LENGTH_SHORT).show();
            }
        }));
        box.addView(button(activity, "Отмена", sheet::dismiss));
        sheet.setCustomView(box);
        sheet.show();
    }

    private static LinearLayout box(Context context) {
        final LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(16), dp(24), dp(16));
        return box;
    }

    private static TextView text(Context context, String value, int size) {
        final TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, dp(6), 0, dp(6));
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        return view;
    }

    private static TextView button(Context context, String value, Runnable action) {
        final TextView view = text(context, value, 16);
        view.setPadding(0, dp(14), 0, dp(14));
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        view.setOnClickListener(v -> action.run());
        return view;
    }
}
