package com.devzakaria.dharerhisab.ui.people

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.CurrencyOverview
import com.devzakaria.dharerhisab.domain.ledger.Overview
import com.devzakaria.dharerhisab.domain.ledger.Outcome
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.Person
import com.devzakaria.dharerhisab.domain.repository.LedgerRepository
import com.devzakaria.dharerhisab.domain.repository.PersonRepository
import com.devzakaria.dharerhisab.ui.format.messageRes
import com.devzakaria.dharerhisab.ui.snackbar.SnackbarManager
import com.devzakaria.dharerhisab.ui.snackbar.SnackbarMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class DirectionFilter { ALL, LENT, BORROWED }

data class PersonDetailUiState(
    val loading: Boolean = true,
    val person: Person? = null,
    val overviews: List<CurrencyOverview> = emptyList(),
    val filter: DirectionFilter = DirectionFilter.ALL,
    val debts: List<DebtSummary> = emptyList(),
    val hasAnyDebts: Boolean = false,
    val today: LocalDate = LocalDate.MIN,
)

sealed interface PersonDetailEvent {
    data object Deleted : PersonDetailEvent
}

@HiltViewModel
class PersonDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val people: PersonRepository,
    ledger: LedgerRepository,
    private val time: TimeProvider,
    private val snackbar: SnackbarManager,
) : ViewModel() {

    val personId: String = checkNotNull(savedStateHandle["personId"])
    private val filter = MutableStateFlow(DirectionFilter.ALL)
    private val events = Channel<PersonDetailEvent>(Channel.BUFFERED)
    val eventFlow: Flow<PersonDetailEvent> = events.receiveAsFlow()

    val uiState: StateFlow<PersonDetailUiState> = combine(
        people.observePerson(personId),
        ledger.observeDebtSummariesForPerson(personId),
        filter,
    ) { person, debts, f ->
        PersonDetailUiState(
            loading = false,
            person = person,
            overviews = Overview.byCurrency(debts),
            filter = f,
            debts = when (f) {
                DirectionFilter.ALL -> debts
                DirectionFilter.LENT -> debts.filter { it.debt.direction == Direction.LENT }
                DirectionFilter.BORROWED -> debts.filter { it.debt.direction == Direction.BORROWED }
            },
            hasAnyDebts = debts.isNotEmpty(),
            today = time.today(),
        )
    }
        // Totals, filters and grouping over every record: keep them off the main thread.
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PersonDetailUiState())

    fun setFilter(value: DirectionFilter) {
        filter.value = value
    }

    fun setArchived(archived: Boolean) {
        viewModelScope.launch {
            if (people.setArchived(personId, archived) is Outcome.Success) {
                snackbar.show(
                    SnackbarMessage(
                        message = if (archived) R.string.person_archived_message else R.string.person_unarchived_message,
                        actionLabel = R.string.action_undo,
                        onAction = { people.setArchived(personId, !archived) },
                    ),
                )
            }
        }
    }

    fun delete() {
        viewModelScope.launch {
            when (val result = people.deletePerson(personId)) {
                is Outcome.Success -> {
                    snackbar.show(SnackbarMessage(R.string.person_deleted_message))
                    events.send(PersonDetailEvent.Deleted)
                }
                is Outcome.Failure -> snackbar.show(SnackbarMessage(result.errors.first().messageRes()))
            }
        }
    }
}
