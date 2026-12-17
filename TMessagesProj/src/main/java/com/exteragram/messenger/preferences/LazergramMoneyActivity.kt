package com.exteragram.messenger.preferences

import android.text.InputType
import android.view.View
import android.widget.EditText
import com.exteragram.messenger.LazerMoney
import com.exteragram.messenger.lazerLocalStars
import com.exteragram.messenger.lazerLocalStarsEnabled
import com.exteragram.messenger.lazerLocalTonEnabled
import com.exteragram.messenger.lazerLocalTonNano
import org.telegram.messenger.NotificationCenter
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.math.BigDecimal
import java.util.ArrayList

/**
 * LAZERGRAM: локальный демо-кошелёк. Здесь только баланс и переключатели.
 * Пополнение: Telegram Stars -> «Купить звёзды» или «Мой GRAM» -> «Пополнить» (тестовая карта).
 */
class LazergramMoneyActivity : BasePreferencesActivity() {
    private enum class Item { STARS_ON, TON_ON, SEND }

    override fun getTitle() = "Мои деньги"

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader("БАЛАНС (ТОЛЬКО НА ЭТОМ УСТРОЙСТВЕ)"))
        items.add(UItem.asHeader("${LazerMoney.gramText()} GRAM   ·   $lazerLocalStars Stars"))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("Включить локальные деньги"))
        items.add(uCheck(Item.STARS_ON.ordinal + 1, "Локальные звёзды", lazerLocalStarsEnabled, "Кнопка «Купить звёзды» принимает тестовую карту и начисляет звёзды сюда", searchable = false))
        items.add(uCheck(Item.TON_ON.ordinal + 1, "Локальный GRAM", lazerLocalTonEnabled, "Пополнение GRAM открывает оплату тестовой картой вместо Fragment", searchable = false))
        items.add(UItem.asShadow())

        items.add(uButton(Item.SEND.ordinal + 1, "Отправить GRAM", subtext = "Демонстрационный перевод с подтверждением", showDivider = false, searchable = false))
        items.add(UItem.asShadow())
        items.add(UItem.asHeader("Все операции только в локальном демо-балансе. Реальные Stars, TON, банковские карты и деньги не затрагиваются."))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        when (item.id) {
            Item.STARS_ON.ordinal + 1 -> toggleBooleanSettingAndRefresh(item) {
                lazerLocalStarsEnabled = it
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated)
            }
            Item.TON_ON.ordinal + 1 -> toggleBooleanSettingAndRefresh(item) {
                lazerLocalTonEnabled = it
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated)
            }
            Item.SEND.ordinal + 1 -> askAmount("Сумма отправки в GRAM") { amount -> confirmSend(amount) }
        }
    }

    private fun askAmount(title: String, callback: (BigDecimal) -> Unit) {
        val ctx = parentActivity ?: return
        val input = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Например, 10"
        }
        AlertDialog.Builder(ctx).setTitle(title).setView(input)
            .setPositiveButton("Продолжить") { _, _ ->
                val amount = input.text.toString().trim().toBigDecimalOrNull()
                if (amount == null || amount <= BigDecimal.ZERO || amount > BigDecimal("100000")) {
                    BulletinFactory.of(this).createErrorBulletin("Укажи сумму от 0 до 100000").show()
                } else callback(amount)
            }.setNegativeButton("Отмена", null).show()
    }

    private fun confirmSend(amount: BigDecimal) {
        val ctx = parentActivity ?: return
        val nano = amount.movePointRight(9).toBigInteger()
        if (nano.signum() <= 0 || nano.bitLength() > 62) {
            BulletinFactory.of(this).createErrorBulletin("Неверная сумма").show()
            return
        }
        val nanoLong = nano.toLong()
        AlertDialog.Builder(ctx).setTitle("Подтвердите перевод")
            .setMessage("Отправить ${amount.stripTrailingZeros().toPlainString()} виртуальных GRAM?\nРеального перевода не будет.")
            .setPositiveButton("Подтвердить") { _, _ ->
                if (nanoLong > lazerLocalTonNano) {
                    BulletinFactory.of(this).createErrorBulletin("Недостаточно виртуальных GRAM").show()
                } else {
                    lazerLocalTonNano -= nanoLong
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated)
                    listView.adapter?.update(true)
                    BulletinFactory.of(this).createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, "Демо-перевод выполнен").show()
                }
            }.setNegativeButton("Отмена", null).show()
    }
}
