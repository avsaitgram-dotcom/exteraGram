package com.exteragram.messenger.preferences

import android.view.View
import android.widget.EditText
import com.exteragram.messenger.*
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

class LazergramLocalBuyActivity : BasePreferencesActivity() {
    override fun onFragmentCreate(): Boolean {
        if (!com.exteragram.messenger.LazerGate.allow()) return false
        return super.onFragmentCreate()
    }


    override fun getTitle(): String = "Локальные покупки"

    private val methods = arrayOf("★", "GRAM", "Тестовая карта")
    private val priorities = arrayOf("★/GRAM → карта", "Карта → ★/GRAM", "Спрашивать")

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader(if (lazerBuyEnabled) "Все покупки только локальные" else "⚠️ Реальные списания разрешены"))
        items.add(uButton(12, "Баланс", value = "★ $lazerLocalStars / GRAM ${LazerPurchaseRouter.gram(lazerLocalTonNano)}", searchable = false))
        items.add(UItem.asShadow())
        items.add(UItem.asHeader("Покупки ★/GRAM"))
        items.add(uCheck(1, "Локальные покупки", lazerBuyEnabled, "Только звёзды и GRAM на этом телефоне, без карты и Google Play. Настоящие привилегии не выдаются", searchable = false))
        items.add(uCheck(2, "Premium за локальные ★/GRAM", lazerBuyPremium, "Цена 1000 ★", searchable = false))
        items.add(uButton(3, "Способ по умолчанию", value = methods[lazerBuyMethod], searchable = false))
        items.add(uButton(13, "Приоритет", value = priorities[lazerBuyPriority], searchable = false))
        items.add(uButton(14, "Код 3-D Secure", value = lazerPay3dsCode, searchable = false))
        items.add(uCheck(4, "Конвертация GRAM ↔ Звёзды", lazerBuyConvert, searchable = false))
        items.add(uButton(5, "Курс", value = "1 GRAM = $lazerBuyRate ★", searchable = false))
        items.add(uCheck(6, "Перехват оплат в ботах", lazerBuyBots, searchable = false))
        items.add(uButton(7, "Боты-исключения", value = lazerBuyBotExceptions.ifEmpty { "нет" }, subtext = "Username через запятую. Действует только при выключенном предохранителе", searchable = false))
        items.add(uCheck(8, "Показывать чек", lazerBuyReceipt, searchable = false))
        items.add(uCheck(9, "Звук и вибрация при списании", lazerBuyHaptic, "Короткий сигнал и отклик", searchable = false))
        items.add(uCheck(10, "Запретить реальные списания", lazerBuyBlockReal, "Блокирует оплату звёздами, TON, картой в ботах и Google Play, пока включены локальные покупки", searchable = false))
        items.add(uButton(11, "Последние локальные покупки", searchable = false))
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        when (item.id) {
            1 -> toggleBooleanSettingAndRefresh(item) { lazerBuyEnabled = it }
            2 -> toggleBooleanSettingAndRefresh(item) { lazerBuyPremium = it }
            3 -> { lazerBuyMethod = (lazerBuyMethod + 1) % 3; listView.adapter?.update(true) }
            13 -> { lazerBuyPriority = (lazerBuyPriority + 1) % 3; listView.adapter?.update(true) }
            14 -> ask("Код 3-D Secure", lazerPay3dsCode) { v -> if (v.length in 3..6 && v.all { it.isDigit() }) lazerPay3dsCode = v }
            12 -> presentFragment(LazergramPreferencesActivity())
            4 -> toggleBooleanSettingAndRefresh(item) { lazerBuyConvert = it }
            5 -> ask("Звёзд за 1 GRAM", lazerBuyRate.toString()) { v -> v.toIntOrNull()?.takeIf { it in 1..1000000 }?.let { lazerBuyRate = it } }
            6 -> toggleBooleanSettingAndRefresh(item) { lazerBuyBots = it }
            7 -> ask("Боты-исключения", lazerBuyBotExceptions) { lazerBuyBotExceptions = it }
            8 -> toggleBooleanSettingAndRefresh(item) { lazerBuyReceipt = it }
            9 -> toggleBooleanSettingAndRefresh(item) { lazerBuyHaptic = it }
            10 -> toggleBooleanSettingAndRefresh(item) { lazerBuyBlockReal = it }
            11 -> parentActivity?.let { AlertDialog.Builder(it).setTitle("Покупки").setMessage(lazerBuyReceipts.ifEmpty { "Пока пусто" }).setPositiveButton("OK", null).show() }
        }
    }

    private fun ask(title: String, current: String, onSave: (String) -> Unit) {
        val ctx = parentActivity ?: return
        val input = EditText(ctx).apply { setText(current) }
        AlertDialog.Builder(ctx).setTitle(title).setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                onSave(input.text.toString().trim())
                listView.adapter?.update(true)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
