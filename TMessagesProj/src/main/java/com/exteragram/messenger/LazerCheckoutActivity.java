package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.Selection;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.exteragram.messenger.LazerConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.RLottieImageView;
import org.telegram.ui.Components.RadialProgressView;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.util.ArrayList;
import java.util.Random;

/**
 * LAZERGRAM: экран Checkout «Тестовая оплата».
 * Карта / СБП / TON / Звёзды → «Проверка карты…» → (3-D Secure, код 000) → обработка → успех с чеком.
 * Всё локально: сеть не используется, реальные деньги и настоящие карты не затрагиваются.
 */
public class LazerCheckoutActivity extends BaseFragment {

    private enum Stage { FORM, CHECKING, SECURE, PROCESSING, ERROR, DONE }

    private final LazerPay.Request request;
    private LazerPay.Method method = LazerPay.Method.CARD;
    private Stage stage = Stage.FORM;
    private boolean destroyed;
    private boolean filling; // true, пока поля заполняются программно: без автоперехода и переворота
    private final ArrayList<Runnable> pending = new ArrayList<>();
    private final Random random = new Random();

    private FrameLayout root, overlay;
    private ScrollView scroll;
    private LinearLayout content, cardSection;
    private LazerBankCardView cardView;
    private EditText numberField, expiryField, cvvField, holderField;
    private TextView errorText, infoText, amountText, amountSub;
    private String sbpBank = "";
    private final TextView[] chips = new TextView[4];
    private ButtonWithCounterView payButton;

    public LazerCheckoutActivity(LazerPay.Request request) {
        this.request = request;
    }

    /** Открывает Checkout поверх переданного фрагмента. */
    public static void open(BaseFragment from, LazerPay.Request request) {
        from.presentFragment(new LazerCheckoutActivity(request));
    }

    // ------------------------------------------------------------------ жизненный цикл

