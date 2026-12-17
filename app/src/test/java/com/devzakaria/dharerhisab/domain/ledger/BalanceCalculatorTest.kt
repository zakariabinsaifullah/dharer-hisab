package com.devzakaria.dharerhisab.domain.ledger

import com.devzakaria.dharerhisab.domain.model.DebtStatus
import com.devzakaria.dharerhisab.domain.model.Direction.BORROWED
import com.devzakaria.dharerhisab.domain.model.Direction.LENT
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.random.Random

class BalanceCalculatorTest {

    @Test
    fun `remaining is original minus repayments`() {
        assertThat(BalanceCalculator.remaining(100_000, 30_000)).isEqualTo(70_000)
        assertThat(summary(100_000, repaidMinor = 100_000).isSettled).isTrue()
    }

    @Test
    fun `overflow throws instead of wrapping around`() {
        assertThrows(ArithmeticException::class.java) { BalanceCalculator.sum(listOf(Long.MAX_VALUE, 1)) }
        assertThrows(ArithmeticException::class.java) { BalanceCalculator.remaining(Long.MIN_VALUE, 1) }
    }

    @Test
    fun `totals keep lent and borrowed separate and skip settled debts`() {
        val totals = BalanceCalculator.totals(
            listOf(
                summary(100_000, repaidMinor = 25_000, direction = LENT),
                summary(50_000, direction = LENT),
                summary(20_000, repaidMinor = 20_000, direction = LENT),
                summary(30_000, repaidMinor = 5_000, direction = BORROWED),
            ),
        )
        assertThat(totals).containsExactly(
            CurrencyTotals("BDT", toReceiveMinor = 125_000, toPayMinor = 25_000, activeLentCount = 2, activeBorrowedCount = 1),
        )
    }

    @Test
    fun `different currencies are never added together`() {
        val totals = BalanceCalculator.totals(
            listOf(
                summary(100_000, currency = "BDT"),
                summary(5_000, currency = "USD"),
                summary(1_000, currency = "SAR", direction = BORROWED),
            ),
            preferredCurrency = "BDT",
        )
        assertThat(totals.map { it.currency }).containsExactly("BDT", "SAR", "USD").inOrder()
        assertThat(totals.first { it.currency == "USD" }.toReceiveMinor).isEqualTo(5_000)
        assertThat(totals.first { it.currency == "SAR" }.toPayMinor).isEqualTo(1_000)
    }

    @Test
    fun `preferred currency sorts first`() {
        val totals = BalanceCalculator.totals(
            listOf(summary(1, currency = "AED"), summary(1, currency = "USD")),
            preferredCurrency = "USD",
        )
        assertThat(totals.map { it.currency }).containsExactly("USD", "AED").inOrder()
    }

    @Test
    fun `no debts gives no totals`() {
        assertThat(BalanceCalculator.totals(emptyList())).isEmpty()
    }

    @Test
    fun `random repayment sequences always add up exactly`() {
        val random = Random(seed = 42)
        repeat(1_000) {
            val original = random.nextLong(1, 10_000_000_000)
            var remaining = original
            val repayments = mutableListOf<Long>()
            while (remaining > 0 && repayments.size < 20) {
                val payment = random.nextLong(1, remaining + 1)
                repayments += payment
                remaining -= payment
            }
            val repaid = BalanceCalculator.sum(repayments)
            assertThat(BalanceCalculator.remaining(original, repaid)).isEqualTo(remaining)
            val status = DebtStatusResolver.resolve(original, repaid, dueDate = null, today = TODAY)
            assertThat(status == DebtStatus.SETTLED).isEqualTo(remaining == 0L)
        }
    }
}
