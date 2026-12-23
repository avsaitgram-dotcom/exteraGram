/*

 LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 «Тестовая оплата»: локальная визуальная симуляция оплаты. Ничего не отправляется, реальных списаний нет.

*/
@file:JvmName("LazerPayConfig")

package com.exteragram.messenger

import com.exteragram.messenger.config.BooleanPref
import com.exteragram.messenger.config.IntegerPref
import com.exteragram.messenger.config.StringPref

/** Главный выключатель. Выключено = старые окна оплаты без изменений. */
var lazerPayEnabled by BooleanPref(true)

/** Подставлять 4242 4242 4242 4242 · 12/36 · 000 при открытии формы. */
var lazerPayAutofill by BooleanPref(true)

/** Индекс LazerPay.Style: 0 Black, 1 Glass, 2 TON Blue, 3 Gold, 4 Neon. */
var lazerPayCardStyle by IntegerPref(0)

/** Индекс LazerPay.Network: 0 Авто, 1 Visa, 2 Mastercard, 3 МИР. */
var lazerPayNetwork by IntegerPref(0)

/** Показывать CVV цифрами на обороте карты (иначе точки). */
var lazerPayShowCvv by BooleanPref(true)

/** Между проверкой карты и обработкой показывать окно 3-D Secure (код 000). */
var lazerPay3ds by BooleanPref(false)
var lazerPay3dsCode by StringPref("000")

/** Симулировать отказ банка. */
var lazerPayFail by BooleanPref(false)

/** 0 = «Карта отклонена», 1 = «Недостаточно средств». */
var lazerPayFailType by IntegerPref(0)

/** Звук и вибрация на успехе. */
var lazerPaySoundHaptic by BooleanPref(true)

/** Показывать чек на экране успеха (в «Последних чеках» он сохраняется всегда). */
var lazerPayShowReceipt by BooleanPref(true)

/** Последние чеки, по одному на строку: id TAB время TAB last4 TAB срок TAB сумма TAB товар TAB способ. Полный номер и CVV НЕ хранятся. */
var lazerPayReceipts by StringPref("")

/** Курс тенге за 1 USD для подписей цен («₸»). Меняется в «Тестовая оплата → Курс тенге». */
var lazerPayKztRate by IntegerPref(455)

/** Автооплата тестовой картой: без ручного ввода. */
var lazerPayAuto by BooleanPref(false)

/** Тихая автооплата: без экрана, только тост и вибрация. */
var lazerPayQuiet by BooleanPref(false)
