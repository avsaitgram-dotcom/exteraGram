@file:JvmName("LazerConfig")

package com.exteragram.messenger

import com.exteragram.messenger.config.BooleanPref
import com.exteragram.messenger.config.LongPref
import com.exteragram.messenger.config.StringPref
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import java.math.BigDecimal

var lazerLocalPremium by BooleanPref(false)
var lazerLocalBadge by BooleanPref(true)
var lazerPremiumEffects by BooleanPref(true)

// LAZERGRAM: локальные визуальные отметки профиля (не официальная верификация)
var lazerVisualTelegramBadge by BooleanPref(false)
var lazerVisualMajorBadge by BooleanPref(false)
var lazerVisualFragmentBadge by BooleanPref(false)
var lazerVisualLazergramBadge by BooleanPref(false)

// ID премиум-эмодзи для значков (Major / Fragment / LAZERGRAM). 0 = не задан.
var lazerBadgeIdMajor by LongPref(0L)
var lazerBadgeIdFragment by LongPref(0L)
var lazerBadgeIdLazergram by LongPref(0L)
// true, если галочку Telegram (verified) выставили мы, а не сервер
var lazerVerifiedApplied by BooleanPref(false)

/** Документ-ID эмодзи-значка, который нужно показать рядом с твоим именем (0 - ничего). */
fun lazerVisualBadgeId(): Long {
    if (!lazerLocalBadge) return 0L
    if (lazerVisualLazergramBadge && lazerBadgeIdLazergram != 0L) return lazerBadgeIdLazergram
    if (lazerVisualFragmentBadge && lazerBadgeIdFragment != 0L) return lazerBadgeIdFragment
    if (lazerVisualMajorBadge && lazerBadgeIdMajor != 0L) return lazerBadgeIdMajor
    return 0L
}

// LAZERGRAM demo wallet: virtual balances only; never connected to Telegram payments.
var lazerVirtualGram by LongPref(0L)
var lazerLocalStarsEnabled by BooleanPref(false)
var lazerLocalStars by LongPref(0L)
var lazerLocalTonEnabled by BooleanPref(false)
var lazerLocalTonNano by LongPref(0L)

// LAZERGRAM: визуальные (только на этом устройстве) номер, юзернейм и NFT. Сервер ничего не знает.
var lazerVisualPhone by StringPref("")
var lazerVisualUsername by StringPref("")
// формат: одна строка на NFT -> эмодзи \t название \t цвет (#RRGGBB)
var lazerVisualNfts by StringPref("")

private val lazerNftPalette = intArrayOf(
    0xFF3FA9F5.toInt(), 0xFFB16CEA.toInt(), 0xFFFF7A59.toInt(),
    0xFF43C59E.toInt(), 0xFFFFC93C.toInt(), 0xFFEF5DA8.toInt()
)

/** Каждый элемент: [эмодзи, название, цвет #RRGGBB (может быть пустым)] */
fun lazerVisualNftList(): List<Array<String>> {
    val raw = lazerVisualNfts
    if (raw.isEmpty()) return emptyList()
    val out = ArrayList<Array<String>>()
    for (line in raw.split('\n')) {
        if (line.isBlank()) continue
        val p = line.split('\t')
        out.add(arrayOf(p.getOrElse(0) { "🎁" }, p.getOrElse(1) { "NFT" }, p.getOrElse(2) { "" }))
    }
    return out
}

fun lazerAddVisualNft(emoji: String, title: String, colorHex: String) {
    fun clean(v: String) = v.replace('\t', ' ').replace('\n', ' ').trim()
    val line = clean(emoji.ifBlank { "🎁" }) + "\t" + clean(title.ifBlank { "NFT" }) + "\t" + clean(colorHex)
    lazerVisualNfts = if (lazerVisualNfts.isEmpty()) line else lazerVisualNfts + "\n" + line
}

