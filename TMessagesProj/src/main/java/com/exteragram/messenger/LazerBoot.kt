/*

 LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 Один раз после обновления: включает режим призрака и режим iPhone (пружинные переходы, жидкое стекло, размытая шапка).
 После этого всё можно выключить вручную в настройках LAZERGRAM, повторно само не включится.

*/

package com.exteragram.messenger

import android.os.Build
import org.telegram.messenger.LiteMode

object LazerBoot {
    @JvmStatic
    fun run() {
        if (!LazerGate.isActivated()) {
            LazerGate.restoreOriginalLook()
            return
        }
        if (lazerBootV2) return
        lazerBootV2 = true
        try {
            lazerGhostRead = true
            lazerGhostTyping = true
            lazerGhostOnline = true
            lazerGhostKeepDeleted = true
            if (!lazerIosMode) {
                lazerIosBackup = listOf(
                    transitionAnimation.name,
                    LiteMode.isEnabledSetting(LiteMode.FLAG_LIQUID_GLASS).toString(),
                    LiteMode.isEnabledSetting(LiteMode.FLAG_CHAT_BLUR).toString(),
                    headerBlurStyle.name,
                    glassMessageMenu.toString(),
                    LiteMode.isEnabledSetting(LiteMode.FLAG_CHAT_SCALE).toString()
                ).joinToString("|")
                transitionAnimation = TransitionAnimation.SPRING
                headerBlurStyle = HeaderBlurStyle.PROGRESSIVE
                glassMessageMenu = true
                LiteMode.toggleFlag(LiteMode.FLAG_CHAT_BLUR, true)
                LiteMode.toggleFlag(LiteMode.FLAG_CHAT_SCALE, true)
                if (Build.VERSION.SDK_INT >= 33) LiteMode.toggleFlag(LiteMode.FLAG_LIQUID_GLASS, true)
                lazerIosMode = true
            }
        } catch (e: Throwable) {
        }
    }
}