    @Override
    public boolean onFragmentCreate() {
        if (!LazerGate.allow()) return false;
        return super.onFragmentCreate();
    }


    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("Оплата");
        actionBar.setAddToContainer(false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1 && onBackPressed(true)) finishFragment();
            }
        });

        root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = root;

        final int top = ActionBar.getCurrentActionBarHeight() + AndroidUtilities.statusBarHeight;

        scroll = new ScrollView(context);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setPadding(0, top, 0, dp(96));
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(8), dp(16), dp(24));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        buildSummary(context);
        buildMethods(context);
        buildCardSection(context);
        infoText = new TextView(context);
        infoText.setTextSize(14);
        infoText.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        infoText.setPadding(dp(6), dp(10), dp(6), 0);
        content.addView(infoText);

        // нижняя панель с кнопкой
        final FrameLayout bottom = new FrameLayout(context);
        bottom.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bottom.setPadding(dp(16), dp(12), dp(16), dp(12));
        payButton = new ButtonWithCounterView(context, getResourceProvider());
        payButton.setOnClickListener(v -> onPayClicked());
        bottom.addView(payButton, new FrameLayout.LayoutParams(-1, dp(52)));
        final FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, dp(76), Gravity.BOTTOM);
        root.addView(bottom, blp);

        overlay = new FrameLayout(context);
        overlay.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        overlay.setPadding(0, top, 0, 0);
        overlay.setVisibility(View.GONE);
        overlay.setClickable(true);
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));

        root.addView(actionBar, new FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        applyCardSettings();
        if (LazerPayConfig.getLazerPayAutofill()) fillTestCard();
        if (request.onlyBalance && request.stars <= 0 && request.tonNano <= 0) request.onlyBalance = false;
        if (request.onlyBalance) {
            chips[LazerPay.Method.CARD.ordinal()].setVisibility(View.GONE);
            chips[LazerPay.Method.SBP.ordinal()].setVisibility(View.GONE);
        }
        selectMethod(available(request.defaultMethod) ? request.defaultMethod : LazerPay.Method.CARD, false);
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getParentActivity() != null) AndroidUtilities.requestAdjustResize(getParentActivity(), classGuid);
    }

    @Override
    public void onPause() {
        super.onPause();
        if (getParentActivity() != null) AndroidUtilities.removeAdjustResize(getParentActivity(), classGuid);
    }

    @Override
    public void onFragmentDestroy() {
        destroyed = true;
        for (Runnable r : pending) AndroidUtilities.cancelRunOnUIThread(r);
        pending.clear();
        super.onFragmentDestroy();
    }

    @Override
    public boolean isSwipeBackEnabled(android.view.MotionEvent event) {
        return stage == Stage.FORM || stage == Stage.DONE;
    }

    @Override
    public boolean onBackPressed(boolean invoked) {
        switch (stage) {
            case CHECKING:
            case PROCESSING:
                return false; // платёж «в пути», выйти нельзя
            case SECURE:
            case ERROR:
                if (invoked) backToForm();
                return false;
            default:
                return super.onBackPressed(invoked);
        }
    }

    private void later(long ms, Runnable r) {
        final Runnable[] holder = new Runnable[1];
        holder[0] = () -> {
            pending.remove(holder[0]);
            if (!destroyed) r.run();
        };
        pending.add(holder[0]);
        AndroidUtilities.runOnUIThread(holder[0], ms);
    }

    // ------------------------------------------------------------------ вёрстка

    private GradientDrawable panelBg() {
        final GradientDrawable g = new GradientDrawable();
        g.setColor((Theme.getColor(Theme.key_windowBackgroundWhite) & 0x00FFFFFF) | 0xEE000000);
        g.setCornerRadius(dp(18));
        g.setStroke(dp(1), (Theme.getColor(Theme.key_windowBackgroundWhiteBlackText) & 0x00FFFFFF) | 0x14000000);
        return g;
    }

    private LinearLayout panel(Context c) {
        final LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(panelBg());
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        return l;
    }

    private TextView header(Context c, String t) {
        final TextView h = new TextView(c);
        h.setText(t);
        h.setTextSize(13);
        h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setLetterSpacing(0.06f);
        h.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
        h.setPadding(dp(6), dp(16), dp(6), dp(8));
        return h;
    }

    private void buildSummary(Context c) {
        content.addView(header(c, "ТОВАР"));
        final LinearLayout p = panel(c);
        final TextView title = new TextView(c);
        title.setText(request.title);
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        p.addView(title);
        if (request.subtitle != null && !request.subtitle.isEmpty()) {
            final TextView sub = new TextView(c);
            sub.setText(request.subtitle);
            sub.setTextSize(14);
            sub.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            sub.setPadding(0, dp(4), 0, 0);
            p.addView(sub);
        }
        amountText = new TextView(c);
        amountText.setTextSize(28);
        amountText.setTypeface(Typeface.DEFAULT_BOLD);
        amountText.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        amountText.setPadding(0, dp(10), 0, 0);
        p.addView(amountText);
        amountSub = new TextView(c);
        amountSub.setTextSize(14);
        amountSub.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        amountSub.setVisibility(View.GONE);
        p.addView(amountSub);
        content.addView(p);
    }

    private void buildMethods(Context c) {
        content.addView(header(c, "СПОСОБ ОПЛАТЫ"));
        final LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final LazerPay.Method[] all = LazerPay.Method.values();
        for (int i = 0; i < all.length; i++) {
            final LazerPay.Method m = all[i];
            final TextView t = new TextView(c);
            t.setText(m.title);
            t.setGravity(Gravity.CENTER);
            t.setTextSize(14);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setPadding(0, dp(12), 0, dp(12));
            t.setOnClickListener(v -> onMethodTap(m));
            chips[i] = t;
            final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(i == 0 ? 0 : dp(4), 0, i == all.length - 1 ? 0 : dp(4), 0);
            row.addView(t, lp);
        }
        content.addView(row);
    }

    private boolean available(LazerPay.Method m) {
        switch (m) {
            case STARS: return request.stars > 0;
            case TON: return request.tonNano > 0;
            default: return !request.onlyBalance;
        }
    }

    private void onMethodTap(LazerPay.Method m) {
        if (stage != Stage.FORM) return;
        if (!available(m)) {
            BulletinFactory.of(this).createErrorBulletin("Этот способ недоступен для данного товара").show();
            return;
        }
        selectMethod(m, true);
    }

    private void selectMethod(LazerPay.Method m, boolean animate) {
        method = m;
        if (animate && Build.VERSION.SDK_INT >= 19) {
            try { android.transition.TransitionManager.beginDelayedTransition(content); } catch (Throwable ignore) {}
        }
        final LazerPay.Method[] all = LazerPay.Method.values();
        for (int i = 0; i < all.length; i++) {
            final boolean sel = all[i] == m;
            final GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(14));
            g.setColor(sel ? Theme.getColor(Theme.key_featuredStickers_addButton) : ((Theme.getColor(Theme.key_windowBackgroundWhite) & 0x00FFFFFF) | 0xEE000000));
            chips[i].setBackground(g);
            chips[i].setTextColor(sel ? Color.WHITE : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            chips[i].setAlpha(available(all[i]) ? 1f : 0.35f);
        }
        cardSection.setVisibility(m == LazerPay.Method.CARD ? View.VISIBLE : View.GONE);
        switch (m) {
            case SBP:
                infoText.setText("Откроется демо-подтверждение в банке. Приложение банка не запускается, деньги не списываются.");
                infoText.setVisibility(View.VISIBLE);
                break;
            case STARS:
                infoText.setText("Спишется с локального баланса звёзд. Сейчас: " + LazerConfig.getLazerLocalStars() + " ⭐. Настоящие звёзды не затрагиваются.");
                infoText.setVisibility(View.VISIBLE);
                break;
            case TON:
                infoText.setText("Спишется с локального баланса TON. Сейчас: " + LazerConfig.lazerFormatTon(LazerConfig.getLazerLocalTonNano()) + " TON. Настоящий TON не затрагивается.");
                infoText.setVisibility(View.VISIBLE);
                break;
            default:
                infoText.setVisibility(View.GONE);
        }
        final String amount = amountFor(m);
        amountText.setText(amount);
        if (m == LazerPay.Method.STARS && request.stars > 0) {
            amountSub.setText("\u2248 " + LazerPay.starsKzt(request.stars));
            amountSub.setVisibility(View.VISIBLE);
        } else {
            amountSub.setVisibility(View.GONE);
        }
        payButton.setText("Оплатить " + amount, animate);
    }

    private String amountFor(LazerPay.Method m) {
        switch (m) {
            case STARS: return request.stars + " ⭐";
            case TON: return LazerConfig.lazerFormatTon(request.tonNano) + " TON";
            default: return request.cardAmount == null || request.cardAmount.isEmpty() ? "—" : request.cardAmount;
        }
    }

    // ------------------------------------------------------------------ форма карты

    private EditText field(Context c, String hint, int inputType, int maxLen) {
        final EditText e = new EditText(c);
        e.setHint(hint);
        e.setInputType(inputType);
        e.setSingleLine();
        e.setTextSize(17);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLen)});
        e.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        e.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        final GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(12));
        g.setColor((Theme.getColor(Theme.key_windowBackgroundGray) & 0x00FFFFFF) | 0xCC000000);
        e.setBackground(g);
        e.setOnFocusChangeListener((v, has) -> {
            if (has) scrollToCard();
        });
        return e;
    }

    private void buildCardSection(Context c) {
        cardSection = new LinearLayout(c);
        cardSection.setOrientation(LinearLayout.VERTICAL);

        cardView = new LazerBankCardView(c);
        final LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(18);
        clp.bottomMargin = dp(4);
        cardSection.addView(cardView, clp);

        final TextView hint = new TextView(c);
        hint.setText("Нажми на карту, чтобы перевернуть. Проведи пальцем, чтобы наклонить");
        hint.setTextSize(12);
        hint.setGravity(Gravity.CENTER);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        cardSection.addView(hint);

        cardSection.addView(header(c, "ДАННЫЕ КАРТЫ"));
        final LinearLayout p = panel(c);

        numberField = field(c, "Номер карты", InputType.TYPE_CLASS_NUMBER, 19);
        numberField.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        numberField.addTextChangedListener(new NumberWatcher());
        p.addView(numberField, mp(0));

        final LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        expiryField = field(c, "ММ/ГГ", InputType.TYPE_CLASS_NUMBER, 5);
        expiryField.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        expiryField.addTextChangedListener(new ExpiryWatcher());
        cvvField = field(c, "CVV", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD, 3);
        cvvField.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        cvvField.addTextChangedListener(simpleWatcher(s -> cardView.setCvv(s)));
        cvvField.setOnFocusChangeListener((v, has) -> {
            if (!filling) cardView.flipTo(has, true); // CVV на обороте
            if (has) scrollToCard();
        });
        final LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l1.rightMargin = dp(5);
        final LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l2.leftMargin = dp(5);
        row.addView(expiryField, l1);
        row.addView(cvvField, l2);
        p.addView(row, mp(10));

        holderField = field(c, "Имя держателя", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS, 26);
        holderField.setText("LAZER USER");
        holderField.setImeOptions(EditorInfo.IME_ACTION_DONE);
        holderField.addTextChangedListener(simpleWatcher(s -> cardView.setHolder(s)));
        holderField.setOnEditorActionListener((v, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) { AndroidUtilities.hideKeyboard(v); v.clearFocus(); return true; }
            return false;
        });
        p.addView(holderField, mp(10));

        final TextView fill = new TextView(c);
        fill.setText("Подставить тестовую карту");
        fill.setTextSize(15);
        fill.setTypeface(Typeface.DEFAULT_BOLD);
        fill.setGravity(Gravity.CENTER);
        fill.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        fill.setPadding(0, dp(14), 0, dp(4));
        fill.setOnClickListener(v -> {
            AndroidUtilities.hideKeyboard(v);
            fillTestCard();
        });
        p.addView(fill);
        cardSection.addView(p);

        errorText = new TextView(c);
        errorText.setTextSize(14);
        errorText.setTextColor(Theme.getColor(Theme.key_text_RedBold));
        errorText.setPadding(dp(6), dp(10), dp(6), 0);
        errorText.setVisibility(View.GONE);
        cardSection.addView(errorText);

        content.addView(cardSection);
    }

    /** Держит карту на виду, пока открыта клавиатура. Координаты считаются от контента ScrollView. */
    private void scrollToCard() {
        if (scroll == null || cardSection == null || cardView == null) return;
        scroll.postDelayed(() -> {
            if (!destroyed) scroll.smoothScrollTo(0, Math.max(0, cardSection.getTop() + cardView.getTop() - dp(8)));
        }, 120); // ждём, пока adjustResize отработает
    }

    private LinearLayout.LayoutParams mp(int topDp) {
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        return lp;
    }

    private interface StringSink { void put(String s); }

    private TextWatcher simpleWatcher(StringSink sink) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { sink.put(e.toString()); }
        };
    }

    private void applyCardSettings() {
        cardView.setCardStyle(LazerPay.Style.of(LazerPayConfig.getLazerPayCardStyle()));
        cardView.setNetworkMode(LazerPay.Network.of(LazerPayConfig.getLazerPayNetwork()));
        cardView.setShowCvv(LazerPayConfig.getLazerPayShowCvv());
    }

    private void fillTestCard() {
        filling = true;
        numberField.setText(LazerPay.formatNumber(LazerPay.TEST_NUMBER));
        expiryField.setText(LazerPay.TEST_EXPIRY);
        cvvField.setText(LazerPay.TEST_CVV);
        filling = false;
        cardView.flipTo(false, false);
        errorText.setVisibility(View.GONE);
    }

    /**
     * Номер: группы по 4. Курсор считается по числу цифр слева, поэтому правка в середине не прыгает в конец.
     * Backspace на пробеле удаляет и предыдущую цифру, иначе пробел тут же вернётся и курсор «застрянет».
     */
    private class NumberWatcher implements TextWatcher {
        private boolean busy;
        private int deletedSpaceAt = -1;

        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            deletedSpaceAt = (count == 1 && after == 0 && s.charAt(start) == ' ') ? start : -1;
        }
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}

        @Override
        public void afterTextChanged(Editable e) {
            if (busy) return;
            busy = true;
            String digits = LazerPay.digits(e);
            int digitsBefore = 0;
            final int sel = Math.min(Selection.getSelectionEnd(e), e.length());
            for (int i = 0; i < sel; i++) if (Character.isDigit(e.charAt(i))) digitsBefore++;
            if (deletedSpaceAt >= 0) {
                int idx = 0;
                for (int i = 0; i < deletedSpaceAt && i < e.length(); i++) if (Character.isDigit(e.charAt(i))) idx++;
                if (idx > 0) {
                    digits = digits.substring(0, idx - 1) + digits.substring(idx);
                    digitsBefore = idx - 1;
                }
                deletedSpaceAt = -1;
            }
            if (digits.length() > 16) digits = digits.substring(0, 16);
            final String f = LazerPay.formatNumber(digits);
            if (!f.contentEquals(e)) e.replace(0, e.length(), f);
            int pos = 0, cnt = 0;
            while (pos < f.length() && cnt < digitsBefore) { if (Character.isDigit(f.charAt(pos))) cnt++; pos++; }
            Selection.setSelection(e, Math.min(pos, e.length()));
            cardView.setNumber(digits);
            busy = false;
            if (!filling && digits.length() == 16 && numberField.hasFocus()) expiryField.requestFocus();
        }
    }

    /** Срок ММ/ГГ: «3» → «03», слэш появляется только вместе с третьей цифрой, так что Backspace не залипает. */
    private class ExpiryWatcher implements TextWatcher {
        private boolean busy;
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}

        @Override
        public void afterTextChanged(Editable e) {
            if (busy) return;
            busy = true;
            String digits = LazerPay.digits(e);
            if (digits.length() == 1 && digits.charAt(0) > '1' && e.length() == 1) digits = "0" + digits;
            if (digits.length() > 4) digits = digits.substring(0, 4);
            final String f = LazerPay.formatExpiry(digits);
            if (!f.contentEquals(e)) e.replace(0, e.length(), f);
            Selection.setSelection(e, e.length());
            cardView.setExpiry(f);
            busy = false;
            if (!filling && digits.length() == 4 && expiryField.hasFocus()) cvvField.requestFocus();
        }
    }

    // ------------------------------------------------------------------ оплата

    private void onPayClicked() {
        if (stage != Stage.FORM) return;
        AndroidUtilities.hideKeyboard(root);
        final View focus = root.findFocus();
        if (focus != null) focus.clearFocus();
        errorText.setVisibility(View.GONE);

        switch (method) {
            case CARD: {
                final String err = LazerPay.validate(numberField.getText().toString(), expiryField.getText().toString(), cvvField.getText().toString());
                if (err != null) {
                    errorText.setText(err);
                    errorText.setVisibility(View.VISIBLE);
                    haptic(false);
                    scroll.post(() -> scroll.smoothScrollTo(0, cardSection.getTop() + errorText.getBottom()));
                    return;
                }
                startFlow(true);
                break;
            }
            case SBP:
                pickSbpBank();
                break;
            case STARS:
                if (!LazerConfig.getLazerLocalStarsEnabled()) { showError("Локальные звёзды выключены", "Включи их в настройках LAZERGRAM"); return; }
                if (LazerConfig.getLazerLocalStars() < request.stars) { showError("Недостаточно средств", "Локальных звёзд: " + LazerConfig.getLazerLocalStars()); return; }
                startBalanceFlow();
                break;
            case TON:
                if (!LazerConfig.getLazerLocalTonEnabled()) { showError("Локальный TON выключен", "Включи его в настройках LAZERGRAM"); return; }
                if (LazerConfig.getLazerLocalTonNano() < request.tonNano) { showError("Недостаточно средств", "Локальный баланс TON меньше суммы"); return; }
                startBalanceFlow();
                break;
        }
    }

    private static final String[] SBP_BANKS = {"Kaspi Bank", "Halyk Bank", "Сбербанк", "Т-Банк", "Альфа-Банк", "ВТБ"};

    private void pickSbpBank() {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        new org.telegram.ui.ActionBar.AlertDialog.Builder(ctx)
                .setTitle("Выбери банк")
                .setItems(SBP_BANKS, (d, which) -> {
                    sbpBank = SBP_BANKS[which];
                    startFlow(false);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void startFlow(boolean card) {
        stage = Stage.CHECKING;
        showOverlay(progressView(card ? "Проверка карты…" : "Подтверждение в банке…", card ? "Проверяем реквизиты и лимиты (демо)" : "Открываем " + sbpBank + " (демо)"));
        later(card ? 900 : 1200, () -> {
            if (card && LazerPayConfig.getLazerPay3ds()) show3ds(); else process();
        });
    }

    private void startBalanceFlow() {
        stage = Stage.PROCESSING;
        showOverlay(progressView("Обработка платежа…", "Списываем с локального баланса"));
        later(700, this::succeed);
    }

    private void process() {
        stage = Stage.PROCESSING;
        showOverlay(progressView("Авторизация платежа…", "Связь с банком-эмитентом"));
        later(600, () -> { if (stage == Stage.PROCESSING) showOverlay(progressView("Резервирование средств…", "Не закрывай экран")); });
        later(1000 + random.nextInt(1000), () -> {
            if (LazerPayConfig.getLazerPayFail()) {
                if (LazerPayConfig.getLazerPayFailType() == 1) showError("Недостаточно средств", "Банк отклонил платёж (симуляция). Деньги не списывались");
                else showError("Карта отклонена", "Банк отклонил платёж (симуляция). Деньги не списывались");
            } else {
                succeed();
            }
        });
    }

    private void succeed() {
        stage = Stage.DONE;
        // локальное списание для способов «Звёзды» и «TON»
        if (method == LazerPay.Method.STARS) {
            LazerConfig.setLazerLocalStars(Math.max(0, LazerConfig.getLazerLocalStars() - request.stars));
            NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated);
        } else if (method == LazerPay.Method.TON) {
            LazerConfig.setLazerLocalTonNano(Math.max(0, LazerConfig.getLazerLocalTonNano() - request.tonNano));
            NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated);
        }

        final LazerPay.Receipt r = new LazerPay.Receipt();
        r.id = LazerPay.newReceiptId();
        r.time = System.currentTimeMillis();
        r.title = request.title;
        r.amount = amountFor(method);
        if (method == LazerPay.Method.CARD) {
            final String d = LazerPay.digits(numberField.getText());
            r.last4 = d.length() >= 4 ? d.substring(d.length() - 4) : ""; // полный номер нигде не сохраняется
            r.expiry = expiryField.getText().toString();
            final LazerPay.Network n = LazerPay.Network.of(LazerPayConfig.getLazerPayNetwork());
            r.method = "Карта " + (n == LazerPay.Network.AUTO ? LazerPay.detectNetwork(d) : n).title;
        } else if (method == LazerPay.Method.SBP) {
            r.method = sbpBank.isEmpty() ? "СБП" : "СБП \u00B7 " + sbpBank;
        } else {
            r.method = method.title + " (локально)";
        }
        LazerPay.addReceipt(r);

        if (request.onGrant != null) {
            try { request.onGrant.run(); } catch (Throwable t) { org.telegram.messenger.FileLog.e(t); }
        }
        haptic(true);
        showOverlay(successView(r));
    }

    private void showError(String title, String sub) {
        stage = Stage.ERROR;
        haptic(false);
        showOverlay(errorView(title, sub));
    }

    private void backToForm() {
        stage = Stage.FORM;
        hideOverlay();
    }

    // ------------------------------------------------------------------ экраны состояний

    private void showOverlay(View v) {
        overlay.removeAllViews();
        overlay.addView(v, new FrameLayout.LayoutParams(-1, -1));
        if (overlay.getVisibility() != View.VISIBLE) {
            overlay.setAlpha(0f);
            overlay.setVisibility(View.VISIBLE);
            overlay.animate().alpha(1f).setDuration(180).start();
        }
    }

    private void hideOverlay() {
        overlay.animate().alpha(0f).setDuration(160).withEndAction(() -> {
            overlay.setVisibility(View.GONE);
            overlay.removeAllViews();
        }).start();
    }

    private LinearLayout centered(Context c) {
        final LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(dp(24), dp(24), dp(24), dp(24));
        return l;
    }

    private TextView bigTitle(Context c, String t) {
        final TextView v = new TextView(c);
        v.setText(t);
        v.setTextSize(22);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER);
        v.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        return v;
    }

    private TextView subText(Context c, String t) {
        final TextView v = new TextView(c);
        v.setText(t);
        v.setTextSize(15);
        v.setGravity(Gravity.CENTER);
        v.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        v.setPadding(0, dp(8), 0, 0);
        return v;
    }

    private View progressView(String title, String sub) {
        final Context c = getContext();
        final FrameLayout wrap = new FrameLayout(c);
        final LinearLayout l = centered(c);
        final RadialProgressView spinner = new RadialProgressView(c);
        spinner.setSize(dp(48));
        spinner.setProgressColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        l.addView(spinner, new LinearLayout.LayoutParams(dp(64), dp(64)));
        final TextView t = bigTitle(c, title);
        t.setPadding(0, dp(20), 0, 0);
        l.addView(t);
        l.addView(subText(c, sub));
        wrap.addView(l, new FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        return wrap;
    }

    private int secureAttempts;
    private int resendLeft;
    private TextView resendView;

    private LinearLayout infoRow(Context c, String name, String value) {
        final LinearLayout line = new LinearLayout(c);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setPadding(0, dp(7), 0, dp(7));
        final TextView a = new TextView(c);
        a.setText(name);
        a.setTextSize(14);
        a.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        line.addView(a, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.4f));
        final TextView b = new TextView(c);
        b.setText(value);
        b.setTextSize(14);
        b.setGravity(Gravity.END);
        b.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        line.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.6f));
        return line;
    }

    /** Страница банка «Подтверждение платежа»: реквизиты платежа, SMS-код, три попытки, повторная отправка через 30 с. */
    private void show3ds() {
        stage = Stage.SECURE;
        secureAttempts = 0;
        resendLeft = 30;
        final Context c = getContext();
        final ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        final LinearLayout l = centered(c);
        l.setGravity(Gravity.CENTER_HORIZONTAL);

        final TextView icon = new TextView(c);
        icon.setText("\uD83D\uDD12");
        icon.setTextSize(38);
        l.addView(icon);
        final TextView t = bigTitle(c, "Подтверждение платежа");
        t.setPadding(0, dp(10), 0, 0);
        l.addView(t);
        l.addView(subText(c, "3-D Secure. Банк-эмитент проверяет, что платёж делаешь ты"));

        final LinearLayout info = panel(c);
        final LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        ilp.topMargin = dp(18);
        final String d = LazerPay.digits(numberField.getText());
        info.addView(infoRow(c, "Магазин", "LAZERGRAM"));
        info.addView(infoRow(c, "Сумма", amountFor(method)));
        info.addView(infoRow(c, "Карта", "\u2022\u2022\u2022\u2022 " + (d.length() >= 4 ? d.substring(d.length() - 4) : "")));
        info.addView(infoRow(c, "Дата", LazerPay.formatDate(System.currentTimeMillis())));
        l.addView(info, ilp);

        final TextView sms = subText(c, "Мы отправили SMS с кодом подтверждения на номер, привязанный к карте. Тестовый код: " + LazerPayConfig.getLazerPay3dsCode());
        sms.setPadding(dp(8), dp(18), dp(8), 0);
        l.addView(sms);

        final EditText code = field(c, "Код из SMS", InputType.TYPE_CLASS_NUMBER, 6);
        code.setGravity(Gravity.CENTER);
        code.setTextSize(22);
        code.setLetterSpacing(0.3f);
        code.setImeOptions(EditorInfo.IME_ACTION_DONE);
        final LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(200), ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(16);
        l.addView(code, clp);

        final TextView err = new TextView(c);
        err.setTextSize(14);
        err.setGravity(Gravity.CENTER);
        err.setTextColor(Theme.getColor(Theme.key_text_RedBold));
        err.setPadding(0, dp(8), 0, 0);
        err.setVisibility(View.GONE);
        l.addView(err);

        final ButtonWithCounterView ok = new ButtonWithCounterView(c, getResourceProvider());
        ok.setText("Подтвердить", false);
        final Runnable confirm = () -> {
            if (LazerPayConfig.getLazerPay3dsCode().equals(LazerPay.digits(code.getText()))) {
                AndroidUtilities.hideKeyboard(code);
                process();
                return;
            }
            secureAttempts++;
            haptic(false);
            if (secureAttempts >= 3) {
                AndroidUtilities.hideKeyboard(code);
                showError("Платёж отклонён", "Превышено число попыток ввода кода. Деньги не списывались");
            } else {
                err.setText("Неверный код. Осталось попыток: " + (3 - secureAttempts));
                err.setVisibility(View.VISIBLE);
            }
        };
        ok.setOnClickListener(v -> confirm.run());
        code.setOnEditorActionListener((v, id, ev) -> { if (id == EditorInfo.IME_ACTION_DONE) { confirm.run(); return true; } return false; });
        final LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(52));
        blp.topMargin = dp(18);
        l.addView(ok, blp);

        resendView = new TextView(c);
        resendView.setTextSize(14);
        resendView.setGravity(Gravity.CENTER);
        resendView.setPadding(dp(16), dp(16), dp(16), dp(4));
        resendView.setOnClickListener(v -> {
            if (resendLeft > 0) return;
            resendLeft = 30;
            err.setVisibility(View.GONE);
            BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, "Код отправлен повторно. Тестовый код: " + LazerPayConfig.getLazerPay3dsCode()).show();
            updateResend();
            tickResend();
        });
        l.addView(resendView);
        updateResend();
        tickResend();

        final TextView cancel = new TextView(c);
        cancel.setText("Отмена");
        cancel.setTextSize(15);
        cancel.setTypeface(Typeface.DEFAULT_BOLD);
        cancel.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        cancel.setPadding(dp(16), dp(12), dp(16), dp(8));
        cancel.setOnClickListener(v -> { AndroidUtilities.hideKeyboard(code); backToForm(); });
        l.addView(cancel);

        sv.addView(l, new ScrollView.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
        showOverlay(sv);
        code.requestFocus();
        code.postDelayed(() -> {
            final InputMethodManager imm = (InputMethodManager) c.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && !destroyed && stage == Stage.SECURE) imm.showSoftInput(code, InputMethodManager.SHOW_IMPLICIT);
        }, 250);
    }

    private void updateResend() {
        if (resendView == null) return;
        if (resendLeft > 0) {
            resendView.setText(String.format(java.util.Locale.US, "Отправить код повторно через 0:%02d", resendLeft));
            resendView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        } else {
            resendView.setText("Отправить код ещё раз");
            resendView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        }
    }

    private void tickResend() {
        later(1000, () -> {
            if (stage != Stage.SECURE || resendLeft <= 0) return;
            resendLeft--;
            updateResend();
            if (resendLeft > 0) tickResend();
        });
    }

    private View errorView(String title, String sub) {
        final Context c = getContext();
        final FrameLayout wrap = new FrameLayout(c);
        final LinearLayout l = centered(c);
        final TextView x = new TextView(c);
        x.setText("✕");
        x.setTextSize(40);
        x.setTextColor(Color.WHITE);
        x.setGravity(Gravity.CENTER);
        final GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Theme.getColor(Theme.key_text_RedBold));
        x.setBackground(circle);
        l.addView(x, new LinearLayout.LayoutParams(dp(88), dp(88)));
        final TextView t = bigTitle(c, title);
        t.setPadding(0, dp(20), 0, 0);
        l.addView(t);
        l.addView(subText(c, sub));

        final ButtonWithCounterView retry = new ButtonWithCounterView(c, getResourceProvider());
        retry.setText("Повторить", false);
        retry.setOnClickListener(v -> backToForm());
        final LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(52));
        blp.topMargin = dp(26);
        l.addView(retry, blp);

        final TextView close = new TextView(c);
        close.setText("Закрыть");
        close.setTextSize(15);
        close.setTypeface(Typeface.DEFAULT_BOLD);
        close.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        close.setPadding(dp(16), dp(16), dp(16), dp(8));
        close.setOnClickListener(v -> finishFragment());
        l.addView(close);
        wrap.addView(l, new FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        return wrap;
    }

    private View successView(LazerPay.Receipt r) {
        final Context c = getContext();
        final ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        final LinearLayout l = centered(c);
        l.setGravity(Gravity.CENTER);

        final RLottieImageView check = new RLottieImageView(c);
        check.setAnimation(R.raw.payment_success, 110, 110);
        l.addView(check, new LinearLayout.LayoutParams(dp(110), dp(110)));
        check.playAnimation();

        l.addView(bigTitle(c, "Оплата прошла"));
        final String grant = request.grantText == null ? "" : request.grantText;
        l.addView(subText(c, grant.isEmpty() ? "Тестовый платёж выполнен" : grant));

        if (LazerPayConfig.getLazerPayShowReceipt()) {
            final LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = dp(22);
            l.addView(new LazerReceiptView(c, r), rlp);
        }

        final ButtonWithCounterView done = new ButtonWithCounterView(c, getResourceProvider());
        done.setText("Готово", false);
        done.setOnClickListener(v -> finishFragment());
        final LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(52));
        blp.topMargin = dp(22);
        l.addView(done, blp);

        sv.addView(l, new ScrollView.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    // ------------------------------------------------------------------ звук и вибрация

    private void haptic(boolean success) {
        if (!LazerPayConfig.getLazerPaySoundHaptic() || root == null) return;
        try {
            final int type;
            if (Build.VERSION.SDK_INT >= 30) type = success ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.REJECT;
            else type = HapticFeedbackConstants.LONG_PRESS;
            root.performHapticFeedback(type, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
        } catch (Throwable ignore) {}
        if (!success) return;
        try {
            final ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60);
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 180);
            AndroidUtilities.runOnUIThread(tg::release, 500);
        } catch (Throwable ignore) {}
    }
}
