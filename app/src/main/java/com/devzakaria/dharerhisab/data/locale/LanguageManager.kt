package com.devzakaria.dharerhisab.data.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import javax.inject.Inject

/** The UI languages the app offers. [tag] is a BCP 47 language tag; empty means "follow the phone". */
enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    BANGLA("bn"),
    ;

    companion object {
        fun fromTags(tags: String): AppLanguage {
            val primary = tags.substringBefore(',').substringBefore('-').lowercase()
            return entries.firstOrNull { it.tag.isNotEmpty() && it.tag == primary } ?: SYSTEM
        }
    }
}

/**
 * Reads and changes the app's UI language. Changing it only recreates the screen;
 * stored records are never touched.
 */
interface LanguageManager {
    fun current(): AppLanguage
    fun set(language: AppLanguage)
}

class AppCompatLanguageManager @Inject constructor() : LanguageManager {

    override fun current(): AppLanguage =
        AppLanguage.fromTags(AppCompatDelegate.getApplicationLocales().toLanguageTags())

    override fun set(language: AppLanguage) {
        val locales = if (language == AppLanguage.SYSTEM) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(language.tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
