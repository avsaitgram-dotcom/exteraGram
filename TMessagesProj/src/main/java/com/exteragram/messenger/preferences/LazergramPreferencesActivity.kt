
/*
 LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
*/

package com.exteragram.messenger.preferences

import android.text.InputType
import android.view.View
import android.widget.EditText
import android.os.Handler
import android.os.Looper
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import com.exteragram.messenger.backup.PreferencesUtils
import com.exteragram.messenger.lazerAddExtraUsername
import com.exteragram.messenger.lazerAddNftSlug
import com.exteragram.messenger.lazerExtraUsernames
import com.exteragram.messenger.lazerRemoveExtraUsername
import com.exteragram.messenger.lazerUsernamePriceTon
import com.exteragram.messenger.lazerVisualPhonePrice
import com.exteragram.messenger.lazerCardEnabled
import com.exteragram.messenger.lazerNftSlugs
import com.exteragram.messenger.lazerNormalizeSlug
import com.exteragram.messenger.lazerRemoveNftSlug
import com.exteragram.messenger.lazerLocalBadge
import com.exteragram.messenger.lazerLocalPremium
import com.exteragram.messenger.lazerLocalStars
import com.exteragram.messenger.lazerLocalStarsEnabled
import com.exteragram.messenger.lazerLocalTonEnabled
import com.exteragram.messenger.lazerLocalTonNano
import com.exteragram.messenger.lazerNormalizePhone
import com.exteragram.messenger.lazerNormalizeUsername
import com.exteragram.messenger.lazerPremiumEffects
import com.exteragram.messenger.lazerVisualTelegramBadge
import com.exteragram.messenger.lazerVisualMajorBadge
import com.exteragram.messenger.lazerVisualFragmentBadge
import com.exteragram.messenger.lazerVisualPhone
import com.exteragram.messenger.lazerBotTelegramId
import com.exteragram.messenger.lazerVisualUsername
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
        VISUAL_BADGE_TELEGRAM,
        VISUAL_BADGE_MAJOR,
        VISUAL_BADGE_FRAGMENT,
        LOCAL_STARS_ENABLED,
        LOCAL_STARS_AMOUNT,
        SPEND_STARS,
        LOCAL_TON_ENABLED,
        LOCAL_TON_AMOUNT,
        SPEND_TON,
        BOT_LOGIN,
        VISUAL_PHONE,
        VISUAL_USERNAME,
        ADD_USERNAME,
        MY_USERNAMES,
        ADD_NFT,
        BUY_NFT,
        SHOP,
        CARD,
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

    private fun tonText(): String =
        BigDecimal(lazerLocalTonNano).movePointLeft(9).stripTrailingZeros().toPlainString()

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader("LAZERGRAM Premium"))
        items.add(uCheck(LazerItem.LOCAL_PREMIUM, "Локальный Premium", lazerLocalPremium, "Только на этом устройстве, серверный статус не меняется", searchable = false))
        items.add(uCheck(LazerItem.LOCAL_BADGE, "Локальный значок", lazerLocalBadge, searchable = false))
        items.add(uCheck(LazerItem.PREMIUM_EFFECTS, "Premium-эффекты", lazerPremiumEffects, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Визуальные отметки профиля"))
        items.add(uCheck(LazerItem.VISUAL_BADGE_TELEGRAM, "Отметка Telegram", lazerVisualTelegramBadge, "Только визуальный значок LAZERGRAM, не официальная верификация", searchable = false))
        items.add(uCheck(LazerItem.VISUAL_BADGE_MAJOR, "Отметка Major", lazerVisualMajorBadge, "Только визуальный значок LAZERGRAM", searchable = false))
        items.add(uCheck(LazerItem.VISUAL_BADGE_FRAGMENT, "Отметка Fragment", lazerVisualFragmentBadge, "Только визуальный значок LAZERGRAM", searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Локальные звёзды и TON"))
        items.add(uCheck(LazerItem.LOCAL_STARS_ENABLED, "Локальные звёзды", lazerLocalStarsEnabled, "Число видно только у тебя, реальный баланс не меняется", searchable = false))
        items.add(uButton(LazerItem.LOCAL_STARS_AMOUNT, "Количество звёзд", value = lazerLocalStars.toString(), searchable = false))
        items.add(uButton(LazerItem.SPEND_STARS, "Потратить звёзды (локально)", searchable = false))
        items.add(uCheck(LazerItem.LOCAL_TON_ENABLED, "Локальный TON", lazerLocalTonEnabled, searchable = false))
        items.add(uButton(LazerItem.LOCAL_TON_AMOUNT, "Количество TON", value = tonText(), searchable = false))
        items.add(uButton(LazerItem.SPEND_TON, "Потратить TON (локально)", showDivider = false, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Вход LAZERGRAM"))
        items.add(uButton(LazerItem.BOT_LOGIN, "Войти через Telegram-бота", value = if (lazerBotTelegramId.isEmpty()) "не подключён" else "подключён", subtext = "Код приходит в личный чат с ботом LAZERGRAM", searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Визуал: номер, юзернейм, NFT"))
        items.add(uButton(LazerItem.VISUAL_PHONE, "Визуальный номер", value = lazerVisualPhone.ifEmpty { "не задан" }, subtext = "Любой, например +888. Цена в TON указывается только для +888. Виден только у тебя", searchable = false))
        items.add(uButton(LazerItem.VISUAL_USERNAME, "Визуальный юзернейм", value = lazerVisualUsername.ifEmpty { "не задан" }, subtext = "Любой, даже занятый. Виден только у тебя, не настоящий", searchable = false))
        items.add(uButton(LazerItem.ADD_USERNAME, "Добавить юзернейм", subtext = "Можно добавлять много. Покажет цену и спишет локальный TON", searchable = false))
        items.add(uButton(LazerItem.MY_USERNAMES, "Мои юзернеймы", value = lazerExtraUsernames().size.toString(), subtext = "Дополнительные, показываются под основным. Нажми, чтобы удалить", searchable = false))
        items.add(uButton(LazerItem.ADD_NFT, "Добавить NFT по ссылке", subtext = "Например t.me/nft/PlushPepe-1234. Показывается только у тебя", searchable = false))
        items.add(uButton(LazerItem.BUY_NFT, "Купить NFT за локальные звёзды", subtext = "Визуальная покупка: списывает локальные звёзды", searchable = false))
        items.add(uButton(LazerItem.SHOP, "Магазин LAZERGRAM", subtext = "Подарки из каталога за локальные звёзды", searchable = false))
        items.add(uButton(LazerItem.MY_NFTS, "Мои NFT в профиле", value = lazerNftSlugs().size.toString(), subtext = "Показываются возле аватарки и во вкладке подарков. Нажми, чтобы удалить", searchable = false))
        items.add(uCheck(LazerItem.CARD, "Карточка GRAM в профиле", lazerCardEnabled, "Плашка «Баланс» в профиле", searchable = false))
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
            LazerItem.BOT_LOGIN -> startLazerBotLogin()
            LazerItem.LOCAL_PREMIUM -> toggleBooleanSettingAndRefresh(item) {
                lazerLocalPremium = it
                messagesController.updatePremium(userConfig.isPremium)
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.premiumStatusChangedGlobal)
            }

            LazerItem.LOCAL_BADGE -> toggleBooleanSettingAndRefresh(item) { lazerLocalBadge = it }
            LazerItem.PREMIUM_EFFECTS -> toggleBooleanSettingAndRefresh(item) { lazerPremiumEffects = it }
            LazerItem.VISUAL_BADGE_TELEGRAM -> toggleBooleanSettingAndRefresh(item) { lazerVisualTelegramBadge = it }
            LazerItem.VISUAL_BADGE_MAJOR -> toggleBooleanSettingAndRefresh(item) { lazerVisualMajorBadge = it }
            LazerItem.VISUAL_BADGE_FRAGMENT -> toggleBooleanSettingAndRefresh(item) { lazerVisualFragmentBadge = it }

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
                    lazerVisualPhonePrice = ""
                } else {
                    val phone = lazerNormalizePhone(v)
                    if (phone == null) {
                        showError("Номер: от 4 до 15 цифр")
                    } else {
                        lazerVisualPhone = phone
                        if (phone.startsWith("+888")) {
                            showNumberDialog("Цена номера в TON (0 — без цены)", lazerVisualPhonePrice, true) { price ->
                                lazerVisualPhonePrice = if (price.signum() == 0) "" else price.stripTrailingZeros().toPlainString()
                            }
                        } else {
                            lazerVisualPhonePrice = ""
                        }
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

            LazerItem.ADD_USERNAME -> showTextDialog("Добавить юзернейм", "", "username") { v ->
                val name = lazerNormalizeUsername(v)
                if (name == null) {
                    showError("Юзернейм: 4-32 символа, латиница, цифры и _, первая буква")
                } else {
                    confirmAddUsername(name)
                }
            }

            LazerItem.MY_USERNAMES -> showMyUsernamesDialog()

            LazerItem.ADD_NFT -> showTextDialog("Добавить NFT", "", "t.me/nft/PlushPepe-1234") { v ->
                val slug = lazerNormalizeSlug(v)
                if (slug == null) showError("Нужна ссылка вида t.me/nft/PlushPepe-1234")
                else lazerAddNftSlug(slug)
            }

            LazerItem.BUY_NFT -> showTextDialog("Купить NFT (визуально)", "", "t.me/nft/PlushPepe-1234") { v ->
                val slug = lazerNormalizeSlug(v)
                if (slug == null) {
                    showError("Нужна ссылка вида t.me/nft/PlushPepe-1234")
                } else {
                    showNumberDialog("Цена в локальных звёздах", "", false) { price ->
                        val cost = price.toLong()
                        if (cost > lazerLocalStars) {
                            showNotEnough()
                        } else {
                            lazerLocalStars -= cost
                            lazerAddNftSlug(slug)
                            BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, "NFT куплен (локально)").show()
                        }
                    }
                }
            }

            LazerItem.SHOP -> presentFragment(LazergramShopActivity())
            LazerItem.MY_NFTS -> showMyNftsDialog()
            LazerItem.CARD -> toggleBooleanSettingAndRefresh(item) { lazerCardEnabled = it }

            LazerItem.GENERAL -> presentFragment(GeneralPreferencesActivity())
            LazerItem.APPEARANCE -> presentFragment(AppearancePreferencesActivity())
            LazerItem.CHATS -> presentFragment(ChatsPreferencesActivity())
            LazerItem.PLUGINS -> presentFragment(PluginsActivity())
            LazerItem.OTHER -> presentFragment(OtherPreferencesActivity())
            LazerItem.EXPORT_SETTINGS -> PreferencesUtils.getInstance().exportSettings(this)
            LazerItem.MEMORY -> listView.adapter?.update(true)
        }
    }


    private fun startLazerBotLogin() {
        showTextDialog("Вход LAZERGRAM — номер", lazerVisualPhone, "+888 0000 0000") { raw ->
            val phone = lazerNormalizePhone(raw)
            if (phone == null) {
                showError("Введи номер от 4 до 15 цифр")
                return@showTextDialog
            }
            val ctx = parentActivity ?: return@showTextDialog
            AlertDialog.Builder(ctx)
                .setTitle("Получи код от бота")
                .setMessage("Открой Telegram и отправь своему боту команду:\n/number $phone\n\nКогда бот пришлёт код, нажми «Продолжить».")
                .setPositiveButton("Продолжить") { _, _ -> checkLazerBotCodeRequest(phone) }
                .setNegativeButton("Отмена", null)
                .show()
        }
    }

    private fun botApi(path: String, body: JSONObject): JSONObject {
        val connection = (URL("https://lazergram-bot.onrender.com$path").openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 25000
            connection.readTimeout = 25000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            val response = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }

    private fun checkLazerBotCodeRequest(phone: String) {
        val ctx = parentActivity ?: return
        Thread {
            val result = runCatching { botApi("/request_code", JSONObject().put("phone", phone)) }
            Handler(Looper.getMainLooper()).post {
                if (parentActivity == null) return@post
                val json = result.getOrNull()
                if (json == null) {
                    showError("Сервер не ответил. Подожди запуска Render и попробуй снова.")
                } else if (!json.optBoolean("ok", false)) {
                    showError("Код не найден. Сначала отправь боту /number $phone и дождись сообщения с кодом.")
                } else {
                    showTextDialog("Код из Telegram", "", "5-значный код") { code -> verifyLazerBotCode(phone, code) }
                }
            }
        }.start()
    }

    private fun verifyLazerBotCode(phone: String, code: String) {
        if (!code.matches(Regex("^[0-9]{5}$"))) {
            showError("Введи все 5 цифр кода")
            return
        }
        Thread {
            val result = runCatching { botApi("/verify", JSONObject().put("phone", phone).put("code", code)) }
            Handler(Looper.getMainLooper()).post {
                if (parentActivity == null) return@post
                val json = result.getOrNull()
                if (json == null) {
                    showError("Не удалось связаться с сервером. Попробуй ещё раз.")
                } else if (json.optBoolean("ok", false)) {
                    lazerVisualPhone = phone
                    lazerBotTelegramId = json.optLong("telegram_id").toString()
                    refreshList()
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, "Вход LAZERGRAM выполнен").show()
                } else {
                    showError("Код неверный или устарел. Получи новый код у бота.")
                }
            }
        }.start()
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

    private fun confirmAddUsername(name: String) {
        val ctx = parentActivity ?: return
        val price = lazerUsernamePriceTon(name)

        AlertDialog.Builder(ctx)
            .setTitle("@$name")
            .setMessage("Цена: $price TON (локальных, оценка). Настоящий юзернейм не меняется. Добавить?")
            .setPositiveButton("Добавить") { _, _ ->
                val nano = price * 1_000_000_000L
                if (!lazerLocalTonEnabled || lazerLocalTonNano < nano) {
                    showNotEnough()
                } else {
                    lazerLocalTonNano -= nano
                    if (lazerVisualUsername.isEmpty()) lazerVisualUsername = name else lazerAddExtraUsername(name)
                    notifyBalanceChanged()
                    refreshList()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showMyUsernamesDialog() {
        val ctx = parentActivity ?: return
        val list = lazerExtraUsernames()

        if (list.isEmpty()) {
            showError("Дополнительных юзернеймов нет")
            return
        }

        val names = Array<CharSequence>(list.size) { "@" + list[it] }

        AlertDialog.Builder(ctx)
            .setTitle("Нажми на юзернейм, чтобы удалить")
            .setItems(names) { _, which ->
                lazerRemoveExtraUsername(which)
                refreshList()
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun showMyNftsDialog() {
        val ctx = parentActivity ?: return
        val list = lazerNftSlugs()

        if (list.isEmpty()) {
            showError("NFT пока нет")
            return
        }

        val names = Array<CharSequence>(list.size) { list[it] }

        AlertDialog.Builder(ctx)
            .setTitle("Нажми на NFT, чтобы удалить")
            .setItems(names) { _, which ->
                lazerRemoveNftSlug(which)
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
            inputType = if (decimal) {
                InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            } else {
                InputType.TYPE_CLASS_NUMBER
            }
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
