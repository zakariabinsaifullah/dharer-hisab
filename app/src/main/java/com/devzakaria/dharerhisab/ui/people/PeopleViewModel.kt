package com.devzakaria.dharerhisab.ui.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.dharerhisab.domain.ledger.BalanceCalculator
import com.devzakaria.dharerhisab.domain.ledger.CurrencyTotals
import com.devzakaria.dharerhisab.domain.model.Person
import com.devzakaria.dharerhisab.domain.repository.LedgerRepository
import com.devzakaria.dharerhisab.domain.repository.PersonRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class PersonRow(val person: Person, val totals: List<CurrencyTotals>)

data class PeopleUiState(
    val loading: Boolean = true,
    val query: String = "",
    val showArchived: Boolean = false,
    val rows: List<PersonRow> = emptyList(),
    /** True when the list is empty only because of the search text. */
    val noMatches: Boolean = false,
)

@HiltViewModel
class PeopleViewModel @Inject constructor(
    people: PersonRepository,
    ledger: LedgerRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val showArchived = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    // The flag travels with the list it produced, so the screen never shows one with the other's data.
    private val visiblePeople = showArchived.flatMapLatest { archived ->
        people.observePeople(includeArchived = archived).map { list -> archived to list.filter { it.isArchived == archived } }
    }

    val uiState: StateFlow<PeopleUiState> =
        combine(visiblePeople, ledger.observeDebtSummaries(), query) { (archived, list), summaries, q ->
            val byPerson = summaries.groupBy { it.debt.personId }
            val needle = q.trim()
            val matching = if (needle.isEmpty()) list else list.filter { it.name.contains(needle, ignoreCase = true) }
            PeopleUiState(
                loading = false,
                query = q,
                showArchived = archived,
                rows = matching.map { PersonRow(it, BalanceCalculator.totals(byPerson[it.id].orEmpty())) },
                noMatches = matching.isEmpty() && list.isNotEmpty(),
            )
        }
        // Totals, filters and grouping over every record: keep them off the main thread.
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PeopleUiState())

    fun setQuery(value: String) {
        query.value = value
    }

    fun setShowArchived(value: Boolean) {
        showArchived.value = value
    }
}
