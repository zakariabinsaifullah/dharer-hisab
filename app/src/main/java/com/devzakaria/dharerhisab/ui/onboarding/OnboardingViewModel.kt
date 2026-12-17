package com.devzakaria.dharerhisab.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.dharerhisab.data.locale.AppLanguage
import com.devzakaria.dharerhisab.data.locale.LanguageManager
import com.devzakaria.dharerhisab.data.settings.SettingsRepository
import com.devzakaria.dharerhisab.data.settings.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val languageManager: LanguageManager,
) : ViewModel() {

    val currency: StateFlow<String> = settings.settings.map { it.defaultCurrency }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings.DEFAULT_CURRENCY)

    fun currentLanguage(): AppLanguage = languageManager.current()

    fun setLanguage(language: AppLanguage) {
        languageManager.set(language)
        viewModelScope.launch { settings.setLanguageTag(language.tag) }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch { settings.setDefaultCurrency(code) }
    }

    /** Ends the welcome; the app opens on Home and the welcome never shows again. */
    fun finish() {
        viewModelScope.launch { settings.setOnboardingDone(true) }
    }
}
