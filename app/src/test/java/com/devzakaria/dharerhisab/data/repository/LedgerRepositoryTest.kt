package com.devzakaria.dharerhisab.data.repository

import com.devzakaria.dharerhisab.domain.ledger.BalanceCalculator
import com.devzakaria.dharerhisab.domain.ledger.CurrencyTotals
import com.devzakaria.dharerhisab.domain.ledger.Field
import com.devzakaria.dharerhisab.domain.ledger.LedgerError
import com.devzakaria.dharerhisab.domain.ledger.Outcome
import com.devzakaria.dharerhisab.domain.ledger.Reason
import com.devzakaria.dharerhisab.domain.ledger.status
import com.devzakaria.dharerhisab.domain.model.Category
import com.devzakaria.dharerhisab.domain.model.DebtDraft
import com.devzakaria.dharerhisab.domain.model.DebtStatus
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.RepaymentDraft
import com.devzakaria.dharerhisab.domain.model.RepaymentMethod
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class LedgerRepositoryTest : RepositoryTestBase() {

    private suspend fun detail(debtId: String) = ledger.observeDebtDetail(debtId).first()!!
    private suspend fun summaries() = ledger.observeDebtSummaries().first()

    // ---- Acceptance criteria (requirements §10) ----

    @Test
    fun `lent and borrowed with the same person both appear on their profile and in totals`() = runTest {
        val rahim = addPerson("রহিম")
        addDebt(rahim, amountMinor = 500_000, direction = Direction.LENT)
        addDebt(rahim, amountMinor = 200_000, direction = Direction.BORROWED)

        val forRahim = ledger.observeDebtSummariesForPerson(rahim).first()
        assertThat(forRahim.map { it.debt.direction }).containsExactly(Direction.LENT, Direction.BORROWED)
        assertThat(forRahim.map { it.personName }.toSet()).containsExactly("রহিম")

        assertThat(BalanceCalculator.totals(summaries())).containsExactly(
            CurrencyTotals("BDT", toReceiveMinor = 500_000, toPayMinor = 200_000, activeLentCount = 1, activeBorrowedCount = 1),
        )
    }

    @Test
    fun `multiple partial repayments keep balances right and end settled`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 100_000)

        repay(debt, 30_000)
        assertThat(detail(debt).summary.remainingMinor).isEqualTo(70_000)
        assertThat(detail(debt).summary.status(today)).isEqualTo(DebtStatus.PARTIALLY_PAID)

        repay(debt, 45_050)
        assertThat(detail(debt).summary.remainingMinor).isEqualTo(24_950)

        repay(debt, 24_950)
        val settled = detail(debt)
        assertThat(settled.summary.remainingMinor).isEqualTo(0)
        assertThat(settled.summary.status(today)).isEqualTo(DebtStatus.SETTLED)
        // The original amount is preserved, and every repayment is its own record.
        assertThat(settled.summary.debt.amount.minor).isEqualTo(100_000)
        assertThat(settled.repayments.map { it.amountMinor }).containsExactly(30_000L, 45_050L, 24_950L)
        assertThat(BalanceCalculator.totals(summaries())).isEmpty()
    }

    @Test
    fun `overpayment is rejected and nothing is saved`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 100_000)
        repay(debt, 60_000)

        val result = ledger.addRepayment(RepaymentDraft(debt, 40_001, today))

        assertThat(result).isEqualTo(Outcome.Failure(LedgerError.Invalid(Field.AMOUNT, Reason.EXCEEDS_REMAINING)))
        assertThat(detail(debt).repayments).hasSize(1)
        assertThat(detail(debt).summary.remainingMinor).isEqualTo(40_000)
    }

    @Test
    fun `invalid new debts are rejected with every problem listed`() = runTest {
        val person = addPerson()
        val result = ledger.addDebt(DebtDraft(person, Direction.LENT, 0, "XYZ", today.plusDays(1)))
        assertThat((result as Outcome.Failure).errors).containsExactly(
            LedgerError.Invalid(Field.CURRENCY, Reason.UNSUPPORTED),
            LedgerError.Invalid(Field.AMOUNT, Reason.NOT_POSITIVE),
            LedgerError.Invalid(Field.TRANSACTION_DATE, Reason.IN_FUTURE),
        )
        assertThat(summaries()).isEmpty()
    }

    @Test
    fun `debt for a missing person is rejected`() = runTest {
        val result = ledger.addDebt(DebtDraft("nobody", Direction.LENT, 100, "BDT", today))
        assertThat(result).isEqualTo(Outcome.Failure(LedgerError.PersonNotFound))
    }

    @Test
    fun `optional fields are saved and text is cleaned`() = runTest {
        val person = addPerson()
        val id = ledger.addDebt(
            DebtDraft(
                personId = person, direction = Direction.BORROWED, amountMinor = 1_500, currency = "usd",
                transactionDate = today, dueDate = today.plusDays(14), description = "  বাজার  ",
                category = Category.FAMILY, notes = "  ",
            ),
        ).value()
        val debt = detail(id).summary.debt
        assertThat(debt.amount.currency).isEqualTo("USD")
        assertThat(debt.description).isEqualTo("বাজার")
        assertThat(debt.notes).isNull()
        assertThat(debt.category).isEqualTo(Category.FAMILY)
        assertThat(debt.dueDate).isEqualTo(today.plusDays(14))
    }

    @Test
    fun `overdue is derived from the due date`() = runTest {
        val debt = addDebt(addPerson(), dueDate = today.minusDays(1))
        assertThat(detail(debt).summary.status(today)).isEqualTo(DebtStatus.OVERDUE)
        repay(debt, 100_000)
        assertThat(detail(debt).summary.status(today)).isEqualTo(DebtStatus.SETTLED)
    }

    @Test
    fun `currencies stay separate in totals`() = runTest {
        val person = addPerson()
        addDebt(person, amountMinor = 100_000, currency = "BDT")
        addDebt(person, amountMinor = 5_000, currency = "USD")
        val totals = BalanceCalculator.totals(summaries(), preferredCurrency = "BDT")
        assertThat(totals.map { it.currency to it.toReceiveMinor }).containsExactly("BDT" to 100_000L, "USD" to 5_000L).inOrder()
    }

    // ---- Editing ----

    @Test
    fun `editing a debt keeps repayments and respects what was repaid`() = runTest {
        val person = addPerson()
        val debt = addDebt(person, amountMinor = 100_000, transactionDate = today.minusDays(30))
        repay(debt, 60_000, date = today.minusDays(10))

        val tooSmall = ledger.updateDebt(debt, DebtDraft(person, Direction.LENT, 50_000, "BDT", today.minusDays(30)))
        assertThat(tooSmall).isEqualTo(Outcome.Failure(LedgerError.Invalid(Field.AMOUNT, Reason.BELOW_REPAID)))

        val lockedCurrency = ledger.updateDebt(debt, DebtDraft(person, Direction.LENT, 100_000, "USD", today.minusDays(30)))
        assertThat(lockedCurrency).isEqualTo(Outcome.Failure(LedgerError.Invalid(Field.CURRENCY, Reason.LOCKED_BY_REPAYMENTS)))

        val lateDate = ledger.updateDebt(debt, DebtDraft(person, Direction.LENT, 100_000, "BDT", today.minusDays(5)))
        assertThat(lateDate).isEqualTo(Outcome.Failure(LedgerError.Invalid(Field.TRANSACTION_DATE, Reason.AFTER_FIRST_REPAYMENT)))

        ledger.updateDebt(debt, DebtDraft(person, Direction.LENT, 150_000, "BDT", today.minusDays(30), description = "edited")).value()
        val edited = detail(debt)
        assertThat(edited.summary.debt.amount.minor).isEqualTo(150_000)
        assertThat(edited.summary.debt.description).isEqualTo("edited")
        assertThat(edited.summary.remainingMinor).isEqualTo(90_000)
        assertThat(edited.repayments).hasSize(1)
    }

    @Test
    fun `a debt can move to another existing person`() = runTest {
        val first = addPerson("A")
        val second = addPerson("B")
        val debt = addDebt(first)
        val draft = DebtDraft(second, Direction.LENT, 100_000, "BDT", today.minusDays(30))
        ledger.updateDebt(debt, draft).value()
        assertThat(detail(debt).summary.personName).isEqualTo("B")
        assertThat(ledger.updateDebt(debt, draft.copy(personId = "missing"))).isEqualTo(Outcome.Failure(LedgerError.PersonNotFound))
        assertThat(ledger.updateDebt("missing", draft)).isEqualTo(Outcome.Failure(LedgerError.DebtNotFound))
    }

    @Test
    fun `editing a repayment checks the other repayments`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 100_000)
        repay(debt, 50_000)
        val second = repay(debt, 20_000)

        val over = ledger.updateRepayment(second, RepaymentDraft(debt, 50_001, today))
        assertThat(over).isEqualTo(Outcome.Failure(LedgerError.Invalid(Field.AMOUNT, Reason.EXCEEDS_REMAINING)))

        ledger.updateRepayment(second, RepaymentDraft(debt, 50_000, today, RepaymentMethod.BKASH, " bKash ")).value()
        val updated = detail(debt)
        assertThat(updated.summary.isSettled).isTrue()
        assertThat(updated.repayments.first { it.id == second }.method).isEqualTo(RepaymentMethod.BKASH)
        assertThat(updated.repayments.first { it.id == second }.note).isEqualTo("bKash")
        assertThat(ledger.updateRepayment("missing", RepaymentDraft(debt, 1, today)))
            .isEqualTo(Outcome.Failure(LedgerError.RepaymentNotFound))
    }

    // ---- Delete, undo, archive ----

    @Test
    fun `deleting a repayment reopens a settled debt and undo restores it`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 100_000)
        repay(debt, 40_000)
        val last = repay(debt, 60_000)
        ledger.setDebtArchived(debt, true).value()

        ledger.deleteRepayment(last).value()
        assertThat(detail(debt).summary.status(today)).isEqualTo(DebtStatus.PARTIALLY_PAID)
        assertThat(detail(debt).summary.debt.isArchived).isFalse()

        ledger.restoreRepayment(last).value()
        assertThat(detail(debt).summary.status(today)).isEqualTo(DebtStatus.SETTLED)
        assertThat(ledger.deleteRepayment("missing")).isEqualTo(Outcome.Failure(LedgerError.RepaymentNotFound))
    }

    @Test
    fun `undoing a repayment delete cannot create an overpayment`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 100_000)
        val first = repay(debt, 70_000)
        ledger.deleteRepayment(first).value()
        repay(debt, 50_000)

        val result = ledger.restoreRepayment(first)

        assertThat(result).isEqualTo(Outcome.Failure(LedgerError.Invalid(Field.AMOUNT, Reason.EXCEEDS_REMAINING)))
        assertThat(detail(debt).summary.remainingMinor).isEqualTo(50_000)
    }

    @Test
    fun `deleting a debt hides it and undo brings it back with its repayments`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 100_000)
        repay(debt, 10_000)

        ledger.deleteDebt(debt).value()
        assertThat(summaries()).isEmpty()
        assertThat(ledger.observeDebtDetail(debt).first()).isNull()
        assertThat(ledger.addRepayment(RepaymentDraft(debt, 1, today))).isEqualTo(Outcome.Failure(LedgerError.DebtNotFound))
        assertThat(ledger.deleteDebt(debt)).isEqualTo(Outcome.Failure(LedgerError.DebtNotFound))

        ledger.restoreDebt(debt).value()
        assertThat(detail(debt).summary.remainingMinor).isEqualTo(90_000)
        assertThat(ledger.restoreDebt(debt)).isEqualTo(Outcome.Failure(LedgerError.DebtNotFound))
    }

    @Test
    fun `only settled debts can be archived`() = runTest {
        val debt = addDebt(addPerson(), amountMinor = 100_000)
        assertThat(ledger.setDebtArchived(debt, true)).isEqualTo(Outcome.Failure(LedgerError.DebtNotSettled))
        repay(debt, 100_000)
        ledger.setDebtArchived(debt, true).value()
        assertThat(detail(debt).summary.debt.isArchived).isTrue()
        ledger.setDebtArchived(debt, false).value()
        assertThat(detail(debt).summary.debt.isArchived).isFalse()
        assertThat(ledger.setDebtArchived("missing", true)).isEqualTo(Outcome.Failure(LedgerError.DebtNotFound))
    }

    @Test
    fun `raising the amount of an archived debt brings it back`() = runTest {
        val person = addPerson()
        val debt = addDebt(person, amountMinor = 100_000)
        repay(debt, 100_000)
        ledger.setDebtArchived(debt, true).value()
        ledger.updateDebt(debt, DebtDraft(person, Direction.LENT, 120_000, "BDT", today.minusDays(30))).value()
        assertThat(detail(debt).summary.debt.isArchived).isFalse()
    }

    @Test
    fun `purge permanently removes only old deleted records`() = runTest {
        val person = addPerson()
        val oldDebt = addDebt(person)
        val keptDebt = addDebt(person)
        val oldRepayment = repay(keptDebt, 1_000)
        ledger.deleteDebt(oldDebt).value()
        ledger.deleteRepayment(oldRepayment).value()

        ledger.purgeDeleted(olderThan = Instant.ofEpochMilli(time.nowMillis + 1))

        assertThat(ledger.restoreDebt(oldDebt)).isEqualTo(Outcome.Failure(LedgerError.DebtNotFound))
        assertThat(ledger.restoreRepayment(oldRepayment)).isEqualTo(Outcome.Failure(LedgerError.RepaymentNotFound))
        assertThat(summaries().map { it.debt.id }).containsExactly(keptDebt)
    }

    @Test
    fun `lists update automatically when data changes`() = runTest {
        val person = addPerson()
        val debt = addDebt(person, amountMinor = 100_000)
        val flow = ledger.observeDebtSummaries()
        assertThat(flow.first().single().repaidMinor).isEqualTo(0)
        repay(debt, 25_000)
        assertThat(flow.first().single().repaidMinor).isEqualTo(25_000)
    }
}
