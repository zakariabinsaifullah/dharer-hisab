package com.devzakaria.dharerhisab.domain.ledger

import com.devzakaria.dharerhisab.domain.model.DebtStatus
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DebtStatusResolverTest {

    private fun status(repaid: Long, due: java.time.LocalDate? = null) =
        DebtStatusResolver.resolve(originalMinor = 100_000, repaidMinor = repaid, dueDate = due, today = TODAY)

    @Test
    fun `no repayments and no due date is active`() {
        assertThat(status(0)).isEqualTo(DebtStatus.ACTIVE)
    }

    @Test
    fun `some repayment is partially paid`() {
        assertThat(status(1)).isEqualTo(DebtStatus.PARTIALLY_PAID)
        assertThat(status(99_999)).isEqualTo(DebtStatus.PARTIALLY_PAID)
    }

    @Test
    fun `fully repaid is settled even when past due`() {
        assertThat(status(100_000)).isEqualTo(DebtStatus.SETTLED)
        assertThat(status(100_000, due = TODAY.minusDays(10))).isEqualTo(DebtStatus.SETTLED)
    }

    @Test
    fun `due today is not yet overdue`() {
        assertThat(status(0, due = TODAY)).isEqualTo(DebtStatus.ACTIVE)
    }

    @Test
    fun `due yesterday with a balance is overdue, even if partly paid`() {
        assertThat(status(0, due = TODAY.minusDays(1))).isEqualTo(DebtStatus.OVERDUE)
        assertThat(status(50_000, due = TODAY.minusDays(1))).isEqualTo(DebtStatus.OVERDUE)
    }

    @Test
    fun `summary status uses the same rules`() {
        assertThat(summary(100_000, repaidMinor = 10, dueDate = TODAY.minusDays(1)).status(TODAY))
            .isEqualTo(DebtStatus.OVERDUE)
    }

    @Test
    fun `due soon covers today through the next seven days`() {
        fun dueSoon(due: java.time.LocalDate?, repaid: Long = 0) =
            DebtStatusResolver.isDueSoon(summary(100_000, repaidMinor = repaid, dueDate = due), TODAY)

        assertThat(dueSoon(TODAY)).isTrue()
        assertThat(dueSoon(TODAY.plusDays(7))).isTrue()
        assertThat(dueSoon(TODAY.plusDays(8))).isFalse()
        assertThat(dueSoon(TODAY.minusDays(1))).isFalse()
        assertThat(dueSoon(null)).isFalse()
        assertThat(dueSoon(TODAY.plusDays(1), repaid = 100_000)).isFalse()
    }
}
