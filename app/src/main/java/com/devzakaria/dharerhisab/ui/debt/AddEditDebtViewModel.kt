package com.devzakaria.dharerhisab.ui.debt

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.data.settings.SettingsRepository
import com.devzakaria.dharerhisab.domain.ledger.DebtValidator
import com.devzakaria.dharerhisab.domain.ledger.Field
import com.devzakaria.dharerhisab.domain.ledger.PersonValidator
import com.devzakaria.dharerhisab.domain.ledger.LedgerError
import com.devzakaria.dharerhisab.domain.ledger.Outcome
import com.devzakaria.dharerhisab.domain.ledger.ReminderSettings
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.model.Category
import com.devzakaria.dharerhisab.domain.model.DebtDraft
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.Person
import com.devzakaria.dharerhisab.domain.model.PersonDraft
import com.devzakaria.dharerhisab.domain.money.AmountInput
import com.devzakaria.dharerhisab.domain.money.MoneyFormatter
import com.devzakaria.dharerhisab.domain.money.MoneyParser
import com.devzakaria.dharerhisab.domain.repository.LedgerRepository
import com.devzakaria.dharerhisab.domain.repository.PersonRepository
import com.devzakaria.dharerhisab.domain.repository.ReminderRepository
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

data class DebtFormUiState(
    val isEdit: Boolean = false,
    val loading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val direction: Direction = Direction.LENT,
    /** Set when an existing person is chosen. When null, [personQuery] is saved as a new person. */
    val personId: String? = null,
    val personQuery: String = "",
    /** Optional phone number, saved only when a new person is created with this record. */
    val personPhone: String = "",
    val people: List<Person> = emptyList(),
    val amountText: String = "",
    val currency: String = "BDT",
    val transactionDate: LocalDate = LocalDate.MIN,
    val dueDate: LocalDate? = null,
    val category: Category? = null,
    val description: String = "",
    val notes: String = "",
    val showMore: Boolean = false,
    /** New records with a due date get reminders unless this is turned off. */
    val remind: Boolean = true,
    /** Currency and direction cannot change once a repayment exists. */
    val lockedByRepayments: Boolean = false,
    val errors: FormErrors = FormErrors(),
    val saving: Boolean = false,
) {
    /** A typed name that matches no existing person: saving will add them. */
    val willAddNewPerson: Boolean
        get() = personId == null && personQuery.isNotBlank() &&
            people.none { it.name.equals(personQuery.trim(), ignoreCase = true) }
}

sealed interface DebtFormEvent {
    /** [askNotificationPermission]: a reminder was just set, so ask for notifications now. */
    data class Saved(val debtId: String, val wasNew: Boolean, val askNotificationPermission: Boolean = false) : DebtFormEvent
}

