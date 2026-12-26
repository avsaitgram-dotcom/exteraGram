/*

 LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).

*/

package com.exteragram.messenger.preferences

import android.os.Build
import android.text.InputType
import android.view.View
import android.widget.EditText
import com.exteragram.messenger.HeaderBlurStyle
import com.exteragram.messenger.TransitionAnimation
import com.exteragram.messenger.backup.PreferencesUtils
import com.exteragram.messenger.glassMessageMenu
import com.exteragram.messenger.headerBlurStyle
import com.exteragram.messenger.lazerGhostKeepDeleted
import com.exteragram.messenger.lazerGhostOnline
import com.exteragram.messenger.lazerGhostRead
import com.exteragram.messenger.lazerGhostTyping
import com.exteragram.messenger.lazerIosBackup
import com.exteragram.messenger.lazerIosMode
import com.exteragram.messenger.transitionAnimation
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
import com.exteragram.messenger.LazerBadges
import com.exteragram.messenger.lazerBadgeIdMajor
import com.exteragram.messenger.lazerBadgeIdFragment
import com.exteragram.messenger.lazerBadgeIdLazergram
import com.exteragram.messenger.lazerVisualLazergramBadge
import com.exteragram.messenger.lazerVisualMajorBadge
import com.exteragram.messenger.lazerVisualFragmentBadge
import com.exteragram.messenger.lazerVisualPhone
import com.exteragram.messenger.LazerCheckoutActivity
import com.exteragram.messenger.LazerPay
import com.exteragram.messenger.LazerPayment
import com.exteragram.messenger.lazerPayEnabled
import com.exteragram.messenger.lazerVisualUsername
import com.exteragram.messenger.plugins.PluginsController
import com.exteragram.messenger.plugins.ui.PluginsActivity
import com.exteragram.messenger.preferences.appearance.AppearancePreferencesActivity
import com.exteragram.messenger.preferences.chats.ChatsPreferencesActivity
import com.exteragram.messenger.utils.addIf
import org.telegram.messenger.LiteMode
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.math.BigDecimal
import java.util.ArrayList

class LazergramPreferencesActivity : BasePreferencesActivity() {
    override fun onFragmentCreate(): Boolean {
        if (!com.exteragram.messenger.LazerGate.allow()) return false
        return super.onFragmentCreate()
    }


    enum class LazerItem {
        MY_MONEY,
        LOCAL_PREMIUM,
        LOCAL_BADGE,
        PREMIUM_EFFECTS,
        VISUAL_BADGE_TELEGRAM,
        VISUAL_BADGE_MAJOR,
        VISUAL_BADGE_FRAGMENT,
        VISUAL_BADGE_LAZERGRAM,
        BADGE_ID_MAJOR,
        BADGE_ID_FRAGMENT,
        BADGE_ID_LAZERGRAM,
        LOCAL_STARS_ENABLED,
        LOCAL_STARS_AMOUNT,
        SPEND_STARS,
        LOCAL_TON_ENABLED,
        LOCAL_TON_AMOUNT,
        SPEND_TON,
        VISUAL_PHONE,
        VISUAL_USERNAME,
        ADD_USERNAME,
        MY_USERNAMES,
        ADD_NFT,
        BUY_NFT,
        SHOP,
        CARD,
        TEST_PAY,
        MY_NFTS,
        GHOST_ALL,
        GHOST_READ,
        GHOST_TYPING,
        GHOST_ONLINE,
        GHOST_DELETED,
        LIQUID_GLASS,
        IOS_MODE,
        GENERAL,
        APPEARANCE,
        CHATS,
        PLUGINS,
        OTHER,
        EXPORT_SETTINGS,
        MEMORY,
        BUY_TOGGLE,
        BUY_SCREEN,
        IOS_BLUR,
        IOS_ALPHA,
        IOS_SPEED,
        IOS_MAX,
        PF_FRAME,
        PF_STYLE,
        PF_WIDTH,
        PF_GLOW,
        PF_DATE,
        PF_ID,
        PF_BIO,
        PF_RESET,
        PLUS,
        MOD_STORE,
        EXTERA_SETTINGS,
        EXTERA_OPEN,
        AYU_OPEN,
        AYU_INFO;

