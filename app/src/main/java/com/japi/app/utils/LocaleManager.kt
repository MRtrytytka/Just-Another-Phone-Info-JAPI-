package com.japi.app.utils

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object LocaleManager {
    /** @param tag "en", "pl" or an empty string for the system default. */
    fun setLanguage(tag: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }

    fun currentTag(): String = AppCompatDelegate.getApplicationLocales().toLanguageTags()
}
