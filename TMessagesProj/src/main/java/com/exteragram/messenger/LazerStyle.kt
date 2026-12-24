@file:JvmName("LazerStyle")

package com.exteragram.messenger

import com.exteragram.messenger.config.BooleanPref
import com.exteragram.messenger.preferences.LazergramPreferencesActivity

var lazerVisuals by BooleanPref(true)
var lazerBrand by BooleanPref(true)

val lazerPresetNames = arrayOf("LAZER Glass", "iOS 18", "Minimal", "TON Dark", "Night Neon")

private fun setIos(on: Boolean) {
    if (on && lazerIosBackup.isEmpty()) LazergramPreferencesActivity.applyIosMode(true)
    if (!on && lazerIosMode) LazergramPreferencesActivity.applyIosMode(false)
    lazerIosMode = on
}

fun setLazerVisualsEnabled(on: Boolean) {
    lazerVisuals = on
    if (!lazerIosMode) return
    if (!on) LazergramPreferencesActivity.applyIosMode(false)
    else if (lazerIosBackup.isEmpty()) LazergramPreferencesActivity.applyIosMode(true)
}

/** Пресет меняет стекло, анимации iPhone-режима и рамку профиля. */
fun applyLazerPreset(index: Int) {
    lazerVisuals = true
    val minimal = index == 2
    setIos(!minimal)
    lazerIosBlur = intArrayOf(40, 30, 10, 30, 60)[index]
    lazerIosOpacity = intArrayOf(70, 78, 94, 90, 62)[index]
    lazerIosSpeed = intArrayOf(100, 100, 150, 100, 75)[index]
    lazerProfileFrameEnabled = index == 0 || index == 3 || index == 4
    lazerProfileFrameStyle = if (index == 0) 3 else if (index == 3) 1 else 0
    lazerProfileGlow = index == 4
}

/** Сбрасывает только оформление: балансы, покупки и чеки не трогает. */
fun resetLazerVisuals() {
    setIos(false)
    lazerVisuals = true
    lazerBrand = true
    lazerIosBlur = 30
    lazerIosOpacity = 78
    lazerIosSpeed = 100
    resetLazerProfile()
    resetLazerExtra()
}
