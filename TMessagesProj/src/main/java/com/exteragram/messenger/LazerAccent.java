package com.exteragram.messenger;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.Theme;

/** Акцент LAZERGRAM для тумблеров, кнопок и заголовков разделов. */
public final class LazerAccent {

    private static final int[] COLORS = {0xFF2AABEE, 0xFF34C759, 0xFF8E5CF7, 0xFFFF2D75};

    private LazerAccent() {}

    /** @return цвет или 0, если нужен цвет темы. */
    public static int color(int key) {
        if (key != Theme.key_switchTrackChecked && key != Theme.key_featuredStickers_addButton
                && key != Theme.key_windowBackgroundWhiteBlueHeader) {
            return 0;
        }
        if (ApplicationLoader.applicationContext == null) return 0;
        final int accent = LazerExtraConfig.getLazerAccent();
        if (accent <= 0 || accent > COLORS.length || !LazerStyle.getLazerVisuals()) return 0;
        return COLORS[accent - 1];
    }
}
