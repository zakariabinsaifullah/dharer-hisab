package com.devzakaria.dharerhisab.data.settings

import com.devzakaria.dharerhisab.domain.money.GroupingStyle
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDefaultCurrency(currencyCode: String)
    suspend fun setRemindersEnabled(enabled: Boolean)
    suspend fun setReminderMinuteOfDay(minute: Int)
    suspend fun setLanguageTag(tag: String)
    suspend fun setDigits(digits: DigitPreference)
    suspend fun setGrouping(grouping: GroupingStyle)
    suspend fun setOnboardingDone(done: Boolean)
}
