package com.devzakaria.dharerhisab.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.dharerhisab.domain.ledger.HistoryFilter
import com.devzakaria.dharerhisab.domain.ledger.HistoryKind
import com.devzakaria.dharerhisab.domain.ledger.HistoryMonth
import com.devzakaria.dharerhisab.domain.ledger.HistoryQuery
import com.devzakaria.dharerhisab.domain.ledger.HistoryStatus
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.repository.LedgerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import javax.inject.Inject

data class HistoryUiState(
    val loading: Boolean = true,
    val query: HistoryQuery = HistoryQuery(),
    val months: List<HistoryMonth> = emptyList(),
    /** Currencies that have records; the currency filter shows only when there is more than one. */
    val currencies: List<String> = emptyList(),
    val hasAnyHistory: Boolean = false,
    val today: LocalDate = LocalDate.MIN,
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    ledger: LedgerRepository,
    private val time: TimeProvider,
) : ViewModel() {

    private val query = MutableStateFlow(HistoryQuery())

    val uiState: StateFlow<HistoryUiState> =
        combine(ledger.observeDebtSummaries(), ledger.observeAllRepayments(), query) { summaries, repayments, q ->
            val today = time.today()
            HistoryUiState(
                loading = false,
                query = q,
                months = HistoryFilter.apply(summaries, repayments, q, today),
                currencies = summaries.map { it.debt.amount.currency }.distinct().sorted(),
                hasAnyHistory = summaries.isNotEmpty(),
                today = today,
            )
        }
        // Totals, filters and grouping over every record: keep them off the main thread.
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun setText(text: String) = query.update { it.copy(text = text) }
    fun toggleKind(kind: HistoryKind) = query.update { it.copy(kinds = it.kinds.toggle(kind)) }
    fun toggleStatus(status: HistoryStatus) = query.update { it.copy(statuses = it.statuses.toggle(status)) }
    fun setCurrency(currency: String?) = query.update { it.copy(currency = currency) }
    fun toggleOrder() = query.update { it.copy(newestFirst = !it.newestFirst) }
    fun clearFilters() = query.update { HistoryQuery(newestFirst = it.newestFirst) }

    private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item
}
