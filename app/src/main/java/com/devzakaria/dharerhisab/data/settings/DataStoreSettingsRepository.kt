package com.devzakaria.dharerhisab.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.devzakaria.dharerhisab.domain.money.GroupingStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<UserSettings> = dataStore.data
        .catch { error ->
            // A damaged preferences file must never crash the app; fall back to defaults.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            UserSettings(
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
                    ?: ThemeMode.SYSTEM,
                defaultCurrency = prefs[Keys.DEFAULT_CURRENCY] ?: UserSettings.DEFAULT_CURRENCY,
                remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
                reminderMinuteOfDay = (prefs[Keys.REMINDER_MINUTE] ?: UserSettings.DEFAULT_REMINDER_MINUTE).coerceIn(0, 24 * 60 - 1),
                languageTag = prefs[Keys.LANGUAGE_TAG].orEmpty(),
                digits = prefs[Keys.DIGITS]?.let { v -> DigitPreference.entries.firstOrNull { it.name == v } } ?: DigitPreference.AUTO,
                grouping = prefs[Keys.GROUPING]?.let { v -> GroupingStyle.entries.firstOrNull { it.name == v } } ?: GroupingStyle.LAKH,
                onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
            )
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setDefaultCurrency(currencyCode: String) {
        dataStore.edit { it[Keys.DEFAULT_CURRENCY] = currencyCode }
    }

    override suspend fun setRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    override suspend fun setReminderMinuteOfDay(minute: Int) {
        dataStore.edit { it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 24 * 60 - 1) }
    }

    override suspend fun setLanguageTag(tag: String) {
        dataStore.edit { it[Keys.LANGUAGE_TAG] = tag }
    }

    override suspend fun setDigits(digits: DigitPreference) {
        dataStore.edit { it[Keys.DIGITS] = digits.name }
    }

    override suspend fun setGrouping(grouping: GroupingStyle) {
        dataStore.edit { it[Keys.GROUPING] = grouping.name }
    }

    override suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val DIGITS = stringPreferencesKey("digits")
        val GROUPING = stringPreferencesKey("grouping")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }
}