@HiltViewModel
class AddEditDebtViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val ledger: LedgerRepository,
    private val people: PersonRepository,
    private val reminders: ReminderRepository,
    private val settings: SettingsRepository,
    private val time: TimeProvider,
) : ViewModel() {

    private val debtId: String? = savedStateHandle["debtId"]
    private val presetPersonId: String? = savedStateHandle["personId"]

    private val state = MutableStateFlow(DebtFormUiState(isEdit = debtId != null))
    val uiState: StateFlow<DebtFormUiState> = state.asStateFlow()
    private val events = Channel<DebtFormEvent>(Channel.BUFFERED)
    val eventFlow: Flow<DebtFormEvent> = events.receiveAsFlow()

    init {
        viewModelScope.launch { load() }
        viewModelScope.launch {
            people.observePeople().collect { list -> state.update { it.copy(people = list) } }
        }
    }

    private suspend fun load() {
        val today = time.today()
        if (debtId != null) {
            val detail = ledger.observeDebtDetail(debtId).first()
            if (detail == null) {
                state.update { it.copy(loading = false, today = today, errors = FormErrors(general = R.string.error_debt_not_found)) }
                return
            }
            val debt = detail.summary.debt
            state.update {
                it.copy(
                    loading = false,
                    today = today,
                    direction = debt.direction,
                    personId = debt.personId,
                    personQuery = detail.summary.personName,
                    amountText = MoneyFormatter.plain(debt.amount),
                    currency = debt.amount.currency,
                    transactionDate = debt.transactionDate,
                    dueDate = debt.dueDate,
                    category = debt.category,
                    description = debt.description.orEmpty(),
                    notes = debt.notes.orEmpty(),
                    showMore = debt.dueDate != null || debt.category != null || debt.description != null || debt.notes != null,
                    lockedByRepayments = detail.repayments.isNotEmpty(),
                )
            }
        } else {
            val preset = presetPersonId?.let { people.observePerson(it).first() }
            val defaultCurrency = settings.settings.first().defaultCurrency
            state.update {
                it.copy(
                    loading = false,
                    today = today,
                    personId = preset?.id,
                    personQuery = preset?.name.orEmpty(),
                    currency = defaultCurrency,
                    transactionDate = today,
                )
            }
        }
    }

    private fun edit(block: (DebtFormUiState) -> DebtFormUiState) = state.update { block(it).copy(errors = FormErrors()) }

    fun setDirection(value: Direction) = edit { it.copy(direction = value) }
    fun setPersonQuery(value: String) = edit { it.copy(personQuery = value, personId = null) }
    fun selectPerson(person: Person) = edit { it.copy(personId = person.id, personQuery = person.name) }
    fun setPersonPhone(value: String) = edit { it.copy(personPhone = value) }

    /** A contact picked from the phone: reuse the person with that name, or prepare a new one with the number. */
    fun pickContact(name: String, phone: String?) {
        val existing = state.value.people.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
        if (existing != null) selectPerson(existing)
        else edit { it.copy(personId = null, personQuery = name.trim(), personPhone = phone.orEmpty()) }
    }
    fun setAmount(value: String) = edit { it.copy(amountText = value) }
    fun setCurrency(value: String) = edit { it.copy(currency = value) }
    fun setTransactionDate(value: LocalDate) = edit { it.copy(transactionDate = value) }
    fun setDueDate(value: LocalDate?) = edit { it.copy(dueDate = value) }
    fun setDueInDays(days: Long) = edit { it.copy(dueDate = it.transactionDate.plusDays(days)) }
    fun setCategory(value: Category?) = edit { it.copy(category = value) }
    fun setDescription(value: String) = edit { it.copy(description = value) }
    fun setNotes(value: String) = edit { it.copy(notes = value) }
    fun toggleMore() = state.update { it.copy(showMore = !it.showMore) }
    fun setRemind(value: Boolean) = state.update { it.copy(remind = value) }

    fun save() {
        val form = state.value
        if (form.saving || form.loading) return

        // 1. Check everything locally first, so a new person is only created if the record is valid.
        val fieldErrors = mutableMapOf<Field, Int>()
        val amount = MoneyParser.parse(form.amountText, form.currency)
        if (amount is AmountInput.Invalid) fieldErrors[Field.AMOUNT] = amount.reason.messageRes(Field.AMOUNT)
        if (form.personId == null && form.personQuery.isBlank()) {
            fieldErrors[Field.PERSON] = R.string.error_person_required
        }
        // A phone typed for a new person must pass the same rules as on the Edit person screen.
        val newPerson = PersonValidator.normalize(PersonDraft(form.personQuery, phone = form.personPhone.takeIf { form.willAddNewPerson }))
        if (form.willAddNewPerson) {
            PersonValidator.validate(newPerson).filter { it.field == Field.PHONE }.forEach {
                fieldErrors.putIfAbsent(Field.PHONE, it.reason.messageRes(Field.PHONE))
            }
        }
        val draft = DebtDraft(
            personId = form.personId ?: PENDING_PERSON,
            direction = form.direction,
            amountMinor = (amount as? AmountInput.Valid)?.minor ?: 1,
            currency = form.currency,
            transactionDate = form.transactionDate,
            dueDate = form.dueDate,
            description = form.description,
            category = form.category,
            notes = form.notes,
        )
        DebtValidator.validate(DebtValidator.normalize(draft), form.today).forEach {
            fieldErrors.putIfAbsent(it.field, it.reason.messageRes(it.field))
        }
        if (fieldErrors.isNotEmpty()) {
            state.update { it.copy(errors = FormErrors(fieldErrors)) }
            return
        }

        state.update { it.copy(saving = true) }
        viewModelScope.launch {
            // 2. Resolve the person: chosen, matched by exact name, or newly added.
            val personId = form.personId
                ?: form.people.firstOrNull { it.name.equals(form.personQuery.trim(), ignoreCase = true) }?.id
                ?: when (val added = people.addPerson(newPerson)) {
                    is Outcome.Success -> added.value
                    is Outcome.Failure -> return@launch fail(added.errors.map { it.asPersonFieldError() })
                }
            state.update { it.copy(personId = personId) }

            // 3. Save. The repository checks everything again inside a transaction.
            val finalDraft = draft.copy(personId = personId)
            val result = if (debtId == null) {
                ledger.addDebt(finalDraft)
            } else {
                when (val updated = ledger.updateDebt(debtId, finalDraft)) {
                    is Outcome.Success -> Outcome.Success(debtId)
                    is Outcome.Failure -> updated
                }
            }
            when (result) {
                is Outcome.Success -> {
                    val withReminder = debtId == null && form.dueDate != null && form.remind
                    if (withReminder) reminders.setReminder(result.value, ReminderSettings())
                    events.send(DebtFormEvent.Saved(result.value, wasNew = debtId == null, askNotificationPermission = withReminder))
                }
                is Outcome.Failure -> fail(result.errors)
            }
        }
    }

    private fun fail(errors: List<LedgerError>) {
        state.update { it.copy(saving = false, errors = FormErrors.from(errors)) }
    }

    /** A rejected new-person name is shown on the person field of this form. */
    private fun LedgerError.asPersonFieldError(): LedgerError =
        if (this is LedgerError.Invalid && field == Field.NAME) copy(field = Field.PERSON) else this

    private companion object {
        const val PENDING_PERSON = "pending"
    }
}
