@file:JvmName("LazerGlass")

package com.exteragram.messenger

import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.os.Build
import android.view.Window
import android.view.WindowManager
import com.exteragram.messenger.config.IntegerPref
import org.telegram.messenger.AndroidUtilities

var lazerIosBlur by IntegerPref(30)
var lazerIosOpacity by IntegerPref(78)
var lazerIosSpeed by IntegerPref(100)

/** Размытие под окнами (Android 12+, если система поддерживает). */
fun applyWindow(window: Window?) {
    if (window == null || !glassOn() || Build.VERSION.SDK_INT < 31) return
    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    val attrs = window.attributes
    attrs.setBlurBehindRadius(AndroidUtilities.dp(lazerIosBlur.toFloat()))
    window.attributes = attrs
}

/** Прозрачность фона шторки; ниже Android 12 остаётся почти непрозрачной. */
fun sheetAlpha(): Int = if (!glassOn()) 255 else 255 * (if (Build.VERSION.SDK_INT >= 31) lazerIosOpacity else 94) / 100

fun stiffness(base: Float): Float = if (glassOn()) base * lazerIosSpeed / 100f else base

/** Блик и светлая обводка стекла поверх панели. На Android < 12 градиент плотнее. */
fun glassOverlay(left: Int, top: Int, right: Int, bottom: Int): Drawable {
    val colors = if (Build.VERSION.SDK_INT >= 31) intArrayOf(0x40FFFFFF, 0x08FFFFFF, 0x18FFFFFF)
    else intArrayOf(0x55FFFFFF, 0x1AFFFFFF, 0x2AFFFFFF)
    val shape = GradientDrawable(GradientDrawable.Orientation.TL_BR, colors)
    shape.cornerRadius = AndroidUtilities.dp(20f).toFloat()
    shape.setStroke(AndroidUtilities.dp(1f), 0x80FFFFFF.toInt())
    return InsetDrawable(shape, left, top, right, bottom)
}

fun glassOn(): Boolean = lazerIosMode && lazerVisuals
