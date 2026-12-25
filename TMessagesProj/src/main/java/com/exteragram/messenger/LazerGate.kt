/*

 LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 Локальная активация мода по ключу. Сеть не используется.

*/

package com.exteragram.messenger

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.widget.Toast
import com.exteragram.messenger.config.BooleanPref
import com.exteragram.messenger.config.IntegerPref
import com.exteragram.messenger.config.LongPref
import com.exteragram.messenger.config.StringPref
import com.exteragram.messenger.config.registeredKeys
import com.exteragram.messenger.preferences.LazergramPreferencesActivity
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.UserConfig
import org.telegram.ui.LaunchActivity
import kotlin.system.exitProcess

object LazerGate {
    private const val KEY = "LAZERGRAM"

    private var lazerActivated by BooleanPref(false)

    @JvmStatic
    var lazerGatePromptShown by BooleanPref(false)

    // админ-панель: отдельный ключ, только локально
    private var lazerAdminUnlocked by BooleanPref(false)
    private var lazerAdminKey by StringPref("LAZERGRAMU")
    private var lazerAdminFailCount by IntegerPref(0)
    private var lazerAdminLockedUntil by LongPref(0L)

    @JvmStatic
    var lazerAdminPanelEnabled by BooleanPref(true)

    @JvmStatic
    fun isAdminUnlocked(): Boolean = isActivated() && lazerAdminUnlocked

    @JvmStatic
    fun canShowAdmin(): Boolean = isAdminUnlocked() && lazerAdminPanelEnabled

    @JvmStatic
    fun adminLockRemainingMs(): Long =
        (lazerAdminLockedUntil - System.currentTimeMillis()).coerceIn(0L, 300_000L)

    @JvmStatic
    fun tryUnlockAdmin(input: String?): Boolean {
        if (!isActivated() || adminLockRemainingMs() > 0L) return false
        if (input != null && input.trim().equals(lazerAdminKey, ignoreCase = true)) {
            lazerAdminUnlocked = true
            lazerAdminFailCount = 0
            lazerAdminLockedUntil = 0L
            flush()
            return true
        }
        val fails = lazerAdminFailCount + 1
        if (fails >= 5) {
            lazerAdminLockedUntil = System.currentTimeMillis() + 300_000L
            lazerAdminFailCount = 0
        } else {
            lazerAdminFailCount = fails
        }
        flush()
        return false
    }

    @JvmStatic
    fun resetAdmin() {
        lazerAdminUnlocked = false
        flush()
    }

    init {
        // чтобы активацию нельзя было включить импортом файла настроек
        registeredKeys.removeAll { it.key == "lazerActivated" || it.key == "lazerGatePromptShown" }
        registeredKeys.removeAll { it.key.startsWith("lazerAdmin") }
    }

    /** Эти ключи читаются как есть и без активации: они нужны, чтобы убрать следы мода. */
    private val unmasked = setOf("lazerActivated", "lazerGatePromptShown", "lazerIosBackup", "lazerVerifiedApplied")

    @JvmStatic
    fun isActivated(): Boolean = lazerActivated

    @JvmStatic
    fun tryActivate(input: String?): Boolean {
        if (input == null || !input.trim().equals(KEY, ignoreCase = true)) return false
        lazerActivated = true
        // после сброса возвращаем оформление, если оно было включено
        if (lazerIosMode && lazerIosBackup.isEmpty()) LazergramPreferencesActivity.applyIosMode(true)
        flush()
        return true
    }

    @JvmStatic
    fun reset() {
        restoreOriginalLook()
        lazerAdminUnlocked = false
        lazerActivated = false
        // снимаем локальную галочку, если её ставил мод
        for (a in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            val config = UserConfig.getInstance(a)
            val user = config.currentUser ?: continue
            LazerBadges.applyToUser(a, user, true)
            config.saveConfig(false)
        }
        LazerBadges.refresh(UserConfig.selectedAccount)
        flush()
    }

    /** Возвращает настройки exteraGram, которые менял режим iPhone. */
    @JvmStatic
    fun restoreOriginalLook() {
        if (lazerIosBackup.isNotEmpty()) LazergramPreferencesActivity.applyIosMode(false)
    }

    /** Синхронная запись: сразу после неё процесс может быть завершён. */
    @JvmStatic
    fun flush() {
        editor.commit()
    }

    /** true, если открывать экран мода можно. Иначе тост и окно активации. */
    @JvmStatic
    fun allow(): Boolean {
        if (isActivated()) return true
        Toast.makeText(ApplicationLoader.applicationContext, "Требуется активация", Toast.LENGTH_SHORT).show()
        LaunchActivity.getSafeLastFragment()?.let { LazerActivationSheet.open(it) }
        return false
    }

    fun masks(key: String): Boolean =
        (key.startsWith("lazer") && key !in unmasked || key == "customSavePath") && !isActivated()

    @Suppress("UNCHECKED_CAST")
    fun <T> masked(key: String, def: T): T {
        if (key == "customSavePath") {
            val path = preferences.getString(key, null)
            return (if (path == null || path == "LAZERGRAM") "Telegram" else path) as T
        }
        return when (def) {
            is Boolean -> false as T
            is Int -> 0 as T
            is Long -> 0L as T
            is Float -> 0f as T
            is String -> "" as T
            else -> def
        }
    }

    private fun findActivity(context: Context?): Activity? {
        var c = context
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }

    @JvmStatic
    fun exitApp(context: Context) {
        flush()
        findActivity(context)?.finishAffinity()
        exitProcess(0)
    }

    @JvmStatic
    fun restartApp(context: Context) {
        flush()
        val app = context.applicationContext
        val component = app.packageManager.getLaunchIntentForPackage(app.packageName)?.component
        if (component != null) app.startActivity(Intent.makeRestartActivityTask(component))
        exitProcess(0)
    }
}
