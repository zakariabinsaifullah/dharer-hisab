package com.devzakaria.dharerhisab.domain.ledger

import com.devzakaria.dharerhisab.domain.model.DebtStatus
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.money.Digits
import java.time.LocalDate
import java.time.YearMonth

/** What kind of history lines to show. An empty set means all. */
enum class HistoryKind { LENT, BORROWED, REPAYMENTS }

/** Status of the record a line belongs to. Active means not settled and not overdue. */
enum class HistoryStatus { ACTIVE, OVERDUE, SETTLED }

data class HistoryQuery(
    val text: String = "",
    val kinds: Set<HistoryKind> = emptySet(),
    val statuses: Set<HistoryStatus> = emptySet(),
    val currency: String? = null,
    val newestFirst: Boolean = true,
) {
    val isFiltered: Boolean get() = text.isNotBlank() || kinds.isNotEmpty() || statuses.isNotEmpty() || currency != null
}

data class HistoryMonth(val month: YearMonth, val items: List<ActivityItem>)

object HistoryFilter {

    /**
     * Applies search and filters to every record and repayment, then groups by month.
     * Groups within a filter are OR-ed (Lent or Borrowed); different filters are AND-ed.
     */
    fun apply(
        summaries: List<DebtSummary>,
        repayments: List<RepaymentActivity>,
        query: HistoryQuery,
        today: LocalDate,
    ): List<HistoryMonth> {
        val byId = summaries.associateBy { it.debt.id }
        val needle = normalize(query.text)
        val items = Overview.recentActivity(summaries, repayments, limit = Int.MAX_VALUE).filter { item ->
            val summary = byId[item.debtId] ?: return@filter false
            matchesKind(item, query.kinds) &&
                matchesStatus(summary, query.statuses, today) &&
                (query.currency == null || summary.debt.amount.currency == query.currency) &&
                (needle.isEmpty() || matchesText(item, summary, needle))
        }
        val ordered = if (query.newestFirst) items else items.reversed()
        return ordered
            .groupBy { YearMonth.from(it.date) }
            .map { (month, monthItems) -> HistoryMonth(month, monthItems) }
    }

    private fun matchesKind(item: ActivityItem, kinds: Set<HistoryKind>): Boolean {
        if (kinds.isEmpty()) return true
        return when (item) {
            is ActivityItem.RepaymentMade -> HistoryKind.REPAYMENTS in kinds
            is ActivityItem.RecordAdded -> when (item.summary.debt.direction) {
                Direction.LENT -> HistoryKind.LENT in kinds
                Direction.BORROWED -> HistoryKind.BORROWED in kinds
            }
        }
    }

    private fun matchesStatus(summary: DebtSummary, statuses: Set<HistoryStatus>, today: LocalDate): Boolean {
        if (statuses.isEmpty()) return true
        val status = when (summary.status(today)) {
            DebtStatus.SETTLED -> HistoryStatus.SETTLED
            DebtStatus.OVERDUE -> HistoryStatus.OVERDUE
            DebtStatus.ACTIVE, DebtStatus.PARTIALLY_PAID -> HistoryStatus.ACTIVE
        }
        return status in statuses
    }

    private fun matchesText(item: ActivityItem, summary: DebtSummary, needle: String): Boolean {
        val fields = listOfNotNull(
            summary.personName,
            summary.debt.description,
            summary.debt.notes,
            (item as? ActivityItem.RepaymentMade)?.activity?.repayment?.note,
        )
        return fields.any { normalize(it).contains(needle) }
    }

    /** Case-insensitive, and Bangla digits match ASCII digits. */
    private fun normalize(text: String): String = Digits.toLatin(text).trim().lowercase()
}
