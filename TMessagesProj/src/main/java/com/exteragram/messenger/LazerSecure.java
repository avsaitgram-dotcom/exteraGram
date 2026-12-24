package com.exteragram.messenger;

import android.view.Window;

import org.telegram.messenger.FlagSecureReason;

import java.util.WeakHashMap;

/** FLAG_SECURE через общий механизм Telegram, чтобы не сбить защиту кода-пароля. */
public final class LazerSecure {

    private static final WeakHashMap<Window, FlagSecureReason> reasons = new WeakHashMap<>();

    private LazerSecure() {}

    public static void apply(Window window) {
        if (window == null) return;
        FlagSecureReason reason = reasons.get(window);
        if (reason == null) {
            reason = new FlagSecureReason(window, () -> LazerExtraConfig.getLazerSecureScreen());
            reason.attach();
            reasons.put(window, reason);
        }
        reason.invalidate();
    }
}
