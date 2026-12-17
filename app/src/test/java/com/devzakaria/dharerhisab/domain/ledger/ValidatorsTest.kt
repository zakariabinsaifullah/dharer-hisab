package com.devzakaria.dharerhisab.domain.ledger

import com.devzakaria.dharerhisab.domain.model.DebtDraft
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.PersonDraft
import com.devzakaria.dharerhisab.domain.model.RepaymentDraft
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PersonValidatorTest {

    private fun errors(draft: PersonDraft) = PersonValidator.validate(PersonValidator.normalize(draft))

    @Test
    fun `a name is all that is required`() {
        assertThat(errors(PersonDraft("রহিম"))).isEmpty()
        assertThat(errors(PersonDraft("   "))).containsExactly(LedgerError.Invalid(Field.NAME, Reason.REQUIRED))
    }

    @Test
    fun `normalising trims text, collapses spaces and converts bangla phone digits`() {
        val clean = PersonValidator.normalize(PersonDraft("  Abdul   Karim ", phone = " ০১৭১২-৩৪৫৬৭৮ ", email = " ", notes = ""))
        assertThat(clean).isEqualTo(PersonDraft("Abdul Karim", phone = "01712-345678", email = null, notes = null))
    }

    @Test
    fun `phone numbers are checked loosely`() {
        listOf("+8801712345678", "01712 345678", "(02) 9876543").forEach {
            assertThat(errors(PersonDraft("A", phone = it))).isEmpty()
        }
        assertThat(errors(PersonDraft("A", phone = "123"))).containsExactly(LedgerError.Invalid(Field.PHONE, Reason.INVALID_FORMAT))
        assertThat(errors(PersonDraft("A", phone = "call me"))).containsExactly(LedgerError.Invalid(Field.PHONE, Reason.INVALID_FORMAT))
        assertThat(errors(PersonDraft("A", phone = "1".repeat(31)))).containsExactly(LedgerError.Invalid(Field.PHONE, Reason.TOO_LONG))
    }

    @Test
    fun `email format and lengths`() {
        assertThat(errors(PersonDraft("A", email = "a@b.co"))).isEmpty()
        assertThat(errors(PersonDraft("A", email = "not-an-email"))).containsExactly(LedgerError.Invalid(Field.EMAIL, Reason.INVALID_FORMAT))
        assertThat(errors(PersonDraft("A", email = "a".repeat(250) + "@b.co"))).containsExactly(LedgerError.Invalid(Field.EMAIL, Reason.TOO_LONG))
        assertThat(errors(PersonDraft("A".repeat(101)))).containsExactly(LedgerError.Invalid(Field.NAME, Reason.TOO_LONG))
        assertThat(errors(PersonDraft("A", notes = "n".repeat(2001)))).containsExactly(LedgerError.Invalid(Field.NOTES, Reason.TOO_LONG))
    }
}

class DebtValidatorTest {

    private fun draft(
        amountMinor: Long = 100_000,
        currency: String = "BDT",
        direction: Direction = Direction.LENT,
        transactionDate: java.time.LocalDate = TODAY.minusDays(10),
        dueDate: java.time.LocalDate? = null,
        personId: String = "person-1",
    ) = DebtDraft(personId, direction, amountMinor, currency, transactionDate, dueDate)

    private fun errors(d: DebtDraft, existing: ExistingDebtState? = null) =
        DebtValidator.validate(DebtValidator.normalize(d), TODAY, existing)

    private fun invalid(field: Field, reason: Reason) = LedgerError.Invalid(field, reason)

    @Test
    fun `a complete new record is valid`() {
        assertThat(errors(draft(dueDate = TODAY.plusDays(30)))).isEmpty()
        assertThat(errors(draft(transactionDate = TODAY, dueDate = TODAY))).isEmpty()
    }

    @Test
    fun `required fields and amount limits`() {
        assertThat(errors(draft(personId = " "))).containsExactly(invalid(Field.PERSON, Reason.REQUIRED))
        assertThat(errors(draft(amountMinor = 0))).containsExactly(invalid(Field.AMOUNT, Reason.NOT_POSITIVE))
        assertThat(errors(draft(amountMinor = -5))).containsExactly(invalid(Field.AMOUNT, Reason.NOT_POSITIVE))
        assertThat(errors(draft(amountMinor = 100_000_000_000_000))).containsExactly(invalid(Field.AMOUNT, Reason.TOO_LARGE))
        assertThat(errors(draft(currency = "XYZ"))).containsExactly(invalid(Field.CURRENCY, Reason.UNSUPPORTED))
    }

    @Test
    fun `currency code is normalised`() {
        assertThat(errors(draft(currency = " usd "))).isEmpty()
    }

