/*

 LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).

*/

package com.exteragram.messenger.preferences

import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import com.exteragram.messenger.backup.PreferencesUtils
import com.exteragram.messenger.lazerAddVisualNft
import com.exteragram.messenger.lazerLocalBadge
import com.exteragram.messenger.lazerLocalPremium
import com.exteragram.messenger.lazerLocalStars
import com.exteragram.messenger.lazerLocalStarsEnabled
import com.exteragram.messenger.lazerLocalTonEnabled
import com.exteragram.messenger.lazerLocalTonNano
import com.exteragram.messenger.lazerNormalizePhone
import com.exteragram.messenger.lazerNormalizeUsername
import com.exteragram.messenger.lazerPremiumEffects
import com.exteragram.messenger.lazerRemoveVisualNft
import com.exteragram.messenger.lazerVisualNftList
import com.exteragram.messenger.lazerVisualPhone
import com.exteragram.messenger.lazerVisualUsername
import com.exteragram.messenger.plugins.PluginsController
import com.exteragram.messenger.plugins.ui.PluginsActivity
import com.exteragram.messenger.preferences.appearance.AppearancePreferencesActivity
import com.exteragram.messenger.preferences.chats.ChatsPreferencesActivity
import com.exteragram.messenger.utils.addIf
import org.telegram.messenger.AndroidUtilities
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
        VISUAL_PHONE,
        VISUAL_USERNAME,
        ADD_NFT,
        PRESET_NFT,
        MY_NFTS,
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

        items.add(UItem.asHeader("Визуал: номер, юзернейм, NFT"))
        items.add(uButton(LazerItem.VISUAL_PHONE, "Визуальный номер", value = lazerVisualPhone.ifEmpty { "не задан" }, subtext = "Любой, например +888. Виден только у тебя, не настоящий", searchable = false))
        items.add(uButton(LazerItem.VISUAL_USERNAME, "Визуальный юзернейм", value = lazerVisualUsername.ifEmpty { "не задан" }, subtext = "Любой, даже занятый. Виден только у тебя, не настоящий", searchable = false))
        items.add(uButton(LazerItem.ADD_NFT, "Добавить свой NFT", searchable = false))
        items.add(uButton(LazerItem.PRESET_NFT, "Добавить готовый NFT", searchable = false))
        items.add(uButton(LazerItem.MY_NFTS, "Мои NFT в профиле", value = lazerVisualNftList().size.toString(), subtext = "Показываются возле аватарки, до 6 штук. Нажми, чтобы удалить", showDivider = false, searchable = false))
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

            LazerItem.VISUAL_PHONE -> showTextDialog("Визуальный номер", lazerVisualPhone, "+888 0000 0000") { v ->
                if (v.isBlank()) {
                    lazerVisualPhone = ""
                } else {
                    val phone = lazerNormalizePhone(v)
                    if (phone == null) {
                        showError("Номер: от 4 до 15 цифр")
                    } else {
                        lazerVisualPhone = phone
                    }
                }
            }
            LazerItem.VISUAL_USERNAME -> showTextDialog("Визуальный юзернейм", lazerVisualUsername, "username") { v ->
                if (v.isBlank()) {
                    lazerVisualUsername = ""
                } else {
                    val name = lazerNormalizeUsername(v)
                    if (name == null) {
                        showError("Юзернейм: 4-32 символа, латиница, цифры и _, первая буква")
                    } else {
                        lazerVisualUsername = name
                    }
                }
            }
            LazerItem.ADD_NFT -> showAddNftDialog()
            LazerItem.PRESET_NFT -> showPresetNftDialog()
            LazerItem.MY_NFTS -> showMyNftsDialog()

            LazerItem.GENERAL -> presentFragment(GeneralPreferencesActivity())
            LazerItem.APPEARANCE -> presentFragment(AppearancePreferencesActivity())
            LazerItem.CHATS -> presentFragment(ChatsPreferencesActivity())
            LazerItem.PLUGINS -> presentFragment(PluginsActivity())
            LazerItem.OTHER -> presentFragment(OtherPreferencesActivity())
            LazerItem.EXPORT_SETTINGS -> PreferencesUtils.getInstance().exportSettings(this)
            LazerItem.MEMORY -> listView.adapter?.update(true)
        }
    }

    private fun showError(text: String) {
        BulletinFactory.of(this).createErrorBulletin(text).show()
    }

    private fun refreshList() {
        listView.adapter?.update(true)
    }

    private fun showTextDialog(title: String, initial: String, hint: String, onValue: (String) -> Unit) {
        val ctx = parentActivity ?: return
        val input = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            setHint(hint)
            setText(initial)
            setSelection(text.length)
        }
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                onValue(input.text.toString())
                refreshList()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showAddNftDialog() {
        val ctx = parentActivity ?: return
        fun field(hint: String) = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            setHint(hint)
            setSingleLine()
        }
        val name = field("Название, например Plush Pepe")
        val emoji = field("Эмодзи, например 🐸")
        val color = field("Цвет #RRGGBB (можно пусто)")
        val pad = AndroidUtilities.dp(20f)
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, AndroidUtilities.dp(8f), pad, 0)
            addView(name)
            addView(emoji)
            addView(color)
        }
        AlertDialog.Builder(ctx)
            .setTitle("Свой визуальный NFT")
            .setView(box)
            .setPositiveButton("Добавить") { _, _ ->
                val title = name.text.toString().trim()
                if (title.isEmpty()) {
                    showError("Введи название NFT")
                } else {
                    lazerAddVisualNft(emoji.text.toString().trim(), title, color.text.toString().trim())
                    refreshList()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showPresetNftDialog() {
        val ctx = parentActivity ?: return
        val presets = arrayOf("🐸 Plush Pepe", "💎 Diamond Ring", "🦄 Unicorn", "🧸 Teddy Bear", "🚀 Rocket", "👑 Crown", "🔥 Flame", "🍀 Clover")
        AlertDialog.Builder(ctx)
            .setTitle("Готовый NFT")
            .setItems(presets) { _, which ->
                val p = presets[which]
                val space = p.indexOf(' ')
                lazerAddVisualNft(p.substring(0, space), p.substring(space + 1), "")
                refreshList()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showMyNftsDialog() {
        val ctx = parentActivity ?: return
        val list = lazerVisualNftList()
        if (list.isEmpty()) {
            showError("NFT пока нет")
            return
        }
        val names = Array<CharSequence>(list.size) { list[it][0] + " " + list[it][1] }
        AlertDialog.Builder(ctx)
            .setTitle("Нажми на NFT, чтобы удалить")
            .setItems(names) { _, which ->
                lazerRemoveVisualNft(which)
                refreshList()
            }
            .setNegativeButton("Закрыть", null)
            .show()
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
