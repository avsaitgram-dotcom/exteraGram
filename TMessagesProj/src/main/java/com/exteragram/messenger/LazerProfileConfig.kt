@file:JvmName("LazerProfileConfig")

package com.exteragram.messenger

import com.exteragram.messenger.config.BooleanPref
import com.exteragram.messenger.config.IntegerPref
import com.exteragram.messenger.config.StringPref

/** Локальное оформление своего профиля. Сервер не участвует. */
var lazerProfileFrameEnabled by BooleanPref(false)
var lazerProfileFrameStyle by IntegerPref(0)
var lazerProfileFrameWidth by IntegerPref(3)
var lazerProfileGlow by BooleanPref(false)
var lazerProfileRegDate by StringPref("")
var lazerProfileId by StringPref("")
var lazerProfileBio by StringPref("")

val lazerFrameNames = arrayOf("Красный неон", "Синий", "Золото", "Градиент")

fun lazerProfileInfo(): String = if (!lazerVisuals) "" else listOf(
    lazerProfileRegDate.let { if (it.isEmpty()) "" else "В LAZERGRAM с $it" },
    lazerProfileId.let { if (it.isEmpty()) "" else "LAZERGRAM ID: $it" },
    lazerProfileBio
    , if (lazerProfileMusicEnabled && lazerProfileMusicName.isNotEmpty()) "♫ играет: $lazerProfileMusicName" else ""
).filter { it.isNotEmpty() }.joinToString("\n")

fun resetLazerProfile() {
    lazerProfileFrameEnabled = false
    lazerProfileFrameStyle = 0
    lazerProfileFrameWidth = 3
    lazerProfileGlow = false
    lazerProfileRegDate = ""
    lazerProfileId = ""
    lazerProfileBio = ""
}
