package com.devzakaria.dharerhisab.ui.debt

import androidx.lifecycle.SavedStateHandle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.ui.ViewModelTestBase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DebtDetailViewModelTest : ViewModelTestBase() {

    private fun viewModel(debtId: String) =
        DebtDetailViewModel(SavedStateHandle(mapOf("debtId" to debtId)), ledger, reminders, time, snackbar).tracked()

    @Test
    fun `deleting a record closes the screen and Undo brings it back`() = runTest {
        val debt = addDebt(addPerson())
        val vm = viewModel(debt)
        assertThat(vm.uiState.first { !it.loading }.detail).isNotNull()

        vm.deleteDebt()
        assertThat(vm.eventFlow.first()).isEqualTo(DebtDetailEvent.Deleted)
        val message = snackbar.messages.first()
        assertThat(message.message).isEqualTo(R.string.debt_deleted_message)
        assertThat(ledger.observeDebtDetail(debt).first()).isNull()

        message.onAction!!.invoke()
        assertThat(ledger.observeDebtDetail(debt).first()).isNotNull()
    }

    @Test
    fun `deleting a repayment can be undone`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 10_000)
        val repayment = repay(debt, 4_000)
        val vm = viewModel(debt)

        vm.deleteRepayment(repayment)
        val message = snackbar.messages.first()
        assertThat(ledger.observeDebtDetail(debt).first()!!.summary.remainingMinor).isEqualTo(10_000)

        message.onAction!!.invoke()
        assertThat(ledger.observeDebtDetail(debt).first()!!.summary.remainingMinor).isEqualTo(6_000)
    }

    @Test
    fun `undo that would overpay explains why it failed`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 10_000)
        val repayment = repay(debt, 8_000)
        val vm = viewModel(debt)
        vm.deleteRepayment(repayment)
        val message = snackbar.messages.first()
        repay(debt, 5_000)

        message.onAction!!.invoke()

        assertThat(snackbar.messages.first().message).isEqualTo(R.string.repayment_restore_failed)
    }

    @Test
    fun `reminder settings show and save on the record page`() = runTest {
        val debt = addDebt(addPerson(), dueDate = today.plusDays(3))
        val vm = viewModel(debt)
        assertThat(vm.uiState.first { !it.loading }.reminder).isNull()
        vm.setReminder(com.devzakaria.dharerhisab.domain.ledger.ReminderSettings(daysBefore = 7))
        assertThat(vm.uiState.first { it.reminder != null }.reminder!!.daysBefore).isEqualTo(7)
        vm.setReminder(null)
        assertThat(vm.uiState.first { it.reminder == null }.reminder).isNull()
    }

    @Test
    fun `archive is only allowed once settled`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 10_000)
        val vm = viewModel(debt)
        vm.setArchived(true)
        assertThat(snackbar.messages.first().message).isEqualTo(R.string.error_debt_not_settled)
        repay(debt, 10_000)
        vm.setArchived(true)
        assertThat(snackbar.messages.first().message).isEqualTo(R.string.debt_archived_message)
    }
}
