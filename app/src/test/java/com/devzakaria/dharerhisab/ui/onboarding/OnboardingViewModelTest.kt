package com.devzakaria.dharerhisab.ui.onboarding

import com.devzakaria.dharerhisab.data.locale.AppLanguage
import com.devzakaria.dharerhisab.testing.FakeLanguageManager
import com.devzakaria.dharerhisab.testing.FakeSettingsRepository
import com.devzakaria.dharerhisab.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class OnboardingViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val language = FakeLanguageManager()
    private val viewModel by lazy { OnboardingViewModel(settings, language) }

    @Test
    fun `choices are saved and finishing hides the welcome for good`() = runTest {
        viewModel.setLanguage(AppLanguage.BANGLA)
        viewModel.setCurrency("USD")
        assertThat(settings.settings.first().onboardingDone).isFalse()
        viewModel.finish()

        val saved = settings.settings.first()
        assertThat(language.language).isEqualTo(AppLanguage.BANGLA)
        assertThat(saved.languageTag).isEqualTo("bn")
        assertThat(saved.defaultCurrency).isEqualTo("USD")
        assertThat(saved.onboardingDone).isTrue()
    }
}
