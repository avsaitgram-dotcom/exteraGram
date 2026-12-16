package com.exteragram.messenger.preferences

import android.text.InputType
import android.view.View
import android.widget.EditText
import com.exteragram.messenger.lazerFormatTon
import com.exteragram.messenger.lazerLocalStars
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
 * LAZERGRAM «Мои деньги»: показывает локальные GRAM (TON) и звёзды. Всё визуально, только на этом устройстве.
 * Пополнение здесь нет: GRAM пополняются в разделе TON («Пополнить»), звёзды в «Купить звёзды» (тестовая карта).
 */
class LazergramMoneyActivity : BasePreferencesActivity() {
    private enum class Item { SEND }

    override fun getTitle() = "Мои деньги"

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader("LAZERGRAM • БАЛАНС"))
        items.add(UItem.asHeader(lazerFormatTon(lazerLocalTonNano) + " GRAM   ·   " + lazerLocalStars + " ⭐"))
        items.add(UItem.asShadow())

        items.add(
            uButton(
                Item.SEND.ordinal + 1,
                "Отправить GRAM",
                subtext = "Демонстрационный перевод, настоящих денег нет",
                showDivider = false,
                searchable = false
            )
        )
        items.add(UItem.asShadow())
        items.add(
            UItem.asHeader(
                "Пополнить GRAM: Настройки → TON → Пополнить. Пополнить звёзды: Настройки → Telegram Stars → Купить звёзды. " +
                    "Оплата только тестовой картой."
            )
        )
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id == Item.SEND.ordinal + 1) askSend()
    }

    private fun askSend() {
        val ctx = parentActivity ?: return
        val input = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setHint("Сколько GRAM")
        }
        AlertDialog.Builder(ctx)
            .setTitle("Отправить GRAM")
            .setView(input)
            .setPositiveButton("Отправить") { _, _ ->
                val amount = input.text.toString().trim().toBigDecimalOrNull()
                if (amount == null || amount <= BigDecimal.ZERO) {
                    BulletinFactory.of(this).createErrorBulletin("Укажи сумму больше 0").show()
                    return@setPositiveButton
                }
                val nano = amount.movePointRight(9).toLong()
                if (!lazerLocalTonEnabled || nano > lazerLocalTonNano) {
                    BulletinFactory.of(this).createErrorBulletin("Недостаточно GRAM").show()
                } else {
                    lazerLocalTonNano -= nano
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated)
                    listView.adapter?.update(true)
                    BulletinFactory.of(this)
                        .createSimpleBulletin(org.telegram.messenger.R.raw.contact_check, "Демо-перевод выполнен")
                        .show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
