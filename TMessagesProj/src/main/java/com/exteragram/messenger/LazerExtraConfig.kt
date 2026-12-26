@file:JvmName("LazerExtraConfig")

package com.exteragram.messenger

import com.exteragram.messenger.config.BooleanPref
import com.exteragram.messenger.config.IntegerPref
import com.exteragram.messenger.config.StringPref
import com.exteragram.messenger.config.allDelegates
import org.json.JSONObject

var lazerSecureScreen by BooleanPref(false)
/** 0 как в теме, 1 синий, 2 зелёный, 3 фиолетовый, 4 неон */
var lazerAccent by IntegerPref(0)
val lazerAccentNames = arrayOf("Как в теме", "Синий", "Зелёный", "Фиолетовый", "Неон")
var lazerHideAvatars by BooleanPref(false)
/** 0 выкл, 1 снег, 2 звёзды, 3 неон */
var lazerChatEffect by IntegerPref(0)

var lazerProfileMusicEnabled by BooleanPref(false)
var lazerProfileMusicUri by StringPref("")
var lazerProfileMusicName by StringPref("")
/** 0 выкл, 1 басы, 2 ритм, 3 авто */
var lazerProfileMusicMode by IntegerPref(3)
var lazerProfileMusicBassSens by IntegerPref(50)
var lazerProfileMusicRhythmSens by IntegerPref(50)
/** Амплитуда в процентах: 100..130 = 1.00..1.30 */
var lazerProfileMusicScale by IntegerPref(112)
var lazerProfileMusicGlow by BooleanPref(true)
var lazerProfileMusicSway by BooleanPref(false)
var lazerProfileMusicColor by IntegerPref(0)

var lazerFakeStatsEnabled by BooleanPref(false)
var lazerFakeSubs by IntegerPref(0)
var lazerFakeBotsEnabled by BooleanPref(false)
var lazerFakeStars by IntegerPref(0)
var lazerChannelLink by StringPref("")

val lazerEffectNames = arrayOf("Выкл", "Снег", "Звёзды", "Неон")
val lazerMusicModes = arrayOf("Выкл", "Басы", "Ритм", "Авто")
val lazerMusicColorNames = arrayOf("Синий", "Зелёный", "Фиолетовый", "Неон")

/** Ключи, влияющие на реальные списания, импортом не меняются. */
private val protectedKeys = setOf("lazerBuyEnabled", "lazerBuyBlockReal")

private fun lazerDelegates(): List<com.exteragram.messenger.config.BasePref<*>> {
    // обращение загружает файлы настроек, чтобы их ключи зарегистрировались
    listOf<Any>(lazerIosMode, lazerPayEnabled, lazerBuyEnabled, lazerProfileGlow, lazerVisuals, lazerIosBlur)
    // ключ админ-панели не попадает в экспорт и импорт
    return allDelegates.filter { it.key.startsWith("lazer") && !it.key.startsWith("lazerAdmin") }
}

fun exportLazerSettings(): String {
    val json = JSONObject()
    val stored = preferences.all
    for (d in lazerDelegates()) stored[d.key]?.let { json.put(d.key, it) }
    return json.toString()
}

/** @return число применённых настроек или -1, если строка не JSON. */
fun importLazerSettings(text: String): Int {
    if (!LazerGate.isActivated()) return -1
    val json = try { JSONObject(text) } catch (_: Exception) { return -1 }
    var count = 0
    val edit = editor
    val list = lazerDelegates()
    for (d in list) {
        if (!json.has(d.key) || d.key in protectedKeys) continue
        if (d.key == "lazerActivated" || d.key == "lazerGatePromptShown") continue
        try {
            when (d.defaultValue) {
                is Boolean -> edit.putBoolean(d.key, json.getBoolean(d.key))
                is Int -> edit.putInt(d.key, json.getInt(d.key))
                is Long -> edit.putLong(d.key, json.getLong(d.key))
                is Float -> edit.putFloat(d.key, json.getDouble(d.key).toFloat())
                is String -> edit.putString(d.key, json.getString(d.key))
                else -> continue
            }
            count++
        } catch (_: Exception) {
        }
    }
    edit.apply()
    list.forEach { it.invalidate() }
    return count
}

fun resetLazerExtra() {
    lazerSecureScreen = false
    lazerAccent = 0
    lazerHideAvatars = false
    lazerChatEffect = 0
    lazerProfileMusicEnabled = false
    lazerProfileMusicMode = 3
    lazerProfileMusicBassSens = 50
    lazerProfileMusicRhythmSens = 50
    lazerProfileMusicScale = 112
    lazerProfileMusicGlow = true
    lazerProfileMusicSway = false
    lazerProfileMusicColor = 0
}

var lazerPortalEnabled by BooleanPref(true)
var lazerPortalCustomPackages by StringPref("")
var lazerPortalWarned by BooleanPref(false)
