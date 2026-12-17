package com.devzakaria.dharerhisab.ui.home

import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.testing.FakeLanguageManager
import com.devzakaria.dharerhisab.ui.ViewModelTestBase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeViewModelTest : ViewModelTestBase() {

    @Test
    fun `empty ledger`() = runTest {
        val state = HomeViewModel(ledger, settings, reminders, FakeLanguageManager(), time).tracked().uiState.first { !it.loading }
        assertThat(state.hasRecords).isFalse()
        assertThat(state.overviews).isEmpty()
        assertThat(state.monthly).isEmpty()
    }

    @Test
    fun `dashboard groups totals, overdue, due soon and recent`() = runTest {
        val rahim = addPerson("Rahim")
        val overdue = addDebt(rahim, amountMinor = 50_000, dueDate = today.minusDays(2))
        val dueSoon = addDebt(rahim, amountMinor = 20_000, direction = Direction.BORROWED, dueDate = today.plusDays(3))
        addDebt(rahim, amountMinor = 7_000, currency = "USD")
        val settled = addDebt(rahim, amountMinor = 1_000, dueDate = today.minusDays(5))
        repay(settled, 1_000)

        val state = HomeViewModel(ledger, settings, reminders, FakeLanguageManager(), time).tracked().uiState.first { !it.loading }

        assertThat(state.overviews.map { it.currency }).containsExactly("BDT", "USD").inOrder()
        assertThat(state.overviews.first().toReceiveMinor).isEqualTo(50_000)
        assertThat(state.overviews.first().toPayMinor).isEqualTo(20_000)
        // Overdue first, then due soon; settled records never appear.
        assertThat(state.dueItems.map { it.debt.id }).containsExactly(overdue, dueSoon).inOrder()
        // 4 records + 1 repayment, newest 5.
        assertThat(state.recent).hasSize(5)
        assertThat(state.overviews.first().lentMinor).isEqualTo(51_000)
        assertThat(state.overviews.first().netMinor).isEqualTo(30_000)
        assertThat(state.monthlyCurrency).isEqualTo("BDT")
    }
}
