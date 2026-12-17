package com.devzakaria.dharerhisab.data.settings

import com.devzakaria.dharerhisab.domain.money.GroupingStyle

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Which digits amounts and dates use. AUTO follows the app language. */
enum class DigitPreference { AUTO, BANGLA, LATIN }

/**
 * App preferences stored in DataStore. The UI language is not stored here:
 * AppCompat stores it (see LanguageManager), so the system per-app language setting stays in sync.
 */
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** ISO 4217 code used to prefill new records. */
    val defaultCurrency: String = DEFAULT_CURRENCY,
    /** Master switch for due-date reminders. */
    val remindersEnabled: Boolean = true,
    /** Time of the daily reminder check, in minutes after midnight (default 9:00). */
    val reminderMinuteOfDay: Int = DEFAULT_REMINDER_MINUTE,
    /**
     * Copy of the chosen UI language ("" = phone language). AppCompat is the source of truth; this copy
     * lets background notifications use the right language on Android 12 and lower.
     */
    val languageTag: String = "",
    val digits: DigitPreference = DigitPreference.AUTO,
    val grouping: GroupingStyle = GroupingStyle.LAKH,
    /** The first-run welcome screens have been completed. */
    val onboardingDone: Boolean = false,
) {
    companion object {
        const val DEFAULT_CURRENCY = "BDT"
        const val DEFAULT_REMINDER_MINUTE = 9 * 60
    }
}
