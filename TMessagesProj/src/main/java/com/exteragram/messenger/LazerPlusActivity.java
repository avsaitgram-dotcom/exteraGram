/*
 * LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 */
package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.exteragram.messenger.preferences.appearance.AppearancePreferencesActivity;

import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.MessagesController;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.CacheControlActivity;
import org.telegram.ui.DataSettingsActivity;
import org.telegram.ui.LanguageSelectActivity;
import org.telegram.ui.LiteModeSettingsActivity;
import org.telegram.ui.ThemeActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class LazerPlusActivity extends BaseFragment {

    private static final int PICK_FONT = 7402;

    private LinearLayout content;
    private LinearLayout card;
    private final List<LinearLayout> cards = new ArrayList<>();
    private TextView fontPreview;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Расширенные настройки");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), dp(12), dp(12), dp(32));
        final ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        scroll.addView(content);
        build(context);
        fragmentView = scroll;
        return fragmentView;
    }

    private void build(Context context) {
        content.removeAllViews();
        cards.clear();
        final EditText search = new EditText(context);
        search.setHint("Поиск по настройкам");
        search.setSingleLine();
        search.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        search.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString().trim().toLowerCase());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        content.addView(search);

        section(context, "Интерфейс и язык");
        row("Цвета и темы", () -> presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC)));
        row("Внешний вид и нижняя панель", () -> presentFragment(new AppearancePreferencesActivity()));
        row("Язык приложения и перевода", () -> presentFragment(new LanguageSelectActivity()));

        section(context, "Свой шрифт (TTF, OTF, TTC)");
        fontPreview = row("Предпросмотр: Привет, LAZERGRAM! Aa 123", null);
        fontPreview.setTypeface(LazerPlus.typeface());
        row("Выбрать файл шрифта", () -> {
            final Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, PICK_FONT);
        });
        row("Сбросить шрифт", () -> {
            LazerPlus.fontFile().delete();
            fontPreview.setTypeface(Typeface.DEFAULT);
            toast("Перезапустите приложение");
        });
        row("Шрифт применяется к заголовкам и тексту сообщений после перезапуска", null);

        section(context, "Стиль чатов");
        final TextView bubble = row("Так выглядит сообщение", null);
        final int[] style = {SharedConfig.fontSize, SharedConfig.bubbleRadius};
        preview(bubble, style);
        slider(context, "Размер текста", 12, 30, style, 0, bubble);
        slider(context, "Скругление сообщений", 0, 17, style, 1, bubble);
        row("Применить", () -> apply(style[0], style[1]));
        row("Сохранить как мой стиль", () -> {
            LazerPlus.prefs().edit().putInt("style_size", style[0]).putInt("style_radius", style[1]).apply();
            toast("Стиль сохранён");
        });
        row("Вернуть мой стиль", () -> {
            apply(LazerPlus.prefs().getInt("style_size", 16), LazerPlus.prefs().getInt("style_radius", 17));
            build(context);
        });

        section(context, "Входящие звонки");
        final String[] modes = {"Обычный", "Не показывать на этом телефоне", "Отклонять как «занято»"};
        final TextView[] mode = new TextView[1];
        mode[0] = row("Режим: " + modes[LazerPlus.prefs().getInt("call_mode", 0)], () -> {
            final int next = (LazerPlus.prefs().getInt("call_mode", 0) + 1) % modes.length;
            LazerPlus.prefs().edit().putInt("call_mode", next).apply();
            mode[0].setText("Режим: " + modes[next]);
        });

        section(context, "Серия активности");
        final TextView stats = row("", null);
        stats.setText("Дней подряд: " + LazerPlus.streak() + " · Рекорд: " + LazerPlus.record()
                + " · Всего дней: " + LazerPlus.days().size());
        card.addView(new Chart(context), new LinearLayout.LayoutParams(-1, dp(120)));
        row("Открытия приложения за 7 дней. Это не переписка с конкретным человеком", null);
        row("Восстановить вчерашний день (раз в неделю)", () -> {
            if (LazerPlus.restore()) build(context);
            else toast("Восстанавливать нечего или уже использовано на этой неделе");
        });
        hold(row("Удерживайте 5 секунд, чтобы сбросить серию", null), context);

        section(context, "Оптимизация");
        row("Очистить временный кэш приложения", () -> {
            final long freed = clean(context.getCacheDir());
            toast("Освобождено " + String.format(java.util.Locale.US, "%.1f", freed / 1048576f) + " МБ");
        });
        row("Кэш медиа и память", () -> presentFragment(new CacheControlActivity()));
        row("Автозагрузка медиа", () -> presentFragment(new DataSettingsActivity()));
        row("Анимации и экономия ресурсов", () -> presentFragment(new LiteModeSettingsActivity()));
    }

    private void apply(int size, int radius) {
        SharedConfig.fontSize = size;
        SharedConfig.fontSizeIsDefault = false;
        SharedConfig.bubbleRadius = radius;
        MessagesController.getGlobalMainSettings().edit()
                .putInt("fons_size", size).putInt("bubbleRadius", radius).apply();
        Theme.createChatResources(getParentActivity(), false);
        toast("Применено. Откройте чат заново");
    }

    private void preview(TextView view, int[] style) {
        final GradientDrawable shape = new GradientDrawable();
        shape.setColor(Theme.getColor(Theme.key_chat_outBubble));
        shape.setCornerRadius(dp(style[1]));
        view.setBackground(shape);
        view.setTextSize(style[0]);
        view.setTextColor(Theme.getColor(Theme.key_chat_messageTextOut));
        view.setPadding(dp(14), dp(10), dp(14), dp(10));
    }

    private void slider(Context context, String title, int min, int max, int[] style, int index, TextView bubble) {
        row(title, null);
        final SeekBar bar = new SeekBar(context);
        bar.setMax(max - min);
        bar.setProgress(style[index] - min);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                style[index] = min + progress;
                preview(bubble, style);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        card.addView(bar, new LinearLayout.LayoutParams(-1, dp(40)));
    }

    private void hold(TextView view, Context context) {
        final Runnable reset = () -> {
            LazerPlus.resetStreak();
            toast("Серия сброшена");
            build(context);
        };
        view.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
                v.animate().alpha(.3f).setDuration(5000).start();
                handler.postDelayed(reset, 5000);
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                handler.removeCallbacks(reset);
                v.animate().cancel();
                v.setAlpha(1f);
            }
            return true;
        });
    }

    private void section(Context context, String title) {
        card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(10), dp(16), dp(10));
        final GradientDrawable shape = new GradientDrawable();
        shape.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        shape.setCornerRadius(dp(20));
        card.setBackground(shape);
        card.setTag(title.toLowerCase());
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);
        content.addView(card, lp);
        cards.add(card);
        row(title, null).setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
    }

    private TextView row(String title, Runnable action) {
        final TextView view = new TextView(card.getContext());
        view.setText(title);
        view.setTextSize(15);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setPadding(0, dp(10), 0, dp(10));
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        if (action != null) {
            view.setText(title + "  ›");
            view.setOnClickListener(v -> action.run());
        }
        card.addView(view);
        return view;
    }

    /** Показывает только карточки, где название раздела или строки совпадает с запросом. */
    private void filter(String query) {
        for (LinearLayout item : cards) {
            boolean match = query.isEmpty() || ((String) item.getTag()).contains(query);
            for (int i = 0; !match && i < item.getChildCount(); i++) {
                final View child = item.getChildAt(i);
                match = child instanceof TextView && ((TextView) child).getText().toString().toLowerCase().contains(query);
            }
            item.setVisibility(match ? View.VISIBLE : View.GONE);
        }
    }

    private static long clean(File dir) {
        long freed = 0;
        final File[] files = dir.listFiles();
        if (files == null) return 0;
        for (File file : files) {
            if (file.isDirectory()) {
                freed += clean(file);
            } else {
                final long size = file.length();
                if (file.delete()) freed += size;
            }
        }
        return freed;
    }

    private void toast(String value) {
        if (getParentActivity() != null) Toast.makeText(getParentActivity(), value, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != PICK_FONT || resultCode != Activity.RESULT_OK || data == null || getParentActivity() == null) return;
        final Uri uri = data.getData();
        final File temp = new File(LazerPlus.fontFile().getPath() + ".tmp");
        try (InputStream in = getParentActivity().getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(temp)) {
            final byte[] buffer = new byte[65536];
            long total = 0;
            for (int n; (n = in.read(buffer)) > 0; ) {
                total += n;
                if (total > 30 * 1024 * 1024) throw new IllegalStateException("too big");
                out.write(buffer, 0, n);
            }
            out.flush();
            final Typeface loaded = android.os.Build.VERSION.SDK_INT >= 26
                    ? new Typeface.Builder(temp).build() : Typeface.createFromFile(temp);
            if (loaded == null || !temp.renameTo(LazerPlus.fontFile())) throw new IllegalStateException("bad font");
            fontPreview.setTypeface(loaded);
            toast("Шрифт сохранён. Перезапустите приложение");
        } catch (Exception e) {
            temp.delete();
            toast("Это не шрифт TTF/OTF/TTC или файл слишком большой");
        }
    }

    @Override
    public void onFragmentDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onFragmentDestroy();
    }

    private static class Chart extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Chart(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int max = 1;
            for (int i = 0; i < 7; i++) max = Math.max(max, LazerPlus.opens(i));
            final float step = getWidth() / 7f;
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(dp(11));
            for (int i = 0; i < 7; i++) {
                final int ago = 6 - i;
                final float x = i * step + step / 2;
                final float height = (getHeight() - dp(36)) * LazerPlus.opens(ago) / (float) max;
                paint.setColor(0xFFFF9F40);
                canvas.drawRoundRect(x - step / 4, getHeight() - dp(18) - height, x + step / 4, getHeight() - dp(18), dp(6), dp(6), paint);
                paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
                canvas.drawText(LazerPlus.day(ago).substring(8), x, getHeight() - dp(4), paint);
                canvas.drawText(String.valueOf(LazerPlus.opens(ago)), x, getHeight() - dp(22) - height, paint);
            }
        }
    }
}
