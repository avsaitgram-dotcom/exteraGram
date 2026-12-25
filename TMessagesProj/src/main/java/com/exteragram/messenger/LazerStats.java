/*
 * LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 */
package com.exteragram.messenger;

import org.telegram.messenger.LocaleController;

/** Визуальные счётчики каналов. Изменённые значения всегда помечены. */
public class LazerStats {

    private static boolean enabled() {
        return LazerGate.isActivated() && LazerExtraConfig.getLazerFakeStatsEnabled();
    }

    public static String subscribers(CharSequence real, int count) {
        final int extra = enabled() ? LazerExtraConfig.getLazerFakeSubs() : 0;
        if (extra <= 0) return String.valueOf(real);
        return LocaleController.formatPluralStringComma("Subscribers", count + extra) + " (визуально)";
    }
}
