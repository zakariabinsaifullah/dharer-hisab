package com.devzakaria.dharerhisab.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.dharerhisab.data.locale.AppLanguage
import com.devzakaria.dharerhisab.data.locale.LanguageManager
import com.devzakaria.dharerhisab.data.settings.SettingsRepository
import com.devzakaria.dharerhisab.data.settings.UserSettings
import com.devzakaria.dharerhisab.domain.ledger.ActivityItem
import com.devzakaria.dharerhisab.domain.ledger.CurrencyOverview
import com.devzakaria.dharerhisab.domain.ledger.MonthTotals
import com.devzakaria.dharerhisab.domain.ledger.Overview
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.repository.LedgerRepository
import com.devzakaria.dharerhisab.domain.repository.ReminderRepository
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class HomeUiState(
    val loading: Boolean = true,
    val hasRecords: Boolean = false,
    val today: LocalDate = LocalDate.MIN,
    val defaultCurrency: String = UserSettings.DEFAULT_CURRENCY,
    /** One per currency that has records, default currency first. Currencies are never combined. */
    val overviews: List<CurrencyOverview> = emptyList(),
    /** Overdue or due within 7 days, earliest first. */
    val dueItems: List<DebtSummary> = emptyList(),
    val recent: List<ActivityItem> = emptyList(),
    /** Last 5 months for the first currency, or empty when nothing was recorded in them. */
    val monthly: List<MonthTotals> = emptyList(),
    val monthlyCurrency: String? = null,
    /** Some record has a reminder and reminders are on, so blocked notifications deserve a banner. */
    val wantsReminders: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    ledger: LedgerRepository,
    private val settingsRepository: SettingsRepository,
    reminders: ReminderRepository,
    private val languageManager: LanguageManager,
    private val time: TimeProvider,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        ledger.observeDebtSummaries(),
        ledger.observeRecentRepayments(RECENT_COUNT),
        settingsRepository.settings,
        reminders.observeReminderCount(),
    ) { summaries, repayments, prefs, reminderCount ->
        val today = time.today()
        val overviews = Overview.byCurrency(summaries, preferredCurrency = prefs.defaultCurrency)
        val chartCurrency = overviews.firstOrNull()?.currency
        val monthly = chartCurrency
            ?.let { Overview.monthly(summaries, it, YearMonth.from(today)) }
            ?.takeIf { months -> months.any { it.lentMinor > 0 || it.borrowedMinor > 0 } }
            .orEmpty()
        HomeUiState(
            loading = false,
            hasRecords = summaries.isNotEmpty(),
            today = today,
            defaultCurrency = prefs.defaultCurrency,
            overviews = overviews,
            dueItems = Overview.dueItems(summaries, today).take(DUE_COUNT),
            recent = Overview.recentActivity(summaries, repayments, RECENT_COUNT),
            monthly = monthly,
            monthlyCurrency = chartCurrency.takeIf { monthly.isNotEmpty() },
            wantsReminders = prefs.remindersEnabled && reminderCount > 0,
        )
    }
        // Totals, filters and grouping over every record: keep them off the main thread.
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun setLanguage(language: AppLanguage) {
        languageManager.set(language)
        viewModelScope.launch { settingsRepository.setLanguageTag(language.tag) }
    }

    private companion object {
        const val RECENT_COUNT = 5
        const val DUE_COUNT = 3
    }
}
