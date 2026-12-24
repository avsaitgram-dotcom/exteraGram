package com.exteragram.messenger.preferences

import android.text.InputType
import android.view.View
import android.widget.EditText
import com.exteragram.messenger.lazerLocalPremium
import com.exteragram.messenger.LazerCheckoutActivity
import com.exteragram.messenger.LazerPay
import com.exteragram.messenger.LazerPayment
import com.exteragram.messenger.lazerPay3ds
import com.exteragram.messenger.lazerPayAutofill
import com.exteragram.messenger.lazerPayAuto
import com.exteragram.messenger.lazerPayQuiet
import com.exteragram.messenger.lazerPayCardStyle
import com.exteragram.messenger.lazerPayEnabled
import com.exteragram.messenger.lazerPayFail
import com.exteragram.messenger.lazerPayFailType
import com.exteragram.messenger.lazerPayKztRate
import com.exteragram.messenger.lazerPayNetwork
import com.exteragram.messenger.lazerPayShowCvv
import com.exteragram.messenger.lazerPayShowReceipt
import com.exteragram.messenger.lazerPaySoundHaptic
import org.telegram.messenger.NotificationCenter
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

/** LAZERGRAM: «Тестовая оплата». Локальная визуальная симуляция, ничего не отправляется. */
class LazergramTestPayActivity : BasePreferencesActivity() {
    override fun onFragmentCreate(): Boolean {
        if (!com.exteragram.messenger.LazerGate.allow()) return false
        return super.onFragmentCreate()
    }


    enum class PayItem {
        ENABLED, AUTOFILL, STYLE, NETWORK, SHOW_CVV, SECURE_3DS, FAIL, FAIL_TYPE, SOUND, SHOW_RECEIPT,
        RECEIPTS, PREVIEW, BUY_PREMIUM, KZT_RATE, AUTO_PAY, QUIET_PAY
    }

