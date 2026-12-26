/*
 * LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 */
package com.exteragram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;

import org.telegram.messenger.ApplicationLoader;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Данные расширенных настроек: шрифт, режим звонков и серия активности. */
public class LazerPlus {

    public static final int CALL_NORMAL = 0, CALL_IGNORE = 1, CALL_DECLINE = 2;

    private static Typeface font;
    private static boolean fontLoaded;

    static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("lazer_plus", Context.MODE_PRIVATE);
    }

    static File fontFile() {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), "lazer_font");
    }

    public static synchronized Typeface typeface() {
        if (!fontLoaded && ApplicationLoader.applicationContext != null) {
            fontLoaded = true;
            try {
                if (fontFile().exists()) font = Typeface.createFromFile(fontFile());
            } catch (Exception e) {
                font = null;
            }
        }
        return font;
    }

    public static int callMode() {
        return LazerGate.isActivated() ? prefs().getInt("call_mode", CALL_NORMAL) : CALL_NORMAL;
    }

    static String day(int ago) {
        final Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -ago);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(c.getTimeInMillis()));
    }

    static Set<String> days() {
        return new HashSet<>(prefs().getStringSet("days", new HashSet<>()));
    }

    static int opens(int ago) {
        return prefs().getInt("opens_" + day(ago), 0);
    }

    public static void recordActivity() {
        final Set<String> days = days();
        days.add(day(0));
        prefs().edit().putStringSet("days", days).putInt("opens_" + day(0), opens(0) + 1).apply();
    }

    static int streak() {
        final Set<String> days = days();
        int count = 0;
        while (days.contains(day(count))) count++;
        return count;
    }

    static int record() {
        final int best = Math.max(prefs().getInt("record", 0), streak());
        prefs().edit().putInt("record", best).apply();
        return best;
    }

    /** Возвращает один пропущенный вчерашний день, не чаще раза в неделю. */
    static boolean restore() {
        final Set<String> days = days();
        final long now = System.currentTimeMillis();
        if (days.contains(day(1)) || !days.contains(day(2))
                || now - prefs().getLong("restored_at", 0) < 7L * 86_400_000L) {
            return false;
        }
        days.add(day(1));
        prefs().edit().putStringSet("days", days).putLong("restored_at", now).apply();
        return true;
    }

    static void resetStreak() {
        final SharedPreferences.Editor editor = prefs().edit().remove("days").remove("record").remove("restored_at");
        for (String key : prefs().getAll().keySet()) {
            if (key.startsWith("opens_")) editor.remove(key);
        }
        editor.apply();
    }
}
