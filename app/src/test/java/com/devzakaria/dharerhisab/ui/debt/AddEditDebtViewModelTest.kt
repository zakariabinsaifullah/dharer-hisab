package com.devzakaria.dharerhisab.ui.debt

import androidx.lifecycle.SavedStateHandle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.Field
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.ui.ViewModelTestBase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AddEditDebtViewModelTest : ViewModelTestBase() {

    private fun viewModel(vararg args: Pair<String, Any?>) =
        AddEditDebtViewModel(SavedStateHandle(mapOf(*args)), ledger, people, reminders, settings, time).tracked()

    private suspend fun AddEditDebtViewModel.ready() = uiState.first { !it.loading }

    @Test
    fun `a new person typed in the form is created with the record`() = runTest {
        val vm = viewModel()
        vm.ready()
        vm.setPersonQuery("Karim")
        vm.setAmount("১,৫০০.৫০")
        vm.setDirection(Direction.BORROWED)
        assertThat(vm.uiState.value.willAddNewPerson).isTrue()

        vm.save()
        val saved = vm.eventFlow.first() as DebtFormEvent.Saved

        assertThat(saved.wasNew).isTrue()
        val detail = ledger.observeDebtDetail(saved.debtId).first()!!
        assertThat(detail.summary.personName).isEqualTo("Karim")
        assertThat(detail.summary.debt.amount.minor).isEqualTo(150_050)
        assertThat(detail.summary.debt.direction).isEqualTo(Direction.BORROWED)
        assertThat(detail.summary.debt.transactionDate).isEqualTo(today)
    }

    @Test
    fun `an invalid amount is reported and no person is created`() = runTest {
        val vm = viewModel()
        vm.ready()
        vm.setPersonQuery("Someone New")
        vm.setAmount("12abc")

        vm.save()

        assertThat(vm.uiState.value.errors.fields[Field.AMOUNT]).isEqualTo(R.string.error_amount_invalid)
        assertThat(people.observePeople().first()).isEmpty()
    }

    @Test
    fun `missing person and amount are both reported`() = runTest {
        val vm = viewModel()
        vm.ready()
        vm.save()
        assertThat(vm.uiState.value.errors.fields).containsExactly(
            Field.AMOUNT, R.string.error_required,
            Field.PERSON, R.string.error_person_required,
        )
    }

    @Test
    fun `typing an existing name reuses that person instead of creating a duplicate`() = runTest {
        val existing = addPerson("Rahim")
        val vm = viewModel()
        vm.uiState.first { !it.loading && it.people.isNotEmpty() }
        vm.setPersonQuery("  rahim ")
        assertThat(vm.uiState.value.willAddNewPerson).isFalse()
        vm.setAmount("500")

        vm.save()
        val saved = vm.eventFlow.first() as DebtFormEvent.Saved

        assertThat(ledger.observeDebtDetail(saved.debtId).first()!!.summary.debt.personId).isEqualTo(existing)
        assertThat(people.observePeople().first()).hasSize(1)
    }

    @Test
    fun `opening from a person's page prefills them`() = runTest {
        val id = addPerson("সুমি")
        val state = viewModel("personId" to id).ready()
        assertThat(state.personId).isEqualTo(id)
        assertThat(state.personQuery).isEqualTo("সুমি")
        assertThat(state.currency).isEqualTo("BDT")
    }

    @Test
    fun `editing prefills the form and locks currency after a repayment`() = runTest {
        val debt = addDebt(addPerson("Rahim"), amountMinor = 100_000)
        repay(debt, 60_000)

        val vm = viewModel("debtId" to debt)
        val state = vm.ready()
        assertThat(state.isEdit).isTrue()
        assertThat(state.amountText).isEqualTo("1000")
        assertThat(state.lockedByRepayments).isTrue()

        vm.setAmount("500")
        vm.save()
        vm.uiState.first { !it.saving }
        assertThat(vm.uiState.value.errors.fields[Field.AMOUNT]).isEqualTo(R.string.error_below_repaid)

        vm.setAmount("1200")
        vm.save()
        assertThat((vm.eventFlow.first() as DebtFormEvent.Saved).wasNew).isFalse()
        assertThat(ledger.observeDebtDetail(debt).first()!!.summary.remainingMinor).isEqualTo(60_000)
    }

    @Test
    fun `a future transaction date is rejected before anything is saved`() = runTest {
        val vm = viewModel()
        vm.ready()
        vm.setPersonQuery("Future")
        vm.setAmount("10")
        vm.setTransactionDate(today.plusDays(1))
        vm.save()
        assertThat(vm.uiState.value.errors.fields[Field.TRANSACTION_DATE]).isEqualTo(R.string.error_date_future)
        assertThat(people.observePeople().first()).isEmpty()
    }

    @Test
    fun `quick due-date buttons count from the transaction date`() = runTest {
        val vm = viewModel()
        vm.ready()
        vm.setDueInDays(30)
        assertThat(vm.uiState.value.dueDate).isEqualTo(today.plusDays(30))
        vm.setDueDate(null)
        assertThat(vm.uiState.value.dueDate).isNull()
    }

    @Test
    fun `a new record with a due date gets the default reminder and asks for notifications`() = runTest {
        val vm = viewModel()
        vm.ready()
        vm.setPersonQuery("Nadia")
        vm.setAmount("500")
        vm.setDueInDays(7)
        vm.save()
        val saved = vm.eventFlow.first() as DebtFormEvent.Saved
        assertThat(saved.askNotificationPermission).isTrue()
        assertThat(reminders.observeReminder(saved.debtId).first()).isEqualTo(com.devzakaria.dharerhisab.domain.ledger.ReminderSettings())
    }

    @Test
    fun `no reminder when switched off or without a due date`() = runTest {
        val off = viewModel()
        off.ready()
        off.setPersonQuery("A")
        off.setAmount("1")
        off.setDueInDays(7)
        off.setRemind(false)
        off.save()
        val first = off.eventFlow.first() as DebtFormEvent.Saved
        assertThat(first.askNotificationPermission).isFalse()
        assertThat(reminders.observeReminder(first.debtId).first()).isNull()

        val noDue = viewModel()
        noDue.ready()
        noDue.setPersonQuery("B")
        noDue.setAmount("1")
        noDue.save()
        assertThat((noDue.eventFlow.first() as DebtFormEvent.Saved).askNotificationPermission).isFalse()
    }

    @Test
    fun `editing a record that no longer exists shows an error`() = runTest {
        val state = viewModel("debtId" to "missing").ready()
        assertThat(state.errors.general).isEqualTo(R.string.error_debt_not_found)
    }

    @Test
    fun `a phone typed for a new person is saved with that person`() = runTest {
        val vm = viewModel()
        vm.ready()
        vm.setPersonQuery("Nadia")
        vm.setPersonPhone("০১৭১১-২২৩৩৪৪")
        vm.setAmount("500")
        vm.save()
        val saved = vm.eventFlow.first() as DebtFormEvent.Saved

        val personId = ledger.observeDebtDetail(saved.debtId).first()!!.summary.debt.personId
        // Bangla digits are stored as ASCII, like on the Edit person screen.
        assertThat(people.observePerson(personId).first()!!.phone).isEqualTo("01711-223344")
    }

    @Test
    fun `an invalid phone for a new person is refused and nothing is saved`() = runTest {
        val vm = viewModel()
        vm.ready()
        vm.setPersonQuery("Nadia")
        vm.setPersonPhone("abc")
        vm.setAmount("500")
        vm.save()

        assertThat(vm.uiState.value.errors.fields).containsKey(com.devzakaria.dharerhisab.domain.ledger.Field.PHONE)
        assertThat(people.observePeople().first()).isEmpty()
    }

    @Test
    fun `the phone field is ignored when an existing person is chosen`() = runTest {
        val existing = people.addPerson(com.devzakaria.dharerhisab.domain.model.PersonDraft("Rahim")).value()
        val vm = viewModel()
        vm.ready()
        vm.setPersonPhone("abc") // typed earlier for a new name, then an existing person was picked
        vm.selectPerson(people.observePerson(existing).first()!!)
        assertThat(vm.uiState.value.willAddNewPerson).isFalse()
        vm.setAmount("500")
        vm.save()

        assertThat(vm.eventFlow.first()).isInstanceOf(DebtFormEvent.Saved::class.java)
        assertThat(people.observePerson(existing).first()!!.phone).isNull()
    }

    @Test
    fun `a picked contact who is already a person is reused, not duplicated`() = runTest {
        val existing = people.addPerson(com.devzakaria.dharerhisab.domain.model.PersonDraft("Rahim Uddin")).value()
        val vm = viewModel()
        vm.ready()
        vm.uiState.first { it.people.isNotEmpty() }
        vm.pickContact("rahim uddin", "01711000000")
        assertThat(vm.uiState.value.personId).isEqualTo(existing)
        assertThat(vm.uiState.value.willAddNewPerson).isFalse()
    }

    @Test
    fun `a picked new contact fills the name and phone for the new person`() = runTest {
        val vm = viewModel()
        vm.ready()
        vm.pickContact(" Sumi Akter ", "+880 1811-223344")
        vm.setAmount("700")
        vm.save()
        val saved = vm.eventFlow.first() as DebtFormEvent.Saved
        val person = people.observePerson(ledger.observeDebtDetail(saved.debtId).first()!!.summary.debt.personId).first()!!
        assertThat(person.name).isEqualTo("Sumi Akter")
        assertThat(person.phone).isEqualTo("+880 1811-223344")
    }
}