fun lazerRemoveVisualNft(index: Int) {
    val list = lazerVisualNftList().toMutableList()
    if (index !in list.indices) return
    list.removeAt(index)
    lazerVisualNfts = list.joinToString("\n") { it[0] + "\t" + it[1] + "\t" + it[2] }
}

/** Цвет NFT: введённый #RRGGBB либо цвет из палитры по номеру. */
fun lazerNftColor(hex: String, index: Int): Int {
    return try {
        if (hex.isBlank()) throw IllegalArgumentException()
        android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex") or 0xFF000000.toInt()
    } catch (e: Exception) {
        lazerNftPalette[Math.floorMod(index, lazerNftPalette.size)]
    }
}

/** Приводит ввод к виду +888 0123 4567. Возвращает null, если это не похоже на номер. */
fun lazerNormalizePhone(input: String): String? {
    val digits = input.filter { it.isDigit() }
    if (digits.length < 4 || digits.length > 15) return null
    return if (digits.startsWith("888")) {
        "+888 " + digits.substring(3).chunked(4).joinToString(" ")
    } else {
        "+$digits"
    }
}

/** Приводит ввод к юзернейму без @. Занят он или нет — не проверяется, это только визуал. */
fun lazerNormalizeUsername(input: String): String? {
    val u = input.trim().removePrefix("@")
    return if (Regex("^[A-Za-z][A-Za-z0-9_]{3,31}$").matches(u)) u else null
}

// ---- LAZERGRAM: настоящие NFT по ссылке, только визуально (видны только на этом устройстве) ----

/** Карточка GRAM в профиле. */
var lazerCardEnabled by BooleanPref(false)

/** Синхронизация с чужим сервером. Пусто = выключена, в настройках не показывается. */
var lazerSyncUrl by StringPref("")
var lazerSyncKey by StringPref("")

// одна строка = один слаг NFT, например PlushPepe-1234
var lazerNftSlugsRaw by StringPref("")
// одна строка = "id диалога<TAB>слаг": NFT, "подаренные" в чужие профили (тоже визуально)
var lazerGiftedRaw by StringPref("")

fun lazerNftSlugs(): List<String> =
    lazerNftSlugsRaw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }

fun lazerAddNftSlug(slug: String) {
    val list = lazerNftSlugs()
    if (list.any { it.equals(slug, ignoreCase = true) }) return
    lazerNftSlugsRaw = (list + slug).joinToString("\n")
}

fun lazerRemoveNftSlug(index: Int) {
    val list = lazerNftSlugs().toMutableList()
    if (index !in list.indices) return
    list.removeAt(index)
    lazerNftSlugsRaw = list.joinToString("\n")
}

fun lazerGiftedSlugs(dialogId: Long): List<String> =
    lazerGiftedRaw.split('\n').mapNotNull { line ->
        val p = line.split('\t')
        if (p.size == 2 && p[0] == dialogId.toString() && p[1].isNotBlank() && !p[1].startsWith("g:")) p[1].trim() else null
    }

/** NFT "подарен" в чужой профиль (визуально). */
fun lazerAddGifted(dialogId: Long, slug: String) {
    if (lazerGiftedSlugs(dialogId).any { it.equals(slug, ignoreCase = true) }) return
    lazerGiftedRaw = (lazerGiftedRaw.split('\n').filter { it.isNotBlank() } + "$dialogId\t$slug").joinToString("\n")
}

/** Обычный подарок из каталога "подарен" в чужой профиль (визуально). В строке хранится как g:<id>. */
fun lazerAddGiftedGift(dialogId: Long, giftId: Long) {
    lazerGiftedRaw = (lazerGiftedRaw.split('\n').filter { it.isNotBlank() } + "$dialogId\tg:$giftId").joinToString("\n")
}

fun lazerGiftedGiftIds(dialogId: Long): List<Long> =
    lazerGiftedRaw.split('\n').mapNotNull { line ->
        val p = line.split('\t')
        if (p.size == 2 && p[0] == dialogId.toString() && p[1].startsWith("g:")) p[1].substring(2).toLongOrNull() else null
    }

