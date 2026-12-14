/*

 LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).

*/

package com.exteragram.messenger.preferences

import android.text.InputType
import android.view.View
import android.widget.EditText
import com.exteragram.messenger.backup.PreferencesUtils
import com.exteragram.messenger.lazerLocalBadge
import com.exteragram.messenger.lazerLocalPremium
import com.exteragram.messenger.lazerLocalStars
import com.exteragram.messenger.lazerLocalStarsEnabled
import com.exteragram.messenger.lazerLocalTonEnabled
import com.exteragram.messenger.lazerLocalTonNano
import com.exteragram.messenger.lazerPremiumEffects
import com.exteragram.messenger.plugins.PluginsController
import com.exteragram.messenger.plugins.ui.PluginsActivity
import com.exteragram.messenger.preferences.appearance.AppearancePreferencesActivity
import com.exteragram.messenger.preferences.chats.ChatsPreferencesActivity
import com.exteragram.messenger.utils.addIf
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.math.BigDecimal
import java.util.ArrayList

class LazergramPreferencesActivity : BasePreferencesActivity() {

    enum class LazerItem {
        LOCAL_PREMIUM,
        LOCAL_BADGE,
        PREMIUM_EFFECTS,
        LOCAL_STARS_ENABLED,
        LOCAL_STARS_AMOUNT,
        SPEND_STARS,
        LOCAL_TON_ENABLED,
        LOCAL_TON_AMOUNT,
        SPEND_TON,
        GENERAL,
        APPEARANCE,
        CHATS,
        PLUGINS,
        OTHER,
        EXPORT_SETTINGS,
        MEMORY;

        val id: Int = ordinal + 1
    }

    override fun getTitle(): String = "LAZERGRAM"

