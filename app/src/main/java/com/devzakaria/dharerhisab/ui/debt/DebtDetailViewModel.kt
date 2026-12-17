package com.devzakaria.dharerhisab.ui.debt

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.Outcome
import com.devzakaria.dharerhisab.domain.ledger.ReminderSettings
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.model.DebtDetail
import com.devzakaria.dharerhisab.domain.repository.LedgerRepository
import com.devzakaria.dharerhisab.domain.repository.ReminderRepository
import com.devzakaria.dharerhisab.ui.format.messageRes
import com.devzakaria.dharerhisab.ui.snackbar.SnackbarManager
import com.devzakaria.dharerhisab.ui.snackbar.SnackbarMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DebtDetailUiState(
    val loading: Boolean = true,
    val detail: DebtDetail? = null,
    val reminder: ReminderSettings? = null,
    val today: LocalDate = LocalDate.MIN,
)

sealed interface DebtDetailEvent {
    data object Deleted : DebtDetailEvent
}

@HiltViewModel
class DebtDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val ledger: LedgerRepository,
    private val reminders: ReminderRepository,
    private val time: TimeProvider,
    private val snackbar: SnackbarManager,
) : ViewModel() {

    val debtId: String = checkNotNull(savedStateHandle["debtId"])
    private val events = Channel<DebtDetailEvent>(Channel.BUFFERED)
    val eventFlow: Flow<DebtDetailEvent> = events.receiveAsFlow()

    val uiState: StateFlow<DebtDetailUiState> =
        combine(ledger.observeDebtDetail(debtId), reminders.observeReminder(debtId)) { detail, reminder ->
            DebtDetailUiState(loading = false, detail = detail, reminder = reminder, today = time.today())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DebtDetailUiState())

    fun setReminder(settings: ReminderSettings?) {
        viewModelScope.launch { reminders.setReminder(debtId, settings) }
    }

    fun deleteDebt() {
        viewModelScope.launch {
            when (val result = ledger.deleteDebt(debtId)) {
                is Outcome.Success -> {
                    snackbar.show(
                        SnackbarMessage(R.string.debt_deleted_message, R.string.action_undo) { ledger.restoreDebt(debtId) },
                    )
                    events.send(DebtDetailEvent.Deleted)
                }
                is Outcome.Failure -> snackbar.show(SnackbarMessage(result.errors.first().messageRes()))
            }
        }
    }

    fun deleteRepayment(repaymentId: String) {
        viewModelScope.launch {
            when (val result = ledger.deleteRepayment(repaymentId)) {
                is Outcome.Success -> snackbar.show(
                    SnackbarMessage(R.string.repayment_deleted_message, R.string.action_undo) {
                        val restored = ledger.restoreRepayment(repaymentId)
                        if (restored is Outcome.Failure) snackbar.show(SnackbarMessage(R.string.repayment_restore_failed))
                    },
                )
                is Outcome.Failure -> snackbar.show(SnackbarMessage(result.errors.first().messageRes()))
            }
        }
    }

    fun setArchived(archived: Boolean) {
        viewModelScope.launch {
            val result = ledger.setDebtArchived(debtId, archived)
            snackbar.show(
                when (result) {
                    is Outcome.Success -> SnackbarMessage(if (archived) R.string.debt_archived_message else R.string.debt_unarchived_message)
                    is Outcome.Failure -> SnackbarMessage(result.errors.first().messageRes())
                },
            )
        }
    }
}