    override fun getTitle(): String = "Тестовая оплата"

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader("Карта"))
        items.add(uCheck(PayItem.ENABLED, "Тестовая карта", lazerPayEnabled, "Покупки NFT, подарков и Premium идут через экран оплаты. Выключено: старые окна без изменений", searchable = false))
        items.add(uCheck(PayItem.AUTOFILL, "Автозаполнение 4242…", lazerPayAutofill, "Подставляет 4242 4242 4242 4242 · 12/36 · 000 при открытии формы", searchable = false))
        items.add(uButton(PayItem.STYLE, "Стиль карты", value = LazerPay.Style.of(lazerPayCardStyle).title, searchable = false))
        items.add(uButton(PayItem.NETWORK, "Платёжная система", value = LazerPay.Network.of(lazerPayNetwork).title, subtext = "Авто определяет Visa, Mastercard или МИР по первым цифрам", searchable = false))
        items.add(uCheck(PayItem.SHOW_CVV, "Показывать CVV при перевороте", lazerPayShowCvv, "Выключено: на обороте карты вместо 000 будут точки", searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Поведение оплаты"))
        items.add(uCheck(PayItem.AUTO_PAY, "Автооплата тестовой картой", lazerPayAuto, "Без ввода карты и 3-D Secure. Работает при включённой «Тестовой карте»", searchable = false))
        items.add(uCheck(PayItem.QUIET_PAY, "Тихая оплата", lazerPayQuiet, "Без экрана: только тост и вибрация", searchable = false))
        items.add(uCheck(PayItem.SECURE_3DS, "Симулировать 3-D Secure", lazerPay3ds, "Перед оплатой картой просит код 000", searchable = false))
        items.add(uCheck(PayItem.FAIL, "Симулировать ошибку", lazerPayFail, "Оплата картой или СБП будет отклоняться, чтобы проверить экран ошибки", searchable = false))
        items.add(uButton(PayItem.FAIL_TYPE, "Тип ошибки", value = if (lazerPayFailType == 1) "Недостаточно средств" else "Карта отклонена", searchable = false))
        items.add(uCheck(PayItem.SOUND, "Звук и вибрация", lazerPaySoundHaptic, "Короткий сигнал и отклик при успешной оплате", searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Чеки"))
        items.add(uCheck(PayItem.SHOW_RECEIPT, "Показывать чек", lazerPayShowReceipt, "Чек на экране успеха. В список он сохраняется всегда", searchable = false))
        items.add(uButton(PayItem.RECEIPTS, "Последние чеки", value = LazerPay.loadReceipts().size.toString(), subtext = "Хранятся только на этом устройстве: последние 4 цифры и срок, без полного номера и CVV", showDivider = false, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Цены"))
        items.add(uButton(PayItem.KZT_RATE, "Курс тенге", value = "$lazerPayKztRate ₸ за 1 $", subtext = "По нему считаются цены в ₸: звезда = 0,02 $", showDivider = false, searchable = false))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Проверить"))
        items.add(uButton(PayItem.PREVIEW, "Открыть тестовый Checkout", subtext = "Демо-платёж без выдачи товара", searchable = false))
        items.add(uButton(PayItem.BUY_PREMIUM, "Premium через тестовую оплату", subtext = "После успешной оплаты включает локальный Premium", showDivider = false, searchable = false))
        items.add(UItem.asShadow())
        items.add(UItem.asHeader("Всё работает только на этом телефоне. Данные никуда не отправляются, реальные списания не выполняются, настоящие карты не принимаются."))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id <= 0 || item.id > PayItem.entries.size) return
        when (PayItem.entries[item.id - 1]) {
            PayItem.ENABLED -> toggleBooleanSettingAndRefresh(item) { lazerPayEnabled = it }
            PayItem.AUTOFILL -> toggleBooleanSettingAndRefresh(item) { lazerPayAutofill = it }
            PayItem.STYLE -> pick("Стиль карты", LazerPay.Style.values().map { it.title }, lazerPayCardStyle) { lazerPayCardStyle = it }
            PayItem.NETWORK -> pick("Платёжная система", LazerPay.Network.values().map { it.title }, lazerPayNetwork) { lazerPayNetwork = it }
            PayItem.SHOW_CVV -> toggleBooleanSettingAndRefresh(item) { lazerPayShowCvv = it }
            PayItem.SECURE_3DS -> toggleBooleanSettingAndRefresh(item) { lazerPay3ds = it }
            PayItem.FAIL -> toggleBooleanSettingAndRefresh(item) { lazerPayFail = it }
            PayItem.FAIL_TYPE -> pick("Тип ошибки", listOf("Карта отклонена", "Недостаточно средств"), lazerPayFailType) { lazerPayFailType = it }
            PayItem.SOUND -> toggleBooleanSettingAndRefresh(item) { lazerPaySoundHaptic = it }
            PayItem.SHOW_RECEIPT -> toggleBooleanSettingAndRefresh(item) { lazerPayShowReceipt = it }
            PayItem.RECEIPTS -> presentFragment(LazergramReceiptsActivity())
            PayItem.PREVIEW -> presentFragment(LazerCheckoutActivity(LazerPay.Request().apply {
                title = "Тестовый платёж"
                subtitle = "Проверка экрана оплаты"
                cardAmount = LazerPay.kzt(1.0)
                grantText = "Ничего не выдано: это проверка"
            }))
            PayItem.KZT_RATE -> askRate()
            PayItem.AUTO_PAY -> toggleBooleanSettingAndRefresh(item) { lazerPayAuto = it }
            PayItem.QUIET_PAY -> toggleBooleanSettingAndRefresh(item) { lazerPayQuiet = it }
            PayItem.BUY_PREMIUM -> LazerPayment.pay(this, (LazerPay.Request().apply {
                title = "LAZERGRAM Premium"
                stars = 1000L
                subtitle = "Локальный статус на этом устройстве"
                cardAmount = LazerPay.kzt(4.99) + " / мес"
                grantText = "Локальный Premium включён"
                onGrant = Runnable {
                    lazerLocalPremium = true
                    messagesController.updatePremium(userConfig.isPremium)
                    NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.premiumStatusChangedGlobal)
                }
            }))
        }
    }

    private fun askRate() {
        val ctx = parentActivity ?: return
        val input = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(lazerPayKztRate.toString())
            setSelection(text.length)
        }
        AlertDialog.Builder(ctx)
            .setTitle("Курс тенге за 1 $")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                val v = input.text.toString().trim().toIntOrNull()
                if (v != null && v in 1..100000) {
                    lazerPayKztRate = v
                    listView.adapter?.update(true)
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun pick(title: String, names: List<String>, current: Int, onPick: (Int) -> Unit) {
        val ctx = parentActivity ?: return
        val labels = Array<CharSequence>(names.size) { (if (it == current) "✓  " else "     ") + names[it] }
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setItems(labels) { _, which ->
                onPick(which)
                listView.adapter?.update(true)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
