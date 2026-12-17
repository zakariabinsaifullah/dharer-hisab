package com.devzakaria.dharerhisab.testing

import com.devzakaria.dharerhisab.data.locale.AppLanguage
import com.devzakaria.dharerhisab.data.locale.LanguageManager
import com.devzakaria.dharerhisab.data.settings.SettingsRepository
import com.devzakaria.dharerhisab.data.settings.ThemeMode
import com.devzakaria.dharerhisab.data.settings.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeSettingsRepository(initial: UserSettings = UserSettings()) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: Flow<UserSettings> = state

    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }
    override suspend fun setDefaultCurrency(currencyCode: String) =
        state.update { it.copy(defaultCurrency = currencyCode) }
    override suspend fun setRemindersEnabled(enabled: Boolean) = state.update { it.copy(remindersEnabled = enabled) }
    override suspend fun setReminderMinuteOfDay(minute: Int) = state.update { it.copy(reminderMinuteOfDay = minute) }
    override suspend fun setLanguageTag(tag: String) = state.update { it.copy(languageTag = tag) }
    override suspend fun setDigits(digits: com.devzakaria.dharerhisab.data.settings.DigitPreference) = state.update { it.copy(digits = digits) }
    override suspend fun setGrouping(grouping: com.devzakaria.dharerhisab.domain.money.GroupingStyle) = state.update { it.copy(grouping = grouping) }
    override suspend fun setOnboardingDone(done: Boolean) = state.update { it.copy(onboardingDone = done) }
}

class FakeLanguageManager(var language: AppLanguage = AppLanguage.SYSTEM) : LanguageManager {
    val setCalls = mutableListOf<AppLanguage>()
    override fun current(): AppLanguage = language
    override fun set(language: AppLanguage) {
        setCalls += language
        this.language = language
    }
}

class FakeReminderSchedule : com.devzakaria.dharerhisab.reminders.ReminderSchedule {
    val scheduled = mutableListOf<Int>()
    override fun reschedule(minuteOfDay: Int) {
        scheduled += minuteOfDay
    }
}
