/*
 * LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 */
package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Build;
import android.text.InputType;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;

/** Окно ввода ключа: шторка поверх чата. Сам ключ здесь нигде не выводится как подсказка. */
public class LazerActivationSheet extends BottomSheet {

    private static final String OWNER_URL = "https://t.me/LAZERGRAM";

    private static boolean showing;
    private static boolean scheduled;

    private final EditText field;

    /** Первый показ после входа. Флаг ставится только если окно действительно появилось. */
    public static void maybePrompt(BaseFragment fragment) {
        if (scheduled || LazerGate.isActivated() || LazerGate.getLazerGatePromptShown()) return;
        scheduled = true;
        AndroidUtilities.runOnUIThread(() -> {
            scheduled = false;
            if (fragment.isPaused() || SharedConfig.appLocked) return; // попробуем при следующем onResume
            if (LazerGate.isActivated() || LazerGate.getLazerGatePromptShown()) return;
            if (open(fragment)) {
                LazerGate.setLazerGatePromptShown(true);
                LazerGate.flush();
            }
        }, 600);
    }

    /** @return true, если окно показано. */
    public static boolean open(BaseFragment fragment) {
        final Activity activity = fragment == null ? null : fragment.getParentActivity();
        if (activity == null || activity.isFinishing() || showing) return false;
        try {
            final LazerActivationSheet sheet = new LazerActivationSheet(fragment);
            sheet.show();
            return sheet.isShowing();
        } catch (Exception e) {
            showing = false;
            FileLog.e(e);
            return false;
        }
    }

    /** Кнопка ключа в профиле: ввод или сброс. */
    public static void onKeyButton(BaseFragment fragment) {
        final Context context = fragment.getParentActivity();
        if (context == null) return;
        if (!LazerGate.isActivated()) {
            open(fragment);
            return;
        }
        new AlertDialog.Builder(context)
                .setTitle("Сбросить ключ активации?")
                .setMessage("Приложение перезапустится.")
                .setPositiveButton("Сбросить", (d, w) -> {
                    LazerGate.reset();
                    LazerGate.restartApp(context);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    public LazerActivationSheet(BaseFragment fragment) {
        super(fragment.getParentActivity(), true);
        final Context context = getContext();
        setCancelable(false);
        setCanDismissWithSwipe(false);
        setCanDismissWithTouchOutside(false);

        final LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(22), dp(24), dp(12));

        final TextView title = text(context, "LAZERGRAM", 22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        final TextView subtitle = text(context, "Введите ключ активации", 15);
        subtitle.setPadding(0, dp(8), 0, dp(12));
        box.addView(subtitle);

        field = new EditText(context);
        field.setHint("Ключ");
        field.setSingleLine();
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE);
        if (Build.VERSION.SDK_INT >= 26) field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        field.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        field.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        field.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) return false;
            activate();
            return true;
        });
        box.addView(field, new LinearLayout.LayoutParams(-1, -2));

        final TextView ok = text(context, "Активировать", 16);
        ok.setTypeface(Typeface.DEFAULT_BOLD);
        ok.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        ok.setBackground(Theme.createSimpleSelectorRoundRectDrawable(dp(12),
                Theme.getColor(Theme.key_featuredStickers_addButton), Theme.getColor(Theme.key_featuredStickers_addButtonPressed)));
        ok.setOnClickListener(v -> activate());
        final LinearLayout.LayoutParams okLp = new LinearLayout.LayoutParams(-1, dp(48));
        okLp.topMargin = dp(16);
        box.addView(ok, okLp);

        final TextView cancel = text(context, "Отмена", 16);
        cancel.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        cancel.setOnClickListener(v -> {
            LazerGate.setLazerGatePromptShown(true);
            dismiss();
            LazerGate.exitApp(context);
        });
        box.addView(cancel, new LinearLayout.LayoutParams(-1, dp(48)));

        final TextView forgot = text(context, "Забыли ключ?", 14);
        forgot.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        forgot.setPadding(0, dp(6), 0, dp(10));
        forgot.setOnClickListener(v -> showForgot());
        box.addView(forgot);

        setCustomView(box);
    }

    private static TextView text(Context context, CharSequence value, int size) {
        final TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setGravity(Gravity.CENTER);
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        return view;
    }

    private void activate() {
        final Context context = getContext();
        if (LazerGate.tryActivate(field.getText().toString())) {
            Toast.makeText(context, "Ключ принят", Toast.LENGTH_SHORT).show();
            AndroidUtilities.hideKeyboard(field);
            dismiss();
            AndroidUtilities.runOnUIThread(() -> LazerGate.restartApp(context), 700);
        } else {
            Toast.makeText(context, "Неверный ключ", Toast.LENGTH_SHORT).show();
        }
    }

    private void showForgot() {
        final Context context = getContext();
        AndroidUtilities.hideKeyboard(field);

        final String first = "КЛЮЧ ПРОСИ У ВЛАДЕЛЬЦА ЭТОГО TELEGRAM";
        final SpannableStringBuilder message = new SpannableStringBuilder(first);
        message.setSpan(new StyleSpan(Typeface.BOLD), 0, first.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        message.append("\n\nВЗЛОМАТЬ НЕ ПОЛУЧИТСЯ: TELEGRAM ЗАЩИЩЕН И КОДЫ ТОЖЕ\n\nВОТ ЕГО ЮЗ: ");
        final SpannableString link = new SpannableString("@LAZERGRAM");
        link.setSpan(new ClickableSpan() {
            @Override
            public void onClick(View widget) {
                Browser.openUrl(context, OWNER_URL);
            }
        }, 0, link.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        message.append(link);

        final TextView view = text(context, message, 16);
        view.setPadding(dp(24), dp(20), dp(24), dp(4));
        view.setLinkTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        view.setMovementMethod(LinkMovementMethod.getInstance());

        new AlertDialog.Builder(context)
                .setView(view)
                .setPositiveButton("Закрыть", null)
                .show();
    }

    @Override
    public void show() {
        super.show();
        showing = true;
    }

    @Override
    public void dismiss() {
        showing = false;
        super.dismiss();
    }

    @Override
    public void onBackPressed() {
        // закрыть можно только кнопками
    }
}
