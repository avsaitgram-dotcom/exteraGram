/*

 LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 Режим призрака: твой телефон просто не отправляет часть служебных запросов. Чужие данные не читаются.

*/

package com.exteragram.messenger

import org.telegram.tgnet.TLObject
import org.telegram.tgnet.TLRPC
import org.telegram.tgnet.tl.TL_account

object LazerGhost {
    /** true: этот запрос не отправляется на сервер. */
    @JvmStatic
    fun shouldDrop(o: TLObject?): Boolean = when (o) {
        is TLRPC.TL_messages_readHistory,
        is TLRPC.TL_channels_readHistory,
        is TLRPC.TL_messages_readMessageContents,
        is TLRPC.TL_channels_readMessageContents -> lazerGhostRead
        is TLRPC.TL_messages_setTyping -> lazerGhostTyping
        is TL_account.updateStatus -> lazerGhostOnline
        else -> false
    }

    /** true: сообщения, удалённые собеседником, остаются у тебя на телефоне. */
    @JvmStatic
    fun keepDeleted(): Boolean = lazerGhostKeepDeleted
}