        val id: Int = ordinal + 1
    }

    override fun getTitle(): String = "LAZERGRAM"

    private fun tonText(): String = BigDecimal(lazerLocalTonNano).movePointLeft(9).stripTrailingZeros().toPlainString()

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(uButton(LazerItem.PLUS, "Расширенные настройки", subtext = "Шрифты, стили, звонки, серия, оптимизация", showDivider = false, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Моды"))
        items.add(uButton(LazerItem.MOD_STORE, "Поиск и скачивание модов", subtext = "PORTALMODS: только официальные источники", showDivider = false, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Настройки exteraGram"))
        items.add(uButton(LazerItem.EXTERA_SETTINGS, "Настройки exteraGram внутри LAZERGRAM", searchable = false))
        items.add(uButton(LazerItem.EXTERA_OPEN, "Открыть приложение exteraGram", showDivider = false, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Настройки AyuGram"))
        items.add(uCheck(LazerItem.GHOST_READ, "Не отмечать прочитанным", lazerGhostRead, searchable = false))
        items.add(uCheck(LazerItem.GHOST_TYPING, "Не показывать «печатает…»", lazerGhostTyping, searchable = false))
        items.add(uCheck(LazerItem.GHOST_ONLINE, "Скрывать «в сети»", lazerGhostOnline, searchable = false))
        items.add(uCheck(LazerItem.GHOST_DELETED, "Сохранять удалённые сообщения", lazerGhostKeepDeleted, searchable = false))
        items.add(uButton(LazerItem.AYU_OPEN, "Открыть приложение AyuGram", searchable = false))
        items.add(uButton(LazerItem.AYU_INFO, "AyuGram: разрешения и память", showDivider = false, searchable = false))
        items.add(UItem.asShadow("Переключатели действуют в LAZERGRAM. Настройки внутри другого приложения меняются только в нём"))

        items.add(UItem.asHeader("Локальные покупки ★/GRAM"))
        items.add(uCheck(LazerItem.BUY_TOGGLE, "Master Switch: Локальные покупки", com.exteragram.messenger.LazerPurchaseRouter.enabled(), if (com.exteragram.messenger.LazerPurchaseRouter.enabled()) "Все покупки только локальные" else "⚠️ Реальные списания разрешены", searchable = false))
        items.add(uButton(LazerItem.BUY_SCREEN, "Баланс LAZERGRAM", value = "★ $lazerLocalStars / GRAM ${tonText()}", subtext = "Настройки покупок. Количество меняется ниже", showDivider = false, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Профиль (локально)"))
        items.add(uCheck(LazerItem.PF_FRAME, "Рамка аватарки", com.exteragram.messenger.lazerProfileFrameEnabled, searchable = false))
        items.add(uButton(LazerItem.PF_STYLE, "Цвет рамки", value = com.exteragram.messenger.lazerFrameNames[com.exteragram.messenger.lazerProfileFrameStyle.coerceIn(0, 3)], searchable = false))
        items.add(uButton(LazerItem.PF_WIDTH, "Толщина рамки", value = "${com.exteragram.messenger.lazerProfileFrameWidth}", searchable = false))
        items.add(uCheck(LazerItem.PF_GLOW, "Свечение вокруг авы", com.exteragram.messenger.lazerProfileGlow, searchable = false))
        items.add(uButton(LazerItem.PF_DATE, "В LAZERGRAM с", value = com.exteragram.messenger.lazerProfileRegDate.ifEmpty { "не задано" }, searchable = false))
        items.add(uButton(LazerItem.PF_ID, "LAZERGRAM ID", value = com.exteragram.messenger.lazerProfileId.ifEmpty { "не задан" }, searchable = false))
        items.add(uButton(LazerItem.PF_BIO, "Локальное bio", value = com.exteragram.messenger.lazerProfileBio.ifEmpty { "не задано" }, searchable = false))
        items.add(uButton(LazerItem.PF_RESET, "Сбросить оформление профиля", searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("LAZERGRAM Premium"))
        items.add(uCheck(LazerItem.LOCAL_PREMIUM, "Локальный Premium", lazerLocalPremium, "Только на этом устройстве, серверный статус не меняется", searchable = false))
        items.add(uCheck(LazerItem.LOCAL_BADGE, "Локальный значок", lazerLocalBadge, searchable = false))
        items.add(uCheck(LazerItem.PREMIUM_EFFECTS, "Premium-эффекты", lazerPremiumEffects, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Визуальные отметки профиля"))
        items.add(uCheck(LazerItem.VISUAL_BADGE_TELEGRAM, "Галочка LAZERGRAM", lazerVisualTelegramBadge, "Синяя галочка рядом с именем. Видна только у тебя, это не официальная верификация", searchable = false))
        items.add(uCheck(LazerItem.VISUAL_BADGE_MAJOR, "Значок Major", lazerVisualMajorBadge, "Нужен ID премиум-эмодзи (задай ниже). Виден только у тебя", searchable = false))
        items.add(uCheck(LazerItem.VISUAL_BADGE_FRAGMENT, "Значок Fragment", lazerVisualFragmentBadge, "Нужен ID премиум-эмодзи (задай ниже). Виден только у тебя", searchable = false))
        items.add(uCheck(LazerItem.VISUAL_BADGE_LAZERGRAM, "Значок LAZERGRAM", lazerVisualLazergramBadge, "Нужен ID премиум-эмодзи (задай ниже). Виден только у тебя", searchable = false))
        items.add(uButton(LazerItem.BADGE_ID_MAJOR, "ID эмодзи: Major", value = if (lazerBadgeIdMajor == 0L) "не задан" else lazerBadgeIdMajor.toString(), searchable = false))
        items.add(uButton(LazerItem.BADGE_ID_FRAGMENT, "ID эмодзи: Fragment", value = if (lazerBadgeIdFragment == 0L) "не задан" else lazerBadgeIdFragment.toString(), searchable = false))
        items.add(uButton(LazerItem.BADGE_ID_LAZERGRAM, "ID эмодзи: LAZERGRAM", value = if (lazerBadgeIdLazergram == 0L) "не задан" else lazerBadgeIdLazergram.toString(), subtext = "ID можно узнать у бота @JsonDumpBot: отправь ему нужное премиум-эмодзи, ответ содержит custom_emoji_id", showDivider = false, searchable = false))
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
        items.add(uButton(LazerItem.VISUAL_PHONE, "Визуальный номер", value = lazerVisualPhone.ifEmpty { "не задан" }, subtext = "Любой, например +888. Цену в TON можно указать только у +888. Виден только у тебя, не настоящий", searchable = false))
        items.add(uButton(LazerItem.VISUAL_USERNAME, "Визуальный юзернейм", value = lazerVisualUsername.ifEmpty { "не задан" }, subtext = "Любой, даже занятый. Виден только у тебя, не настоящий", searchable = false))
        items.add(uButton(LazerItem.ADD_USERNAME, "Добавить юзернейм", subtext = "Можно добавлять много. Покажет цену и спишет локальный TON", searchable = false))
        items.add(uButton(LazerItem.MY_USERNAMES, "Мои юзернеймы", value = lazerExtraUsernames().size.toString(), subtext = "Дополнительные, показываются под основным. Нажми, чтобы удалить", searchable = false))
        items.add(uButton(LazerItem.ADD_NFT, "Добавить NFT по ссылке", subtext = "Например t.me/nft/PlushPepe-1234. Настоящий NFT, но показывается только у тебя", searchable = false))
        items.add(uButton(LazerItem.BUY_NFT, "Купить NFT за локальные звёзды", subtext = "Визуальная покупка: списывает локальные звёзды и добавляет NFT в твой профиль. Настоящих звёзд не тратит", searchable = false))
        items.add(uButton(LazerItem.SHOP, "Магазин LAZERGRAM", subtext = "Все подарки из каталога: «покупаются» себе за локальные звёзды, даже дорогие", searchable = false))
        items.add(uButton(LazerItem.MY_NFTS, "Мои NFT в профиле", value = lazerNftSlugs().size.toString(), subtext = "Показываются возле аватарки и во вкладке подарков. Нажми, чтобы удалить", searchable = false))
        items.add(uCheck(LazerItem.CARD, "Карточка GRAM в профиле", lazerCardEnabled, "Плашка «Баланс» в профиле и карточка с наклоном, как в настоящем. Показывает число из «Количество TON»", searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Тестовая оплата"))
        items.add(uButton(LazerItem.TEST_PAY, "Тестовая оплата", value = if (lazerPayEnabled) "Вкл" else "Выкл", subtext = "Карта 4242, 3-D Secure, чеки. Покупки NFT, подарков и Premium проходят через экран оплаты. Только визуально", showDivider = false, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Режим призрака"))
        items.add(uCheck(LazerItem.GHOST_ALL, "Режим призрака", lazerGhostRead && lazerGhostTyping && lazerGhostOnline && lazerGhostKeepDeleted, "Не отмечает прочитанным, не показывает «печатает…» и «в сети», сохраняет удалённые собеседником сообщения. Работает только на этом телефоне", searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Как на iPhone"))
        items.add(uCheck(LazerItem.LIQUID_GLASS, "Жидкое стекло", LiteMode.isEnabledSetting(LiteMode.FLAG_LIQUID_GLASS), "Стеклянные панели и кнопки. Нужен Android 13 или новее. После включения лучше перезапустить приложение", searchable = false))
        items.add(uCheck(LazerItem.IOS_MODE, "Режим iPhone", lazerIosMode, "Плавные пружинные переходы и свайп назад, жидкое стекло, размытая шапка и стеклянное меню сообщений. При выключении возвращает прежние настройки", searchable = false))
        items.add(uButton(LazerItem.IOS_BLUR, "Сила размытия", value = "${com.exteragram.messenger.lazerIosBlur}", searchable = false))
        items.add(uButton(LazerItem.IOS_ALPHA, "Прозрачность стекла", value = "${100 - com.exteragram.messenger.lazerIosOpacity}%", searchable = false))
        items.add(uButton(LazerItem.IOS_SPEED, "Скорость анимаций", value = "${com.exteragram.messenger.lazerIosSpeed}%", searchable = false))
        items.add(uButton(LazerItem.IOS_MAX, "Пресет «iPhone Max»", searchable = false))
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
            LazerItem.BUY_TOGGLE -> toggleBooleanSettingAndRefresh(item) {
                com.exteragram.messenger.lazerBuyEnabled = it
                listView.adapter?.update(true)
            }
            LazerItem.PF_FRAME -> toggleBooleanSettingAndRefresh(item) { com.exteragram.messenger.lazerProfileFrameEnabled = it }
            LazerItem.PF_GLOW -> toggleBooleanSettingAndRefresh(item) { com.exteragram.messenger.lazerProfileGlow = it }
            LazerItem.PF_STYLE -> {
                com.exteragram.messenger.lazerProfileFrameStyle = (com.exteragram.messenger.lazerProfileFrameStyle + 1) % 4
                listView.adapter?.update(true)
            }
            LazerItem.PF_WIDTH -> {
                com.exteragram.messenger.lazerProfileFrameWidth = com.exteragram.messenger.lazerProfileFrameWidth % 6 + 1
                listView.adapter?.update(true)
            }
            LazerItem.PF_DATE -> askProfile("В LAZERGRAM с", com.exteragram.messenger.lazerProfileRegDate) { com.exteragram.messenger.lazerProfileRegDate = it }
            LazerItem.PF_ID -> askProfile("LAZERGRAM ID", com.exteragram.messenger.lazerProfileId) { com.exteragram.messenger.lazerProfileId = it }
            LazerItem.PF_BIO -> askProfile("Локальное bio", com.exteragram.messenger.lazerProfileBio) { com.exteragram.messenger.lazerProfileBio = it }
            LazerItem.PF_RESET -> {
                com.exteragram.messenger.resetLazerProfile()
                listView.adapter?.update(true)
            }
            LazerItem.IOS_BLUR -> {
                com.exteragram.messenger.lazerIosBlur = com.exteragram.messenger.lazerIosBlur % 60 + 10
                listView.adapter?.update(true)
            }
            LazerItem.IOS_ALPHA -> {
                val o = com.exteragram.messenger.lazerIosOpacity - 8
                com.exteragram.messenger.lazerIosOpacity = if (o < 54) 94 else o
                listView.adapter?.update(true)
            }
            LazerItem.IOS_SPEED -> {
                val v = com.exteragram.messenger.lazerIosSpeed + 25
                com.exteragram.messenger.lazerIosSpeed = if (v > 175) 50 else v
                listView.adapter?.update(true)
            }
            LazerItem.IOS_MAX -> {
                com.exteragram.messenger.lazerIosBlur = 60
                com.exteragram.messenger.lazerIosOpacity = 62
                com.exteragram.messenger.lazerIosSpeed = 75
                if (!lazerIosMode) {
                    lazerIosMode = true
                    applyIosMode(true)
                }
                listView.adapter?.update(true)
            }
            LazerItem.BUY_SCREEN -> presentFragment(LazergramLocalBuyActivity())
            LazerItem.MY_MONEY -> presentFragment(LazergramMoneyActivity())
            LazerItem.LOCAL_PREMIUM -> toggleBooleanSettingAndRefresh(item) {
                lazerLocalPremium = it
                messagesController.updatePremium(userConfig.isPremium)
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.premiumStatusChangedGlobal)
            }
            LazerItem.LOCAL_BADGE -> toggleBooleanSettingAndRefresh(item) {
                lazerLocalBadge = it
                LazerBadges.refresh(currentAccount)
            }
            LazerItem.PREMIUM_EFFECTS -> toggleBooleanSettingAndRefresh(item) { lazerPremiumEffects = it }
            LazerItem.VISUAL_BADGE_TELEGRAM -> toggleBooleanSettingAndRefresh(item) {
                lazerVisualTelegramBadge = it
                LazerBadges.refresh(currentAccount)
            }
            LazerItem.VISUAL_BADGE_MAJOR -> toggleBooleanSettingAndRefresh(item) {
                lazerVisualMajorBadge = it
                LazerBadges.refresh(currentAccount)
                if (it && lazerBadgeIdMajor == 0L) askBadgeId("Major") { id -> lazerBadgeIdMajor = id }
            }
            LazerItem.VISUAL_BADGE_FRAGMENT -> toggleBooleanSettingAndRefresh(item) {
                lazerVisualFragmentBadge = it
                LazerBadges.refresh(currentAccount)
                if (it && lazerBadgeIdFragment == 0L) askBadgeId("Fragment") { id -> lazerBadgeIdFragment = id }
            }
            LazerItem.VISUAL_BADGE_LAZERGRAM -> toggleBooleanSettingAndRefresh(item) {
                lazerVisualLazergramBadge = it
                LazerBadges.refresh(currentAccount)
                if (it && lazerBadgeIdLazergram == 0L) askBadgeId("LAZERGRAM") { id -> lazerBadgeIdLazergram = id }
            }
            LazerItem.BADGE_ID_MAJOR -> askBadgeId("Major") { id -> lazerBadgeIdMajor = id }
            LazerItem.BADGE_ID_FRAGMENT -> askBadgeId("Fragment") { id -> lazerBadgeIdFragment = id }
            LazerItem.BADGE_ID_LAZERGRAM -> askBadgeId("LAZERGRAM") { id -> lazerBadgeIdLazergram = id }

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
                            // цена только у +888: сколько TON он "стоит", показывается рядом с номером в профиле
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
                if (slug == null) {
                    showError("Нужна ссылка вида t.me/nft/PlushPepe-1234")
                } else if (lazerPayEnabled) {
                    offerPaidNft(slug)
                } else {
                    lazerAddNftSlug(slug)
                }
            }
            LazerItem.BUY_NFT -> showTextDialog("Купить NFT (визуально)", "", "t.me/nft/PlushPepe-1234") { v ->
                val slug = lazerNormalizeSlug(v)
                if (slug == null) {
                    showError("Нужна ссылка вида t.me/nft/PlushPepe-1234")
                } else {
                    showNumberDialog("Цена в локальных звёздах", "", false) { price ->
                        val cost = price.toLong()
                        if (lazerPayEnabled) {
                            // оплата через экран Checkout: «Звёзды» спишет локальный баланс, «Карта» и «СБП» его не трогают
                            LazerPayment.pay(this, (LazerPay.Request().apply {
                                title = slug
                                subtitle = "Покупка NFT"
                                cardAmount = "$cost ⭐ · ${LazerPay.starsKzt(cost)}"
                                stars = cost
                                grantText = "NFT добавлен в твой профиль (локально)"
                                onGrant = Runnable { lazerAddNftSlug(slug) }
                            }))
                        } else if (cost > lazerLocalStars) {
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
            LazerItem.TEST_PAY -> presentFragment(LazergramTestPayActivity())
            LazerItem.MY_NFTS -> showMyNftsDialog()
            LazerItem.CARD -> toggleBooleanSettingAndRefresh(item) { lazerCardEnabled = it }

            LazerItem.GHOST_ALL -> toggleBooleanSettingAndRefresh(item) {
                lazerGhostRead = it
                lazerGhostTyping = it
                lazerGhostOnline = it
                lazerGhostKeepDeleted = it
                refreshList()
            }
            LazerItem.GHOST_READ -> toggleBooleanSettingAndRefresh(item) { lazerGhostRead = it; refreshList() }
            LazerItem.GHOST_TYPING -> toggleBooleanSettingAndRefresh(item) { lazerGhostTyping = it; refreshList() }
            LazerItem.GHOST_ONLINE -> toggleBooleanSettingAndRefresh(item) { lazerGhostOnline = it; refreshList() }
            LazerItem.GHOST_DELETED -> toggleBooleanSettingAndRefresh(item) { lazerGhostKeepDeleted = it; refreshList() }
            LazerItem.LIQUID_GLASS -> {
                if (Build.VERSION.SDK_INT < 33) {
                    showError("Жидкое стекло работает на Android 13 и новее")
                } else {
                    toggleBooleanSettingAndRefresh(item) {
                        LiteMode.toggleFlag(LiteMode.FLAG_LIQUID_GLASS, it)
                        showRestartHint()
                    }
                }
            }
            LazerItem.IOS_MODE -> toggleBooleanSettingAndRefresh(item) {
                applyIosMode(it)
                lazerIosMode = it
                showRestartHint()
            }
            LazerItem.GENERAL -> presentFragment(GeneralPreferencesActivity())
            LazerItem.APPEARANCE -> presentFragment(AppearancePreferencesActivity())
            LazerItem.CHATS -> presentFragment(ChatsPreferencesActivity())
            LazerItem.PLUGINS -> presentFragment(PluginsActivity())
            LazerItem.OTHER -> presentFragment(OtherPreferencesActivity())
            LazerItem.EXPORT_SETTINGS -> PreferencesUtils.getInstance().exportSettings(this)
            LazerItem.MEMORY -> listView.adapter?.update(true)
            LazerItem.PLUS -> presentFragment(com.exteragram.messenger.LazerPlusActivity())
            LazerItem.MOD_STORE -> {
                if (!com.exteragram.messenger.lazerPortalEnabled) {
                    showError("Включите PORTALMODS в разделе Extra")
                } else {
                    parentActivity?.let { it.startActivity(android.content.Intent(it, com.exteragram.messenger.LazergramPortalActivity::class.java)) }
                }
            }
            LazerItem.EXTERA_SETTINGS -> presentFragment(MainPreferencesActivity())
            LazerItem.EXTERA_OPEN -> openApp(com.exteragram.messenger.LazergramPortalActivity.EXTERAGRAM_PACKAGE)
            LazerItem.AYU_OPEN -> openApp(com.exteragram.messenger.LazergramPortalActivity.AYUGRAM_PACKAGE)
            LazerItem.AYU_INFO -> openAppInfo(com.exteragram.messenger.LazergramPortalActivity.AYUGRAM_PACKAGE)
        }
    }

    private fun openApp(pkg: String) {
        val ctx = parentActivity ?: return
        val intent = ctx.packageManager.getLaunchIntentForPackage(pkg)
        if (intent == null) showError("Приложение не установлено") else ctx.startActivity(intent)
    }

    private fun openAppInfo(pkg: String) {
        val ctx = parentActivity ?: return
        try {
            ctx.startActivity(
                android.content.Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:$pkg")
                )
            )
        } catch (e: Exception) {
            showError("Приложение не установлено")
        }
    }

    private fun showRestartHint() {
        BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, "Готово. Чтобы всё применилось, перезапусти приложение").show()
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

    /** «Добавить NFT по ссылке»: сразу или через тестовую оплату. */
    private fun offerPaidNft(slug: String) {
        val ctx = parentActivity ?: return
        AlertDialog.Builder(ctx)
            .setTitle(slug)
            .setItems(arrayOf<CharSequence>("Добавить сразу", "Оплатить тестовой картой")) { _, which ->
                if (which == 0) {
                    lazerAddNftSlug(slug)
                    refreshList()
                } else {
                    LazerPayment.pay(this, (LazerPay.Request().apply {
                        title = slug
                        subtitle = "NFT по ссылке"
                        stars = 50L
                        cardAmount = LazerPay.kzt(1.0)
                        grantText = "NFT добавлен в твой профиль (локально)"
                        onGrant = Runnable { lazerAddNftSlug(slug) }
                    }))
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showNotEnough() {
        BulletinFactory.of(this).createErrorBulletin("Недостаточно локального баланса").show()
    }

    /** Запрашивает ID премиум-эмодзи для значка. Пустое значение сбрасывает ID. */
    private fun askBadgeId(name: String, onId: (Long) -> Unit) {
        showTextDialog("ID эмодзи: $name", "", "Только цифры, например 5359407509327085568") { v ->
            onId(v.filter { it.isDigit() }.toLongOrNull() ?: 0L)
            LazerBadges.refresh(currentAccount)
            listView.adapter?.update(true)
        }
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

    companion object {
        private const val MAX_STARS = 999_999_999_999L
        private const val MAX_TON_NANO = 999_999_999L * 1_000_000_000L

        /** Включает набор настроек, который делает приложение похожим на Telegram для iPhone. Прежние значения запоминаются. */
        @JvmStatic
        fun applyIosMode(enable: Boolean) {
            if (enable) {
                lazerIosBackup = listOf(
                    transitionAnimation.name,
                    LiteMode.isEnabledSetting(LiteMode.FLAG_LIQUID_GLASS).toString(),
                    LiteMode.isEnabledSetting(LiteMode.FLAG_CHAT_BLUR).toString(),
                    headerBlurStyle.name,
                    glassMessageMenu.toString(),
                    LiteMode.isEnabledSetting(LiteMode.FLAG_CHAT_SCALE).toString()
                ).joinToString("|")
                transitionAnimation = TransitionAnimation.SPRING
                headerBlurStyle = HeaderBlurStyle.PROGRESSIVE
                glassMessageMenu = true
                LiteMode.toggleFlag(LiteMode.FLAG_CHAT_BLUR, true)
                LiteMode.toggleFlag(LiteMode.FLAG_CHAT_SCALE, true)
                if (Build.VERSION.SDK_INT >= 33) LiteMode.toggleFlag(LiteMode.FLAG_LIQUID_GLASS, true)
            } else {
                val p = lazerIosBackup.split("|")
                if (p.size == 6) {
                    try {
                        transitionAnimation = TransitionAnimation.valueOf(p[0])
                        headerBlurStyle = HeaderBlurStyle.valueOf(p[3])
                        glassMessageMenu = p[4].toBoolean()
                        LiteMode.toggleFlag(LiteMode.FLAG_LIQUID_GLASS, p[1].toBoolean())
                        LiteMode.toggleFlag(LiteMode.FLAG_CHAT_BLUR, p[2].toBoolean())
                        LiteMode.toggleFlag(LiteMode.FLAG_CHAT_SCALE, p[5].toBoolean())
                    } catch (e: Exception) {
                        // прежние значения не прочитались: оставляем как есть
                    }
                }
                lazerIosBackup = ""
            }
        }
    }

    private fun askProfile(title: String, current: String, onSave: (String) -> Unit) {
        val ctx = parentActivity ?: return
        val input = android.widget.EditText(ctx).apply { setText(current) }
        org.telegram.ui.ActionBar.AlertDialog.Builder(ctx).setTitle(title).setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                onSave(input.text.toString().trim().take(120))
                listView.adapter?.update(true)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
