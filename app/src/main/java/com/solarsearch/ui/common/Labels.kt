package com.solarsearch.ui.common

import android.content.Context
import androidx.annotation.StringRes
import com.solarsearch.R
import com.solarsearch.core.astro.Body
import com.solarsearch.core.astro.LunarPhaseKind
import com.solarsearch.core.astro.LunarSpecial
import com.solarsearch.core.astro.MoonPhase
import com.solarsearch.core.weather.FogKind

/* Libellés traduits des énumérations du module core (qui reste sans ressources Android). */

@get:StringRes
val MoonPhase.res: Int
    get() = when (this) {
        MoonPhase.NEW -> R.string.phase_new
        MoonPhase.WAXING_CRESCENT -> R.string.phase_waxing_crescent
        MoonPhase.FIRST_QUARTER -> R.string.phase_first_quarter
        MoonPhase.WAXING_GIBBOUS -> R.string.phase_waxing_gibbous
        MoonPhase.FULL -> R.string.phase_full
        MoonPhase.WANING_GIBBOUS -> R.string.phase_waning_gibbous
        MoonPhase.LAST_QUARTER -> R.string.phase_last_quarter
        MoonPhase.WANING_CRESCENT -> R.string.phase_waning_crescent
    }

@get:StringRes
val LunarPhaseKind.res: Int get() = phase.res

@get:StringRes
val LunarSpecial.res: Int
    get() = when (this) {
        LunarSpecial.BLOOD_MOON -> R.string.special_blood
        LunarSpecial.PARTIAL_ECLIPSE -> R.string.special_partial
        LunarSpecial.PENUMBRAL_ECLIPSE -> R.string.special_penumbral
        LunarSpecial.SUPERMOON -> R.string.special_super
        LunarSpecial.BLUE_MOON -> R.string.special_blue
        LunarSpecial.MICROMOON -> R.string.special_micro
    }

@get:StringRes
val FogKind.res: Int
    get() = when (this) {
        FogKind.FOG -> R.string.fog_kind_fog
        FogKind.SEA_OF_CLOUDS -> R.string.fog_kind_sea
    }

@get:StringRes
val Body.res: Int
    get() = when (this) {
        Body.SUN -> R.string.body_sun
        Body.MOON -> R.string.body_moon
    }

/** Libellé d'un code temps présent OMM (Open-Meteo), null si inconnu. */
@StringRes
fun weatherRes(code: Int): Int? = when (code) {
    0 -> R.string.wx_clear
    1 -> R.string.wx_mainly_clear
    2 -> R.string.wx_partly
    3 -> R.string.wx_overcast
    45 -> R.string.wx_fog
    48 -> R.string.wx_rime_fog
    51, 53, 55 -> R.string.wx_drizzle
    56, 57 -> R.string.wx_freezing_drizzle
    61 -> R.string.wx_light_rain
    63 -> R.string.wx_rain
    65 -> R.string.wx_heavy_rain
    66, 67 -> R.string.wx_freezing_rain
    71, 73, 75 -> R.string.wx_snow
    77 -> R.string.wx_snow_grains
    80, 81, 82 -> R.string.wx_showers
    85, 86 -> R.string.wx_snow_showers
    95 -> R.string.wx_storm
    96, 99 -> R.string.wx_storm_hail
    else -> null
}

/** Libellé du temps prévu, « — » pour un code inconnu. */
fun Context.weatherText(code: Int): String = weatherRes(code)?.let(::getString) ?: "—"
