package com.exteragram.messenger.preferences

import android.view.View
import com.exteragram.messenger.lazerAddOwnedGift
import com.exteragram.messenger.lazerLocalStars
import com.exteragram.messenger.LazerCheckoutActivity
import com.exteragram.messenger.LazerPay
import com.exteragram.messenger.LazerPayment
import com.exteragram.messenger.lazerPayEnabled
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import org.telegram.ui.Stars.StarsController
import java.util.ArrayList

/** LAZERGRAM: каталог подарков. «Покупка» только визуальная: списывает локальные звёзды и кладёт подарок в твой профиль на этом телефоне. */
class LazergramShopActivity : BasePreferencesActivity(), NotificationCenter.NotificationCenterDelegate {

    override fun getTitle(): String = "Магазин LAZERGRAM"

    override fun onFragmentCreate(): Boolean {
        if (!com.exteragram.messenger.LazerGate.allow()) return false
        notificationCenter.addWeakObserver(this, NotificationCenter.starGiftsLoaded)
        StarsController.getInstance(currentAccount).loadStarGifts()
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        notificationCenter.removeObserver(this, NotificationCenter.starGiftsLoaded)
        super.onFragmentDestroy()
    }

    override fun didReceivedNotification(id: Int, account: Int, vararg args: Any?) {
        if (id == NotificationCenter.starGiftsLoaded) {
            listView.adapter?.update(true)
        }
    }

    private fun catalog() = StarsController.getInstance(currentAccount).sortedGifts

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader("Локальный баланс: $lazerLocalStars звёзд"))
        val gifts = catalog()
        if (gifts.isEmpty()) {
            items.add(uButton(ITEM_BASE - 1, "Каталог загружается…", searchable = false))
        }
        for (i in gifts.indices) {
            val g = gifts[i]
            val name = if (g.title.isNullOrEmpty()) "Подарок #${g.id}" else g.title
            items.add(uButton(ITEM_BASE + i, name, value = "⭐ ${g.stars}", showDivider = i != gifts.lastIndex, searchable = false))
        }
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        val index = item.id - ITEM_BASE
        val gifts = catalog()
        if (index < 0 || index >= gifts.size) return
        val gift = gifts[index]
        val ctx = parentActivity ?: return
        val name = if (gift.title.isNullOrEmpty()) "Подарок #${gift.id}" else gift.title
        AlertDialog.Builder(ctx)
            .setTitle("Подарить себе (локально)")
            .setMessage("$name за ${gift.stars} локальных звёзд. Только на этом телефоне, настоящих звёзд не тратится.")
            .setPositiveButton("Подарить") { _, _ ->
                if (lazerPayEnabled) {
                    // Checkout: способ «Звёзды» спишет локальный баланс, «Карта» и «СБП» его не трогают
                    LazerPayment.pay(this, (LazerPay.Request().apply {
                        title = name
                        subtitle = "Подарок из магазина LAZERGRAM"
                        cardAmount = "${gift.stars} ⭐ · ${LazerPay.starsKzt(gift.stars.toLong())}"
                        stars = gift.stars.toLong()
                        grantText = "$name добавлен в твой профиль (локально)"
                        onGrant = Runnable { lazerAddOwnedGift(gift.id) }
                    }))
                } else if (gift.stars > lazerLocalStars) {
                    BulletinFactory.of(this).createErrorBulletin("Недостаточно локальных звёзд").show()
                } else {
                    lazerLocalStars -= gift.stars
                    lazerAddOwnedGift(gift.id)
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated)
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, "$name добавлен в твой профиль (локально)").show()
                    listView.adapter?.update(true)
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private companion object {
        const val ITEM_BASE = 1000
    }
}
