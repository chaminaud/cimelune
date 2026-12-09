package com.solarsearch.ui.common

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Langue de l'application. Par défaut, celle du système ; sinon le choix de l'utilisateur,
 * mémorisé par AndroidX (et par Android 13+, qui l'affiche aussi dans les réglages de l'application).
 */
object AppLanguage {
    /** Étiquette BCP 47 (vide = langue du système) et nom affiché dans sa propre langue. */
    val choices = listOf(
        "fr" to "Français",
        "en-GB" to "English (UK)",
        "en-US" to "English (US)",
        "es" to "Español",
        "de" to "Deutsch",
    )

    /** Étiquette choisie, ou "" quand l'application suit le système. */
    fun current(): String = AppCompatDelegate.getApplicationLocales().toLanguageTags()

    fun set(tag: String) {
        AppCompatDelegate.setApplicationLocales(
            if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
        )
    }
}
