package com.devzakaria.dharerhisab.ui.repayment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.Field
import com.devzakaria.dharerhisab.domain.ledger.Outcome
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.domain.model.RepaymentDraft
import com.devzakaria.dharerhisab.domain.model.RepaymentMethod
import com.devzakaria.dharerhisab.domain.money.AmountInput
import com.devzakaria.dharerhisab.domain.money.MoneyFormatter
import com.devzakaria.dharerhisab.domain.money.MoneyParser
import com.devzakaria.dharerhisab.domain.repository.LedgerRepository
import com.devzakaria.dharerhisab.ui.format.FormErrors
import com.devzakaria.dharerhisab.ui.format.messageRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class RepaymentUiState(
    val isEdit: Boolean = false,
    val loading: Boolean = true,
    val summary: DebtSummary? = null,
    /** Remaining balance before this repayment (for an edit, excluding this repayment's old amount). */
    val availableMinor: Long = 0,
    val today: LocalDate = LocalDate.MIN,
    val amountText: String = "",
    val date: LocalDate = LocalDate.MIN,
    val method: RepaymentMethod? = null,
    val note: String = "",
    val errors: FormErrors = FormErrors(),
    val saving: Boolean = false,
) {
    val currency: String get() = summary?.debt?.amount?.currency.orEmpty()

    /** Live preview of the balance after saving, or null while the amount is not valid. */
    val remainingAfter: Money?
        get() {
            val parsed = MoneyParser.parse(amountText, currency.ifEmpty { return null }) as? AmountInput.Valid ?: return null
            val after = availableMinor - parsed.minor
            return if (after < 0) null else Money(after, currency)
        }
}

sealed interface RepaymentEvent {
    data object Saved : RepaymentEvent
}

@HiltViewModel
class RepaymentViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val ledger: LedgerRepository,
    private val time: TimeProvider,
) : ViewModel() {

    private val debtId: String = checkNotNull(savedStateHandle["debtId"])
    private val repaymentId: String? = savedStateHandle["repaymentId"]
    private val payFull: Boolean = savedStateHandle["payFull"] ?: false

    private val state = MutableStateFlow(RepaymentUiState(isEdit = repaymentId != null))
    val uiState: StateFlow<RepaymentUiState> = state.asStateFlow()
    private val events = Channel<RepaymentEvent>(Channel.BUFFERED)
    val eventFlow: Flow<RepaymentEvent> = events.receiveAsFlow()

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val today = time.today()
        val detail = ledger.observeDebtDetail(debtId).first()
        if (detail == null) {
            state.update { it.copy(loading = false, today = today, errors = FormErrors(general = R.string.error_debt_not_found)) }
            return
        }
        val existing = repaymentId?.let { id -> detail.repayments.firstOrNull { it.id == id } }
        val available = detail.summary.remainingMinor + (existing?.amountMinor ?: 0L)
        val currency = detail.summary.debt.amount.currency
        state.update {
            it.copy(
                loading = false,
                summary = detail.summary,
                availableMinor = available,
                today = today,
                amountText = when {
                    existing != null -> MoneyFormatter.plain(Money(existing.amountMinor, currency))
                    payFull -> MoneyFormatter.plain(Money(available, currency))
                    else -> ""
                },
                date = existing?.date ?: today,
                method = existing?.method,
                note = existing?.note.orEmpty(),
                errors = if (repaymentId != null && existing == null) FormErrors(general = R.string.error_repayment_not_found) else FormErrors(),
            )
        }
    }

    private fun edit(block: (RepaymentUiState) -> RepaymentUiState) = state.update { block(it).copy(errors = FormErrors()) }

    fun setAmount(value: String) = edit { it.copy(amountText = value) }
    fun fillRemaining() = edit { it.copy(amountText = MoneyFormatter.plain(Money(it.availableMinor, it.currency))) }
    fun setDate(value: LocalDate) = edit { it.copy(date = value) }
    fun setMethod(value: RepaymentMethod?) = edit { it.copy(method = if (it.method == value) null else value) }
    fun setNote(value: String) = edit { it.copy(note = value) }

    fun save() {
        val form = state.value
        if (form.saving || form.loading || form.summary == null) return
        val amount = MoneyParser.parse(form.amountText, form.currency)
        if (amount is AmountInput.Invalid) {
            state.update { it.copy(errors = FormErrors(mapOf(Field.AMOUNT to amount.reason.messageRes(Field.AMOUNT)))) }
            return
        }
        state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val draft = RepaymentDraft(debtId, (amount as AmountInput.Valid).minor, form.date, form.method, form.note)
            val result = if (repaymentId == null) {
                when (val added = ledger.addRepayment(draft)) {
                    is Outcome.Success -> Outcome.Success(Unit)
                    is Outcome.Failure -> added
                }
            } else {
                ledger.updateRepayment(repaymentId, draft)
            }
            when (result) {
                is Outcome.Success -> events.send(RepaymentEvent.Saved)
                is Outcome.Failure -> state.update { it.copy(saving = false, errors = FormErrors.from(result.errors)) }
            }
        }
    }
}
