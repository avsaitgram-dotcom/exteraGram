package com.exteragram.messenger.preferences

import android.view.View
import com.exteragram.messenger.LazerPay
import com.exteragram.messenger.LazerReceiptView
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

/** LAZERGRAM: последние чеки тестовой оплаты (локальный визуальный список). */
class LazergramReceiptsActivity : BasePreferencesActivity() {
    override fun onFragmentCreate(): Boolean {
        if (!com.exteragram.messenger.LazerGate.allow()) return false
        return super.onFragmentCreate()
    }


    private val clearId = 999_999

    override fun getTitle(): String = "Последние чеки"

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        val list = LazerPay.loadReceipts()
        items.add(UItem.asHeader(if (list.isEmpty()) "Чеков пока нет" else "Нажми на чек, чтобы открыть"))
        list.forEachIndexed { i, r ->
            items.add(uButton(i + 1, r.title, value = r.amount, subtext = "${LazerPay.formatDate(r.time)} · ${r.id}", showDivider = i != list.lastIndex, searchable = false))
        }
        items.add(UItem.asShadow())
        if (list.isNotEmpty()) {
            items.add(uButton(clearId, "Очистить список", red = true, showDivider = false, searchable = false))
            items.add(UItem.asShadow())
        }
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        val ctx = parentActivity ?: return
        if (item.id == clearId) {
            AlertDialog.Builder(ctx)
                .setTitle("Очистить чеки?")
                .setMessage("Удалятся только записи в этом списке. Выданные NFT и подарки останутся.")
                .setPositiveButton("Очистить") { _, _ ->
                    LazerPay.clearReceipts()
                    listView.adapter?.update(true)
                }
                .setNegativeButton("Отмена", null)
                .show()
            return
        }
        val r = LazerPay.loadReceipts().getOrNull(item.id - 1) ?: return
        AlertDialog.Builder(ctx)
            .setView(LazerReceiptView(ctx, r))
            .setPositiveButton("Закрыть", null)
            .show()
    }
}
