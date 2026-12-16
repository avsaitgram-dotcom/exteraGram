
package com.exteragram.messenger.preferences

import android.text.InputType
import android.view.View
import android.widget.EditText
import com.exteragram.messenger.lazerLocalStars
import com.exteragram.messenger.lazerVirtualGram
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.ArrayList

/** Native LAZERGRAM demo wallet. All funds are fictional and stay on this device. */
class LazergramMoneyActivity : BasePreferencesActivity() {
    private enum class Item { TOP_UP, SEND, INFO }

    override fun getTitle() = "Мои деньги"

    private fun usd(): String = BigDecimal(lazerVirtualGram)
        .movePointLeft(2)
        .setScale(2, RoundingMode.DOWN)
        .toPlainString()

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader("LAZERGRAM • ВИРТУАЛЬНЫЙ КОШЕЛЁК"))
        items.add(UItem.asHeader("$lazerVirtualGram GRAM   ·   $lazerLocalStars Stars"))
        items.add(UItem.asHeader("≈ USD ${usd()} · демонстрационный баланс"))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader("ТЕСТОВАЯ КАРТА VISA"))
        items.add(
            uButton(
                Item.INFO.ordinal + 1,
                "V1ERTIX • VISA",
                value = "4242 4242 4242 4242",
                subtext = "12/36 · 000 · Только тестовая карта, реальные платежи отключены",
                searchable = false
            )
        )

        items.add(
            uButton(
                Item.TOP_UP.ordinal + 1,
                "Пополнить",
                subtext = "Виртуальное пополнение с подтверждением",
                searchable = false
            )
        )

        items.add(
            uButton(
                Item.SEND.ordinal + 1,
                "Отправить GRAM",
                subtext = "Демонстрационный перевод с подтверждением",
                showDivider = false,
                searchable = false
            )
        )

        items.add(UItem.asShadow())
        items.add(
            UItem.asHeader(
                "Все операции выполняются только в локальном демо-балансе. " +
                    "Telegram Stars, банковские карты и реальные деньги не затрагиваются."
            )
        )
    }

    override fun onClick(
        item: UItem,
        view: View,
        position: Int,
        x: Float,
        y: Float
    ) {
        when (item.id) {
            Item.INFO.ordinal + 1 -> showCardInfo()
            Item.TOP_UP.ordinal + 1 ->
                askAmount("Сумма пополнения в USD") { amount ->
                    confirmTopUp(amount)
                }

            Item.SEND.ordinal + 1 ->
                askAmount("Сумма отправки в GRAM") { amount ->
                    confirmSend(amount)
                }
        }
    }

    private fun showCardInfo() {
        val ctx = parentActivity ?: return

        AlertDialog.Builder(ctx)
            .setTitle("Тестовая карта VISA")
            .setMessage(
                "4242 4242 4242 4242\n" +
                    "Срок: 12/36\n" +
                    "CVC: 000\n\n" +
                    "Это демонстрационные реквизиты. " +
                    "Они не подключены к банку и не могут списывать реальные деньги."
            )
            .setPositiveButton("Понятно", null)
            .show()
    }

    private fun askAmount(
        title: String,
        callback: (BigDecimal) -> Unit
    ) {
        val ctx = parentActivity ?: return

        val input = EditText(ctx).apply {
            inputType =
                InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Например, 10"
        }

        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("Продолжить") { _, _ ->
                val amount = input.text.toString()
                    .trim()
                    .toBigDecimalOrNull()

                if (
                    amount == null ||
                    amount <= BigDecimal.ZERO ||
                    amount > BigDecimal("100000")
                ) {
                    BulletinFactory.of(this)
                        .createErrorBulletin("Укажи сумму от 0 до 100000")
                        .show()
                } else {
                    callback(amount)
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun confirmTopUp(usdAmount: BigDecimal) {
        val ctx = parentActivity ?: return

        val gram = usdAmount.multiply(BigDecimal(100))
            .setScale(0, RoundingMode.DOWN)
            .longValueExact()

        val stars = usdAmount.multiply(BigDecimal(100))
            .setScale(0, RoundingMode.DOWN)
            .longValueExact()

        AlertDialog.Builder(ctx)
            .setTitle("Подтвердите пополнение")
            .setMessage(
                "Тестовая карта VISA •••• 4242\n" +
                    "Сумма: USD ${usdAmount.setScale(2, RoundingMode.HALF_UP)}\n" +
                    "Будет начислено: $gram GRAM и $stars Stars.\n\n" +
                    "Это только виртуальная операция."
            )
            .setPositiveButton("Подтвердить") { _, _ ->
                lazerVirtualGram =
                    (lazerVirtualGram + gram)
                        .coerceAtMost(9_000_000_000_000_000L)

                lazerLocalStars =
                    (lazerLocalStars + stars)
                        .coerceAtMost(999_999_999_999L)

                listView.adapter?.update(true)

                BulletinFactory.of(this)
                    .createSimpleBulletin(
                        org.telegram.messenger.R.raw.contact_check,
                        "Виртуальный баланс пополнен"
                    )
                    .show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun confirmSend(amount: BigDecimal) {
        val ctx = parentActivity ?: return

        val gram = amount.setScale(0, RoundingMode.DOWN)
            .longValueExact()

        if (gram <= 0L) {
            BulletinFactory.of(this)
                .createErrorBulletin("Минимум 1 GRAM")
                .show()
            return
        }

        AlertDialog.Builder(ctx)
            .setTitle("Подтвердите перевод")
            .setMessage(
                "Отправить $gram виртуальных GRAM?\n" +
                    "Реального перевода не будет."
            )
            .setPositiveButton("Подтвердить") { _, _ ->
                if (gram > lazerVirtualGram) {
                    BulletinFactory.of(this)
                        .createErrorBulletin(
                            "Недостаточно виртуальных GRAM"
                        )
                        .show()
                } else {
                    lazerVirtualGram -= gram

                    listView.adapter?.update(true)

                    BulletinFactory.of(this)
                        .createSimpleBulletin(
                            org.telegram.messenger.R.raw.contact_check,
                            "Демо-перевод выполнен"
                        )
                        .show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
