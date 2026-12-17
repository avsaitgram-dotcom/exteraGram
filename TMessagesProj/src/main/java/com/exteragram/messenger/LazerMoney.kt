/*

 LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 Локальные (демо) деньги. Реальные Stars, TON и банковские карты не затрагиваются.

*/

package com.exteragram.messenger

import java.math.BigDecimal

object LazerMoney {
    /** GRAM (в клиенте TON показывается как GRAM) из локального баланса. */
    @JvmStatic
    fun gramText(): String = BigDecimal(lazerLocalTonNano).movePointLeft(9).stripTrailingZeros().toPlainString()

    /** Короткая строка для пункта настроек. Пусто, если локальные деньги не включены. */
    @JvmStatic
    fun summary(): String {
        val parts = ArrayList<String>()
        if (lazerLocalTonEnabled) parts.add(gramText() + " GRAM")
        if (lazerLocalStarsEnabled) parts.add(lazerLocalStars.toString() + " ⭐")
        return parts.joinToString(" · ")
    }
}
