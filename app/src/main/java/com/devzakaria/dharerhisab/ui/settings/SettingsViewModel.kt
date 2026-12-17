package com.devzakaria.dharerhisab.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.dharerhisab.data.locale.AppLanguage
import com.devzakaria.dharerhisab.data.locale.LanguageManager
import com.devzakaria.dharerhisab.data.settings.SettingsRepository
import com.devzakaria.dharerhisab.data.settings.DigitPreference
import com.devzakaria.dharerhisab.data.settings.ThemeMode
import com.devzakaria.dharerhisab.domain.money.GroupingStyle
import com.devzakaria.dharerhisab.data.settings.UserSettings
import com.devzakaria.dharerhisab.reminders.ReminderSchedule
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val remindersEnabled: Boolean = true,
    val reminderMinuteOfDay: Int = UserSettings.DEFAULT_REMINDER_MINUTE,
    val defaultCurrency: String = UserSettings.DEFAULT_CURRENCY,
    val digits: DigitPreference = DigitPreference.AUTO,
    val grouping: GroupingStyle = GroupingStyle.LAKH,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val languageManager: LanguageManager,
    private val reminderSchedule: ReminderSchedule,
) : ViewModel() {

    private val language = MutableStateFlow(languageManager.current())

    val uiState: StateFlow<SettingsUiState> =
        combine(settingsRepository.settings, language) { settings, language ->
            SettingsUiState(
                language = language,
                themeMode = settings.themeMode,
                remindersEnabled = settings.remindersEnabled,
                reminderMinuteOfDay = settings.reminderMinuteOfDay,
                defaultCurrency = settings.defaultCurrency,
                digits = settings.digits,
                grouping = settings.grouping,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(language = language.value),
        )

    fun setLanguage(newLanguage: AppLanguage) {
        if (newLanguage == language.value) return
        language.value = newLanguage
        languageManager.set(newLanguage)
        viewModelScope.launch { settingsRepository.setLanguageTag(newLanguage.tag) }
    }

    fun setDefaultCurrency(code: String) {
        viewModelScope.launch { settingsRepository.setDefaultCurrency(code) }
    }

    fun setDigits(digits: DigitPreference) {
        viewModelScope.launch { settingsRepository.setDigits(digits) }
    }

    fun setGrouping(grouping: GroupingStyle) {
        viewModelScope.launch { settingsRepository.setGrouping(grouping) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setRemindersEnabled(enabled) }
    }

    fun setReminderTime(minuteOfDay: Int) {
        viewModelScope.launch {
            settingsRepository.setReminderMinuteOfDay(minuteOfDay)
            reminderSchedule.reschedule(minuteOfDay)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }
}