    private fun tonText(): String = BigDecimal(lazerLocalTonNano).movePointLeft(9).stripTrailingZeros().toPlainString()

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader("LAZERGRAM Premium"))
        items.add(uCheck(LazerItem.LOCAL_PREMIUM, "Локальный Premium", lazerLocalPremium, "Только на этом устройстве, серверный статус не меняется", searchable = false))
        items.add(uCheck(LazerItem.LOCAL_BADGE, "Локальный значок", lazerLocalBadge, searchable = false))
        items.add(uCheck(LazerItem.PREMIUM_EFFECTS, "Premium-эффекты", lazerPremiumEffects, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Локальные звёзды и TON"))
        items.add(uCheck(LazerItem.LOCAL_STARS_ENABLED, "Локальные звёзды", lazerLocalStarsEnabled, "Число видно только у тебя, реальный баланс не меняется", searchable = false))
        items.add(uButton(LazerItem.LOCAL_STARS_AMOUNT, "Количество звёзд", value = lazerLocalStars.toString(), searchable = false))
        items.add(uButton(LazerItem.SPEND_STARS, "Потратить звёзды (локально)", searchable = false))
        items.add(uCheck(LazerItem.LOCAL_TON_ENABLED, "Локальный TON", lazerLocalTonEnabled, searchable = false))
        items.add(uButton(LazerItem.LOCAL_TON_AMOUNT, "Количество TON", value = tonText(), searchable = false))
        items.add(uButton(LazerItem.SPEND_TON, "Потратить TON (локально)", showDivider = false, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Разделы"))
        items.add(uButton(LazerItem.GENERAL, "Основные", R.drawable.msg_media, searchable = false))
        items.add(uButton(LazerItem.APPEARANCE, "Внешний вид", R.drawable.msg_theme, searchable = false))
        items.add(uButton(LazerItem.CHATS, "Чаты", R.drawable.msg_discussion, searchable = false))
        items.addIf(PluginsController.isPluginEngineSupported(), uButton(LazerItem.PLUGINS, "Плагины", R.drawable.msg_plugins, searchable = false))
        items.add(uButton(LazerItem.OTHER, "Другое", R.drawable.msg_fave, searchable = false))
        items.add(uButton(LazerItem.EXPORT_SETTINGS, "Резервная копия настроек", R.drawable.msg_settings, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Производительность"))
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        val maxMb = rt.maxMemory() / (1024 * 1024)
        items.add(uButton(LazerItem.MEMORY, "Память приложения", value = "$usedMb / $maxMb МБ", showDivider = false, searchable = false))
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id <= 0 || item.id > LazerItem.entries.size) return
        when (LazerItem.entries[item.id - 1]) {
            LazerItem.LOCAL_PREMIUM -> toggleBooleanSettingAndRefresh(item) {
                lazerLocalPremium = it
                messagesController.updatePremium(userConfig.isPremium)
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.premiumStatusChangedGlobal)
            }
            LazerItem.LOCAL_BADGE -> toggleBooleanSettingAndRefresh(item) { lazerLocalBadge = it }
            LazerItem.PREMIUM_EFFECTS -> toggleBooleanSettingAndRefresh(item) { lazerPremiumEffects = it }

            LazerItem.LOCAL_STARS_ENABLED -> toggleBooleanSettingAndRefresh(item) {
                lazerLocalStarsEnabled = it
                notifyBalanceChanged()
            }
            LazerItem.LOCAL_STARS_AMOUNT -> showNumberDialog("Количество звёзд (локально)", lazerLocalStars.toString(), false) { v ->
                lazerLocalStars = v.toLong().coerceIn(0L, MAX_STARS)
            }
            LazerItem.SPEND_STARS -> showNumberDialog("Потратить звёзд (локально)", "", false) { v ->
                val spend = v.toLong()
                if (spend > lazerLocalStars) showNotEnough() else lazerLocalStars -= spend
            }

            LazerItem.LOCAL_TON_ENABLED -> toggleBooleanSettingAndRefresh(item) {
                lazerLocalTonEnabled = it
                notifyBalanceChanged()
            }
            LazerItem.LOCAL_TON_AMOUNT -> showNumberDialog("Количество TON (локально)", tonText(), true) { v ->
                lazerLocalTonNano = v.movePointRight(9).toLong().coerceIn(0L, MAX_TON_NANO)
            }
            LazerItem.SPEND_TON -> showNumberDialog("Потратить TON (локально)", "", true) { v ->
                val spend = v.movePointRight(9).toLong()
                if (spend > lazerLocalTonNano) showNotEnough() else lazerLocalTonNano -= spend
            }

            LazerItem.GENERAL -> presentFragment(GeneralPreferencesActivity())
            LazerItem.APPEARANCE -> presentFragment(AppearancePreferencesActivity())
            LazerItem.CHATS -> presentFragment(ChatsPreferencesActivity())
            LazerItem.PLUGINS -> presentFragment(PluginsActivity())
            LazerItem.OTHER -> presentFragment(OtherPreferencesActivity())
            LazerItem.EXPORT_SETTINGS -> PreferencesUtils.getInstance().exportSettings(this)
            LazerItem.MEMORY -> listView.adapter?.update(true)
        }
    }

    private fun showNotEnough() {
        BulletinFactory.of(this).createErrorBulletin("Недостаточно локального баланса").show()
    }

    private fun notifyBalanceChanged() {
        NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated)
    }

    private fun showNumberDialog(title: String, initial: String, decimal: Boolean, onValue: (BigDecimal) -> Unit) {
        val ctx = parentActivity ?: return
        val input = EditText(ctx).apply {
            inputType = if (decimal) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL else InputType.TYPE_CLASS_NUMBER
            setText(initial)
            setSelection(text.length)
        }
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val value = input.text.toString().replace(',', '.').toBigDecimalOrNull()
                if (value != null && value.signum() >= 0) {
                    onValue(value)
                    notifyBalanceChanged()
                    listView.adapter?.update(true)
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private companion object {
        const val MAX_STARS = 999_999_999_999L
        const val MAX_TON_NANO = 999_999_999L * 1_000_000_000L
    }
}