    @Test
    fun `dates must make sense`() {
        assertThat(errors(draft(transactionDate = TODAY.plusDays(1)))).containsExactly(invalid(Field.TRANSACTION_DATE, Reason.IN_FUTURE))
        assertThat(errors(draft(dueDate = TODAY.minusDays(11))))
            .containsExactly(invalid(Field.DUE_DATE, Reason.BEFORE_TRANSACTION_DATE))
    }

    @Test
    fun `text length limits`() {
        val long = DebtDraft("p", Direction.LENT, 1, "BDT", TODAY, description = "d".repeat(201), notes = "n".repeat(2001))
        assertThat(errors(long)).containsExactly(
            invalid(Field.DESCRIPTION, Reason.TOO_LONG),
            invalid(Field.NOTES, Reason.TOO_LONG),
        )
    }

    @Test
    fun `editing cannot go below what was already repaid`() {
        val existing = ExistingDebtState(debt(), repaidMinor = 60_000, repaymentCount = 2, firstRepaymentDate = TODAY.minusDays(5))
        assertThat(errors(draft(amountMinor = 59_999), existing)).containsExactly(invalid(Field.AMOUNT, Reason.BELOW_REPAID))
        assertThat(errors(draft(amountMinor = 60_000), existing)).isEmpty()
    }

    @Test
    fun `currency and direction are locked once there are repayments`() {
        val existing = ExistingDebtState(debt(), repaidMinor = 1, repaymentCount = 1, firstRepaymentDate = TODAY.minusDays(5))
        assertThat(errors(draft(currency = "USD", direction = Direction.BORROWED), existing)).containsExactly(
            invalid(Field.CURRENCY, Reason.LOCKED_BY_REPAYMENTS),
            invalid(Field.DIRECTION, Reason.LOCKED_BY_REPAYMENTS),
        )
        val noRepayments = existing.copy(repaidMinor = 0, repaymentCount = 0, firstRepaymentDate = null)
        assertThat(errors(draft(currency = "USD", direction = Direction.BORROWED), noRepayments)).isEmpty()
    }

    @Test
    fun `transaction date cannot move after the first repayment`() {
        val existing = ExistingDebtState(debt(), repaidMinor = 1, repaymentCount = 1, firstRepaymentDate = TODAY.minusDays(5))
        assertThat(errors(draft(transactionDate = TODAY.minusDays(4)), existing))
            .containsExactly(invalid(Field.TRANSACTION_DATE, Reason.AFTER_FIRST_REPAYMENT))
        assertThat(errors(draft(transactionDate = TODAY.minusDays(5)), existing)).isEmpty()
    }
}

class RepaymentValidatorTest {

    private val loan = debt(amountMinor = 100_000, transactionDate = TODAY.minusDays(10))

    private fun errors(amount: Long, date: java.time.LocalDate = TODAY, repaidByOthers: Long = 0, note: String? = null) =
        RepaymentValidator.validate(
            RepaymentValidator.normalize(RepaymentDraft("debt-1", amount, date, note = note)),
            TODAY,
            loan,
            repaidByOthers,
        )

    @Test
    fun `partial and exact full repayments are valid`() {
        assertThat(errors(1)).isEmpty()
        assertThat(errors(40_000, repaidByOthers = 60_000)).isEmpty()
    }

    @Test
    fun `overpayment is rejected`() {
        assertThat(errors(100_001)).containsExactly(LedgerError.Invalid(Field.AMOUNT, Reason.EXCEEDS_REMAINING))
        assertThat(errors(40_001, repaidByOthers = 60_000)).containsExactly(LedgerError.Invalid(Field.AMOUNT, Reason.EXCEEDS_REMAINING))
        assertThat(errors(1, repaidByOthers = 100_000)).containsExactly(LedgerError.Invalid(Field.AMOUNT, Reason.EXCEEDS_REMAINING))
    }

    @Test
    fun `zero and negative are rejected`() {
        assertThat(errors(0)).containsExactly(LedgerError.Invalid(Field.AMOUNT, Reason.NOT_POSITIVE))
        assertThat(errors(-1)).containsExactly(LedgerError.Invalid(Field.AMOUNT, Reason.NOT_POSITIVE))
    }

    @Test
    fun `repayment date must be between the loan date and today`() {
        assertThat(errors(1, date = TODAY.plusDays(1))).containsExactly(LedgerError.Invalid(Field.REPAYMENT_DATE, Reason.IN_FUTURE))
        assertThat(errors(1, date = TODAY.minusDays(11)))
            .containsExactly(LedgerError.Invalid(Field.REPAYMENT_DATE, Reason.BEFORE_TRANSACTION_DATE))
        assertThat(errors(1, date = TODAY.minusDays(10))).isEmpty()
    }

    @Test
    fun `note is trimmed and limited`() {
        assertThat(RepaymentValidator.normalize(RepaymentDraft("d", 1, TODAY, note = "  ")).note).isNull()
        assertThat(errors(1, note = "n".repeat(501))).containsExactly(LedgerError.Invalid(Field.NOTES, Reason.TOO_LONG))
    }
}
