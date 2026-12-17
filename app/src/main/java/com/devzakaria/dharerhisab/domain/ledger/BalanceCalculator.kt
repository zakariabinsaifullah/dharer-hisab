package com.devzakaria.dharerhisab.domain.ledger

import com.devzakaria.dharerhisab.domain.model.DebtStatus
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Direction
import java.time.LocalDate

/** Outstanding balances for one currency. Different currencies are never added together. */
data class CurrencyTotals(
    val currency: String,
    /** Sum of remaining balances of lent records. */
    val toReceiveMinor: Long,
    /** Sum of remaining balances of borrowed records. */
    val toPayMinor: Long,
    val activeLentCount: Int,
    val activeBorrowedCount: Int,
)

object BalanceCalculator {

    /** Remaining balance = original amount - total repayments. Throws instead of overflowing. */
    fun remaining(originalMinor: Long, repaidMinor: Long): Long = Math.subtractExact(originalMinor, repaidMinor)

    fun sum(amounts: Iterable<Long>): Long = amounts.fold(0L) { total, amount -> Math.addExact(total, amount) }

    /**
     * Totals per currency over unsettled debts, sorted with [preferredCurrency] first, then by code.
     */
    fun totals(summaries: List<DebtSummary>, preferredCurrency: String? = null): List<CurrencyTotals> =
        summaries
            .filter { !it.isSettled }
            .groupBy { it.debt.amount.currency }
            .map { (currency, debts) ->
                val (lent, borrowed) = debts.partition { it.debt.direction == Direction.LENT }
                CurrencyTotals(
                    currency = currency,
                    toReceiveMinor = sum(lent.map { it.remainingMinor }),
                    toPayMinor = sum(borrowed.map { it.remainingMinor }),
                    activeLentCount = lent.size,
                    activeBorrowedCount = borrowed.size,
                )
            }
            .sortedWith(compareBy<CurrencyTotals> { it.currency != preferredCurrency }.thenBy { it.currency })
}

object DebtStatusResolver {

    /** Settled beats overdue; overdue beats partially paid (an overdue debt may also be partly repaid). */
    fun resolve(originalMinor: Long, repaidMinor: Long, dueDate: LocalDate?, today: LocalDate): DebtStatus {
        val remaining = BalanceCalculator.remaining(originalMinor, repaidMinor)
        return when {
            remaining <= 0L -> DebtStatus.SETTLED
            dueDate != null && today.isAfter(dueDate) -> DebtStatus.OVERDUE
            repaidMinor > 0L -> DebtStatus.PARTIALLY_PAID
            else -> DebtStatus.ACTIVE
        }
    }

    /** Unsettled and due between today and [withinDays] days from now, inclusive. */
    fun isDueSoon(summary: DebtSummary, today: LocalDate, withinDays: Long = 7): Boolean {
        val due = summary.debt.dueDate ?: return false
        return !summary.isSettled && !due.isBefore(today) && !due.isAfter(today.plusDays(withinDays))
    }
}

fun DebtSummary.status(today: LocalDate): DebtStatus =
    DebtStatusResolver.resolve(debt.amount.minor, repaidMinor, debt.dueDate, today)
