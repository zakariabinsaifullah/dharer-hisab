package com.devzakaria.dharerhisab.domain.ledger

import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.Repayment
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

class HistoryFilterTest {

    private fun record(
        id: String,
        name: String,
        direction: Direction,
        date: LocalDate,
        amount: Long = 10_000,
        repaid: Long = 0,
        currency: String = "BDT",
        due: LocalDate? = null,
        description: String? = null,
    ) = DebtSummary(
        debt = debt(amountMinor = amount, currency = currency, direction = direction, transactionDate = date, dueDate = due, id = id)
            .copy(description = description, createdAt = Instant.ofEpochSecond(date.toEpochDay())),
        personName = name,
        personArchived = false,
        repaidMinor = repaid,
    )

    private val lentRahim = record("a", "Rahim", Direction.LENT, TODAY.minusDays(40), repaid = 2_000, description = "bazar")
    private val borrowedSohan = record("b", "Sohan", Direction.BORROWED, TODAY.minusDays(5), due = TODAY.minusDays(1))
    private val settledKarim = record("c", "করিম", Direction.LENT, TODAY.minusDays(70), repaid = 10_000)
    private val usd = record("d", "Tania", Direction.LENT, TODAY.minusDays(2), currency = "USD")
    private val repayment = RepaymentActivity(
        Repayment("r1", "a", 2_000, TODAY.minusDays(10), null, "cash 2000", Instant.ofEpochSecond(1), Instant.ofEpochSecond(1)),
        "Rahim",
        Direction.LENT,
        "BDT",
    )
    private val all = listOf(lentRahim, borrowedSohan, settledKarim, usd)

    private fun ids(query: HistoryQuery) =
        HistoryFilter.apply(all, listOf(repayment), query, TODAY).flatMap { m -> m.items.map { it.debtId + if (it is ActivityItem.RepaymentMade) "r" else "" } }

    @Test
    fun `everything newest first, grouped by month`() {
        val months = HistoryFilter.apply(all, listOf(repayment), HistoryQuery(), TODAY)
        assertThat(months.first().month).isEqualTo(YearMonth.from(TODAY))
        assertThat(ids(HistoryQuery())).containsExactly("d", "b", "ar", "a", "c").inOrder()
        assertThat(ids(HistoryQuery(newestFirst = false))).containsExactly("c", "a", "ar", "b", "d").inOrder()
    }

    @Test
    fun `kind filters combine with OR`() {
        assertThat(ids(HistoryQuery(kinds = setOf(HistoryKind.REPAYMENTS)))).containsExactly("ar")
        assertThat(ids(HistoryQuery(kinds = setOf(HistoryKind.BORROWED, HistoryKind.REPAYMENTS)))).containsExactly("b", "ar")
    }

    @Test
    fun `status follows the record, and filters combine with AND`() {
        assertThat(ids(HistoryQuery(statuses = setOf(HistoryStatus.OVERDUE)))).containsExactly("b")
        assertThat(ids(HistoryQuery(statuses = setOf(HistoryStatus.SETTLED)))).containsExactly("c")
        assertThat(ids(HistoryQuery(kinds = setOf(HistoryKind.LENT), statuses = setOf(HistoryStatus.ACTIVE)))).containsExactly("d", "a")
    }

    @Test
    fun `search matches names, descriptions and repayment notes in any case or digits`() {
        assertThat(ids(HistoryQuery(text = "rahim"))).containsExactly("ar", "a")
        // A record's description also finds its repayments.
        assertThat(ids(HistoryQuery(text = "BAZAR"))).containsExactly("ar", "a")
        assertThat(ids(HistoryQuery(text = "করিম"))).containsExactly("c")
        assertThat(ids(HistoryQuery(text = "২০০০"))).containsExactly("ar")
        assertThat(ids(HistoryQuery(text = "nobody"))).isEmpty()
    }

    @Test
    fun `currency filter`() {
        assertThat(ids(HistoryQuery(currency = "USD"))).containsExactly("d")
        assertThat(HistoryQuery(currency = "USD").isFiltered).isTrue()
        assertThat(HistoryQuery(newestFirst = false).isFiltered).isFalse()
    }

    @Test
    fun `every item has a unique key, even repayments saved at the same moment`() {
        // Regression: the list used debt id + save time as its key and crashed on such duplicates.
        val twin = repayment.copy(repayment = repayment.repayment.copy(id = "r2"))
        val keys = HistoryFilter.apply(all, listOf(repayment, twin), HistoryQuery(), TODAY)
            .flatMap { m -> m.items.map { it.key } }
        assertThat(keys).containsNoDuplicates()
        assertThat(keys).hasSize(all.size + 2)
    }
}
