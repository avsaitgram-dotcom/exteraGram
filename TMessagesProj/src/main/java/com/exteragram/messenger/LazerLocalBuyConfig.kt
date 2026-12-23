@file:JvmName("LazerLocalBuyConfig")

package com.exteragram.messenger

import com.exteragram.messenger.config.BooleanPref
import com.exteragram.messenger.config.IntegerPref
import com.exteragram.messenger.config.StringPref

var lazerBuyEnabled by BooleanPref(true)
var lazerBuyPremium by BooleanPref(true)
/** 0 = ★, 1 = GRAM, 2 = тестовая карта. */
var lazerBuyMethod by IntegerPref(0)
/** 0 = ★/GRAM → карта, 1 = карта → ★/GRAM, 2 = спрашивать. */
var lazerBuyPriority by IntegerPref(2)
var lazerBuyConvert by BooleanPref(true)
/** Сколько звёзд в 1 GRAM. */
var lazerBuyRate by IntegerPref(150)
var lazerBuyBots by BooleanPref(true)
var lazerBuyBotExceptions by StringPref("")
var lazerBuyReceipt by BooleanPref(true)
var lazerBuyHaptic by BooleanPref(true)
/** Предохранитель: блокирует сетевые запросы списания. */
var lazerBuyBlockReal by BooleanPref(true)
/** Локально «подаренный» Premium: dialogId по строкам. */
var lazerLocalPremiumGifts by StringPref("")
var lazerBuyReceipts by StringPref("")
