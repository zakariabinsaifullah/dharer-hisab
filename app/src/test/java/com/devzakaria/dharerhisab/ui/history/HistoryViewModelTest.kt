package com.devzakaria.dharerhisab.ui.history

import com.devzakaria.dharerhisab.domain.ledger.HistoryKind
import com.devzakaria.dharerhisab.domain.ledger.HistoryStatus
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.ui.ViewModelTestBase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HistoryViewModelTest : ViewModelTestBase() {

    @Test
    fun `shows records and repayments, then searches and filters`() = runTest {
        val rahim = addPerson("Rahim")
        val lent = addDebt(rahim, amountMinor = 10_000)
        repay(lent, 4_000)
        addDebt(addPerson("Sohan"), amountMinor = 5_000, direction = Direction.BORROWED)
        val vm = HistoryViewModel(ledger, time).tracked()

        val all = vm.uiState.first { !it.loading }
        assertThat(all.hasAnyHistory).isTrue()
        assertThat(all.months.sumOf { it.items.size }).isEqualTo(3)

        vm.setText("rah")
        assertThat(vm.uiState.first { it.query.text == "rah" }.months.sumOf { it.items.size }).isEqualTo(2)

        vm.toggleKind(HistoryKind.REPAYMENTS)
        assertThat(vm.uiState.first { HistoryKind.REPAYMENTS in it.query.kinds }.months.sumOf { it.items.size }).isEqualTo(1)

        vm.clearFilters()
        vm.toggleStatus(HistoryStatus.SETTLED)
        assertThat(vm.uiState.first { HistoryStatus.SETTLED in it.query.statuses }.months).isEmpty()

        vm.toggleOrder()
        assertThat(vm.uiState.first { !it.query.newestFirst }.query.statuses).containsExactly(HistoryStatus.SETTLED)
    }

    @Test
    fun `empty ledger`() = runTest {
        val state = HistoryViewModel(ledger, time).tracked().uiState.first { !it.loading }
        assertThat(state.hasAnyHistory).isFalse()
        assertThat(state.months).isEmpty()
    }
}
