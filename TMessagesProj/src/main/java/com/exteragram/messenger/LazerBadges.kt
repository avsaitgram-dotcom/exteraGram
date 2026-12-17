/*

 LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 Визуальные отметки профиля: только на этом устройстве, сервер ничего не знает.

*/

package com.exteragram.messenger

import org.telegram.messenger.MessagesController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.TLRPC

object LazerBadges {

    private fun telegramCheckOn(): Boolean = lazerLocalBadge && lazerVisualTelegramBadge

    /** Выставляет (или снимает) галочку Telegram у твоего пользователя. assumeSelf = объект точно твой. */
    @JvmStatic
    @JvmOverloads
    fun applyToUser(account: Int, user: TLRPC.User?, assumeSelf: Boolean = false) {
        if (user == null) return
        if (!assumeSelf && user.id != UserConfig.getInstance(account).clientUserId) return
        if (telegramCheckOn()) {
            user.verified = true
            lazerVerifiedApplied = true
        } else if (lazerVerifiedApplied) {
            user.verified = false
        }
    }

    /** Перечитать настройки: обновить объекты пользователя и интерфейс. */
    @JvmStatic
    fun refresh(account: Int) {
        val config = UserConfig.getInstance(account)
        val me = config.clientUserId
        if (me == 0L) return
        applyToUser(account, MessagesController.getInstance(account).getUser(me), true)
        applyToUser(account, config.getCurrentUser(), true)
        if (!telegramCheckOn()) {
            lazerVerifiedApplied = false
        }
        NotificationCenter.getInstance(account).postNotificationName(
            NotificationCenter.updateInterfaces,
            MessagesController.UPDATE_MASK_NAME or MessagesController.UPDATE_MASK_EMOJI_STATUS
        )
    }
}
