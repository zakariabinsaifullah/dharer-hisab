package com.devzakaria.dharerhisab.ui.settings

import app.cash.turbine.test
import com.devzakaria.dharerhisab.data.locale.AppLanguage
import com.devzakaria.dharerhisab.data.settings.ThemeMode
import com.devzakaria.dharerhisab.data.settings.UserSettings
import com.devzakaria.dharerhisab.testing.FakeLanguageManager
import com.devzakaria.dharerhisab.testing.FakeReminderSchedule
import com.devzakaria.dharerhisab.testing.FakeSettingsRepository
import com.devzakaria.dharerhisab.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settingsRepository = FakeSettingsRepository(UserSettings(themeMode = ThemeMode.DARK))
    private val languageManager = FakeLanguageManager(AppLanguage.BANGLA)
    private val schedule = FakeReminderSchedule()

    // Created lazily so it is built after MainDispatcherRule has replaced Dispatchers.Main.
    private val viewModel by lazy { SettingsViewModel(settingsRepository, languageManager, schedule) }

    @Test
    fun `state reflects stored theme and current language`() = runTest {
        viewModel.uiState.test {
            assertThat(expectMostRecentItem())
                .isEqualTo(SettingsUiState(language = AppLanguage.BANGLA, themeMode = ThemeMode.DARK))
        }
    }

    @Test
    fun `changing the theme saves it`() = runTest {
        viewModel.uiState.test {
            viewModel.setThemeMode(ThemeMode.LIGHT)
            assertThat(expectMostRecentItem().themeMode).isEqualTo(ThemeMode.LIGHT)
        }
    }

    @Test
    fun `changing the language applies it once and updates state`() = runTest {
        viewModel.uiState.test {
            viewModel.setLanguage(AppLanguage.ENGLISH)
            viewModel.setLanguage(AppLanguage.ENGLISH)
            assertThat(expectMostRecentItem().language).isEqualTo(AppLanguage.ENGLISH)
        }
        assertThat(languageManager.setCalls).containsExactly(AppLanguage.ENGLISH)
        // A copy is stored for notifications built in the background.
        assertThat(settingsRepository.settings.first().languageTag).isEqualTo("en")
    }

    @Test
    fun `currency and number format are saved`() = runTest {
        viewModel.uiState.test {
            viewModel.setDefaultCurrency("SAR")
            viewModel.setDigits(com.devzakaria.dharerhisab.data.settings.DigitPreference.LATIN)
            viewModel.setGrouping(com.devzakaria.dharerhisab.domain.money.GroupingStyle.INTERNATIONAL)
            val state = expectMostRecentItem()
            assertThat(state.defaultCurrency).isEqualTo("SAR")
            assertThat(state.digits).isEqualTo(com.devzakaria.dharerhisab.data.settings.DigitPreference.LATIN)
            assertThat(state.grouping).isEqualTo(com.devzakaria.dharerhisab.domain.money.GroupingStyle.INTERNATIONAL)
        }
    }

    @Test
    fun `reminder switch and time are saved, and the daily check moves with the time`() = runTest {
        viewModel.uiState.test {
            viewModel.setRemindersEnabled(false)
            viewModel.setReminderTime(20 * 60 + 30)
            val state = expectMostRecentItem()
            assertThat(state.remindersEnabled).isFalse()
            assertThat(state.reminderMinuteOfDay).isEqualTo(20 * 60 + 30)
        }
        assertThat(schedule.scheduled).containsExactly(20 * 60 + 30)
    }
}