/** Принимает ссылку t.me/nft/PlushPepe-1234 или просто PlushPepe-1234. Возвращает слаг или null. */
fun lazerNormalizeSlug(input: String): String? {
    var v = input.trim()
    v = v.substringBefore('?').substringBefore('#').trimEnd('/')
    if (v.contains("/")) v = v.substringAfterLast('/')
    return if (Regex("^[A-Za-z0-9_]+-[0-9]+$").matches(v)) v else null
}

/** Баланс TON из нанотонов в обычный вид: 1500000000 -> 1.5 */
fun lazerFormatTon(nano: Long): String =
    BigDecimal(nano).movePointLeft(9).stripTrailingZeros().toPlainString()

/** Подпись под визуальным юзернеймом: без настоящих юзернеймов, чтобы они не просвечивали, но с добавленными визуальными. */
fun lazerUsernameValue(value: CharSequence?): CharSequence {
    val base = LocaleController.getString(R.string.Username)
    val extras = lazerExtraUsernames()
    return if (extras.isEmpty()) base else base + " · ещё: " + extras.joinToString(", ") { "@$it" }
}

// ---- LAZERGRAM: цена визуального номера (только у +888) ----
var lazerVisualPhonePrice by StringPref("")

// ---- LAZERGRAM: много визуальных юзернеймов (основной хранится в lazerVisualUsername) ----
var lazerUsernameExtras by StringPref("")

fun lazerExtraUsernames(): List<String> =
    lazerUsernameExtras.split('\n').map { it.trim() }.filter { it.isNotEmpty() }

fun lazerAddExtraUsername(name: String) {
    if (name.equals(lazerVisualUsername, ignoreCase = true) || lazerExtraUsernames().any { it.equals(name, ignoreCase = true) }) return
    lazerUsernameExtras = (lazerExtraUsernames() + name).joinToString("\n")
}

fun lazerRemoveExtraUsername(index: Int) {
    val list = lazerExtraUsernames().toMutableList()
    if (index !in list.indices) return
    list.removeAt(index)
    lazerUsernameExtras = list.joinToString("\n")
}

/** Оценочная цена юзернейма в локальных TON по длине. */
fun lazerUsernamePriceTon(name: String): Long = when (name.length) {
    4 -> 12_000L
    5 -> 1_500L
    6 -> 300L
    7 -> 80L
    else -> 15L
}

// ---- LAZERGRAM: обычные подарки из каталога, "купленные" себе за локальные звёзды (только визуально) ----

// одна строка = id подарка из каталога
var lazerOwnedGiftsRaw by StringPref("")

fun lazerOwnedGiftIds(): List<Long> =
    lazerOwnedGiftsRaw.split('\n').mapNotNull { it.trim().toLongOrNull() }

fun lazerAddOwnedGift(giftId: Long) {
    val list = lazerOwnedGiftIds()
    if (list.contains(giftId)) return
    lazerOwnedGiftsRaw = (list + giftId).joinToString("\n")
}

/** Адрес на визуальной карточке. Намеренно НЕ настоящий адрес TON: на него нельзя отправить деньги. */
fun lazerCardAddress(): String = "LAZERGRAMVISUALONLYNOTAREALWALLETADDRESS0000AAAA"

// ---- LAZERGRAM: режим iPhone (запоминает прежние настройки, чтобы вернуть при выключении) ----
var lazerIosMode by BooleanPref(false)
var lazerIosBackup by StringPref("")

// ---- LAZERGRAM: режим призрака ----
var lazerGhostRead by BooleanPref(true)      // не отправлять "прочитано"
var lazerGhostTyping by BooleanPref(true)    // не отправлять "печатает..."
var lazerGhostOnline by BooleanPref(true)    // не отправлять статус "в сети"
var lazerGhostKeepDeleted by BooleanPref(true) // не стирать сообщения, удалённые собеседником у всех
// один раз после обновления включаем призрака и режим iPhone (см. LazerBoot)
var lazerBootV2 by BooleanPref(false)

