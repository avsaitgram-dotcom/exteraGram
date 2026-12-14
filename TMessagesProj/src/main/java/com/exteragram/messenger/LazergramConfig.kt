@file:JvmName("LazerConfig")

package com.exteragram.messenger

import com.exteragram.messenger.config.BooleanPref
import com.exteragram.messenger.config.LongPref

var lazerLocalPremium by BooleanPref(false)
var lazerLocalBadge by BooleanPref(true)
var lazerPremiumEffects by BooleanPref(true)
var lazerLocalStarsEnabled by BooleanPref(false)
var lazerLocalStars by LongPref(0L)
var lazerLocalTonEnabled by BooleanPref(false)
var lazerLocalTonNano by LongPref(0L)
