package com.devzakaria.dharerhisab.ui.repayment

import androidx.lifecycle.SavedStateHandle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.Field
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.domain.model.RepaymentMethod
import com.devzakaria.dharerhisab.ui.ViewModelTestBase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RepaymentViewModelTest : ViewModelTestBase() {

    private fun viewModel(vararg args: Pair<String, Any?>) = RepaymentViewModel(SavedStateHandle(mapOf(*args)), ledger, time).tracked()
    private suspend fun RepaymentViewModel.ready() = uiState.first { !it.loading }

    @Test
    fun `paid in full prefills the remaining balance and settles the record`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 100_050)
        repay(debt, 50)
        val vm = viewModel("debtId" to debt, "payFull" to true)
        assertThat(vm.ready().amountText).isEqualTo("1000")
        assertThat(vm.uiState.value.remainingAfter).isEqualTo(Money(0, "BDT"))

        vm.setMethod(RepaymentMethod.NAGAD)
        vm.save()
        vm.eventFlow.first()

        val detail = ledger.observeDebtDetail(debt).first()!!
        assertThat(detail.summary.isSettled).isTrue()
        assertThat(detail.repayments.first().method).isEqualTo(RepaymentMethod.NAGAD)
    }

    @Test
    fun `live preview of the balance after this repayment`() = runTest {
        val vm = viewModel("debtId" to addDebt(addPerson(), amountMinor = 100_000))
        vm.ready()
        vm.setAmount("২৫০")
        assertThat(vm.uiState.value.remainingAfter).isEqualTo(Money(75_000, "BDT"))
        vm.setAmount("1001")
        assertThat(vm.uiState.value.remainingAfter).isNull()
        vm.setAmount("abc")
        assertThat(vm.uiState.value.remainingAfter).isNull()
    }

    @Test
    fun `overpayment is refused with a clear message`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 100_000)
        val vm = viewModel("debtId" to debt)
        vm.ready()
        vm.setAmount("1000.01")
        vm.save()
        vm.uiState.first { !it.saving && it.errors.fields.isNotEmpty() }
        assertThat(vm.uiState.value.errors.fields[Field.AMOUNT]).isEqualTo(R.string.error_exceeds_remaining)
        assertThat(ledger.observeDebtDetail(debt).first()!!.repayments).isEmpty()
    }

    @Test
    fun `invalid input is caught before saving`() = runTest {
        val vm = viewModel("debtId" to addDebt(addPerson()))
        vm.ready()
        vm.setAmount("0")
        vm.save()
        assertThat(vm.uiState.value.errors.fields[Field.AMOUNT]).isEqualTo(R.string.error_amount_not_positive)
    }

    @Test
    fun `editing a repayment counts its old amount as available`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 100_000)
        val repayment = repay(debt, 40_000)
        val vm = viewModel("debtId" to debt, "repaymentId" to repayment)
        val state = vm.ready()
        assertThat(state.isEdit).isTrue()
        assertThat(state.amountText).isEqualTo("400")
        assertThat(state.availableMinor).isEqualTo(100_000)

        vm.fillRemaining()
        vm.save()
        vm.eventFlow.first()
        assertThat(ledger.observeDebtDetail(debt).first()!!.summary.isSettled).isTrue()
    }

    @Test
    fun `tapping the selected method again clears it`() = runTest {
        val vm = viewModel("debtId" to addDebt(addPerson()))
        vm.ready()
        vm.setMethod(RepaymentMethod.BKASH)
        vm.setMethod(RepaymentMethod.BKASH)
        assertThat(vm.uiState.value.method).isNull()
    }

    @Test
    fun `a missing record shows an error and cannot be saved`() = runTest {
        val vm = viewModel("debtId" to "missing")
        assertThat(vm.ready().errors.general).isEqualTo(R.string.error_debt_not_found)
        vm.setAmount("5")
        vm.save()
        assertThat(vm.uiState.value.saving).isFalse()
    }
}
