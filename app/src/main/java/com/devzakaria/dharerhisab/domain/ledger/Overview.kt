package com.devzakaria.dharerhisab.domain.ledger

import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.Repayment
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/**
 * Everything the dashboard shows for one currency. Different currencies are never combined.
 * "Lent" and "borrowed" are original amounts of all records (settled ones too), so the card can say
 * "৳28,000 is back of ৳45,000 lent".
 */
data class CurrencyOverview(
    val currency: String,
    val lentMinor: Long,
    val lentRepaidMinor: Long,
    val borrowedMinor: Long,
    val borrowedRepaidMinor: Long,
    val activeLentCount: Int,
    val activeBorrowedCount: Int,
) {
    val toReceiveMinor: Long get() = Math.subtractExact(lentMinor, lentRepaidMinor)
    val toPayMinor: Long get() = Math.subtractExact(borrowedMinor, borrowedRepaidMinor)

    /** Positive: you would get this back once everything is settled. Negative: you would pay it. */
    val netMinor: Long get() = Math.subtractExact(toReceiveMinor, toPayMinor)
}

data class MonthTotals(val month: YearMonth, val lentMinor: Long, val borrowedMinor: Long)

/** A repayment with the record it belongs to, for activity feeds. */
data class RepaymentActivity(
    val repayment: Repayment,
    val personName: String,
    val direction: Direction,
    val currency: String,
)

/** One line of "recent transactions": a new record or a repayment. */
sealed interface ActivityItem {
    val date: LocalDate
    val createdAt: Instant
    val debtId: String

    /** Unique across all items: the record's or the repayment's own id. Use it as a list key. */
    val key: String

    data class RecordAdded(val summary: DebtSummary) : ActivityItem {
        override val date: LocalDate get() = summary.debt.transactionDate
        override val createdAt: Instant get() = summary.debt.createdAt
        override val debtId: String get() = summary.debt.id
        override val key: String get() = "debt-${summary.debt.id}"
    }

    /** [remainingMinor] is the record's balance now, or null if the record is not in the list. */
    data class RepaymentMade(val activity: RepaymentActivity, val remainingMinor: Long?) : ActivityItem {
        override val date: LocalDate get() = activity.repayment.date
        override val createdAt: Instant get() = activity.repayment.createdAt
        override val debtId: String get() = activity.repayment.debtId
        override val key: String get() = "repayment-${activity.repayment.id}"
    }
}

object Overview {

    /** One overview per currency that has records, [preferredCurrency] first, then by code. */
    fun byCurrency(summaries: List<DebtSummary>, preferredCurrency: String? = null): List<CurrencyOverview> =
        summaries.groupBy { it.debt.amount.currency }
            .map { (currency, debts) ->
                val (lent, borrowed) = debts.partition { it.debt.direction == Direction.LENT }
                CurrencyOverview(
                    currency = currency,
                    lentMinor = BalanceCalculator.sum(lent.map { it.debt.amount.minor }),
                    lentRepaidMinor = BalanceCalculator.sum(lent.map { it.repaidMinor }),
                    borrowedMinor = BalanceCalculator.sum(borrowed.map { it.debt.amount.minor }),
                    borrowedRepaidMinor = BalanceCalculator.sum(borrowed.map { it.repaidMinor }),
                    activeLentCount = lent.count { !it.isSettled },
                    activeBorrowedCount = borrowed.count { !it.isSettled },
                )
            }
            .sortedWith(compareBy<CurrencyOverview> { it.currency != preferredCurrency }.thenBy { it.currency })

    /** Unsettled records that are overdue or due within [withinDays], earliest due date first. */
    fun dueItems(summaries: List<DebtSummary>, today: LocalDate, withinDays: Long = 7): List<DebtSummary> =
        summaries
            .filter { !it.isSettled && it.debt.dueDate != null && !it.debt.dueDate.isAfter(today.plusDays(withinDays)) }
            .sortedBy { it.debt.dueDate }

    /** Original amounts lent and borrowed in [currency], per month, for the [count] months ending at [endMonth]. */
    fun monthly(summaries: List<DebtSummary>, currency: String, endMonth: YearMonth, count: Int = 5): List<MonthTotals> {
        val months = (count - 1 downTo 0).map { endMonth.minusMonths(it.toLong()) }
        val inCurrency = summaries.filter { it.debt.amount.currency == currency }
        return months.map { month ->
            val inMonth = inCurrency.filter { YearMonth.from(it.debt.transactionDate) == month }
            MonthTotals(
                month = month,
                lentMinor = BalanceCalculator.sum(inMonth.filter { it.debt.direction == Direction.LENT }.map { it.debt.amount.minor }),
                borrowedMinor = BalanceCalculator.sum(inMonth.filter { it.debt.direction == Direction.BORROWED }.map { it.debt.amount.minor }),
            )
        }
    }

    /** New records and repayments together, newest first. */
    fun recentActivity(
        summaries: List<DebtSummary>,
        repayments: List<RepaymentActivity>,
        limit: Int = 5,
    ): List<ActivityItem> {
        val remainingById = summaries.associate { it.debt.id to it.remainingMinor }
        return (summaries.map { ActivityItem.RecordAdded(it) } +
            repayments.map { ActivityItem.RepaymentMade(it, remainingById[it.repayment.debtId]) })
            .sortedWith(compareByDescending<ActivityItem> { it.date }.thenByDescending { it.createdAt })
            .take(limit)
    }
}
