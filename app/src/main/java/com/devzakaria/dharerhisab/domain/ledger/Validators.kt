package com.devzakaria.dharerhisab.domain.ledger

import com.devzakaria.dharerhisab.domain.model.Debt
import com.devzakaria.dharerhisab.domain.model.DebtDraft
import com.devzakaria.dharerhisab.domain.model.PersonDraft
import com.devzakaria.dharerhisab.domain.model.RepaymentDraft
import com.devzakaria.dharerhisab.domain.money.Currencies
import com.devzakaria.dharerhisab.domain.money.Digits
import java.time.LocalDate

object Limits {
    const val NAME = 100
    const val PHONE = 30
    const val EMAIL = 254
    const val DESCRIPTION = 200
    const val NOTES = 2000
    const val REPAYMENT_NOTE = 500
}

private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

private fun MutableList<LedgerError.Invalid>.checkLength(value: String?, max: Int, field: Field) {
    if (value != null && value.length > max) add(LedgerError.Invalid(field, Reason.TOO_LONG))
}

object PersonValidator {
    private val PHONE = Regex("""^\+?[0-9 ()\-]+$""")
    private val EMAIL = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")

    /** Trims text, turns blank into null and stores phone digits as ASCII. */
    fun normalize(draft: PersonDraft): PersonDraft = PersonDraft(
        name = draft.name.trim().replace(Regex("\\s+"), " "),
        phone = draft.phone.clean()?.let(Digits::toLatin),
        email = draft.email.clean(),
        notes = draft.notes.clean(),
    )

    fun validate(draft: PersonDraft): List<LedgerError.Invalid> = buildList {
        if (draft.name.isBlank()) add(LedgerError.Invalid(Field.NAME, Reason.REQUIRED))
        checkLength(draft.name, Limits.NAME, Field.NAME)

        draft.phone?.let { phone ->
            val digitCount = phone.count { it.isDigit() }
            when {
                phone.length > Limits.PHONE -> add(LedgerError.Invalid(Field.PHONE, Reason.TOO_LONG))
                !PHONE.matches(phone) || digitCount !in 5..15 ->
                    add(LedgerError.Invalid(Field.PHONE, Reason.INVALID_FORMAT))
            }
        }
        draft.email?.let { email ->
            when {
                email.length > Limits.EMAIL -> add(LedgerError.Invalid(Field.EMAIL, Reason.TOO_LONG))
                !EMAIL.matches(email) -> add(LedgerError.Invalid(Field.EMAIL, Reason.INVALID_FORMAT))
            }
        }
        checkLength(draft.notes, Limits.NOTES, Field.NOTES)
    }
}

/** What is already recorded against a debt, needed to validate an edit. */
data class ExistingDebtState(
    val debt: Debt,
    val repaidMinor: Long,
    val repaymentCount: Int,
    val firstRepaymentDate: LocalDate?,
)

object DebtValidator {

    fun normalize(draft: DebtDraft): DebtDraft = draft.copy(
        personId = draft.personId.trim(),
        currency = draft.currency.trim().uppercase(),
        description = draft.description.clean(),
        notes = draft.notes.clean(),
    )

    fun validate(draft: DebtDraft, today: LocalDate, existing: ExistingDebtState? = null): List<LedgerError.Invalid> =
        buildList {
            if (draft.personId.isBlank()) add(LedgerError.Invalid(Field.PERSON, Reason.REQUIRED))

            val currencyOk = Currencies.isSupported(draft.currency)
            if (!currencyOk) add(LedgerError.Invalid(Field.CURRENCY, Reason.UNSUPPORTED))

            when {
                draft.amountMinor <= 0L -> add(LedgerError.Invalid(Field.AMOUNT, Reason.NOT_POSITIVE))
                currencyOk && draft.amountMinor > Currencies.maxMinor(draft.currency) ->
                    add(LedgerError.Invalid(Field.AMOUNT, Reason.TOO_LARGE))
            }

            if (draft.transactionDate.isAfter(today)) {
                add(LedgerError.Invalid(Field.TRANSACTION_DATE, Reason.IN_FUTURE))
            }
            if (draft.dueDate != null && draft.dueDate.isBefore(draft.transactionDate)) {
                add(LedgerError.Invalid(Field.DUE_DATE, Reason.BEFORE_TRANSACTION_DATE))
            }
            checkLength(draft.description, Limits.DESCRIPTION, Field.DESCRIPTION)
            checkLength(draft.notes, Limits.NOTES, Field.NOTES)

            if (existing != null) addEditErrors(draft, existing)
        }

    private fun MutableList<LedgerError.Invalid>.addEditErrors(draft: DebtDraft, existing: ExistingDebtState) {
        if (draft.amountMinor > 0L && draft.amountMinor < existing.repaidMinor) {
            add(LedgerError.Invalid(Field.AMOUNT, Reason.BELOW_REPAID))
        }
        if (existing.repaymentCount > 0) {
            if (draft.currency != existing.debt.amount.currency) {
                add(LedgerError.Invalid(Field.CURRENCY, Reason.LOCKED_BY_REPAYMENTS))
            }
            if (draft.direction != existing.debt.direction) {
                add(LedgerError.Invalid(Field.DIRECTION, Reason.LOCKED_BY_REPAYMENTS))
            }
        }
        val firstRepayment = existing.firstRepaymentDate
        if (firstRepayment != null && draft.transactionDate.isAfter(firstRepayment)) {
            add(LedgerError.Invalid(Field.TRANSACTION_DATE, Reason.AFTER_FIRST_REPAYMENT))
        }
    }
}

object RepaymentValidator {

    fun normalize(draft: RepaymentDraft): RepaymentDraft = draft.copy(note = draft.note.clean())

    /**
     * @param repaidByOthersMinor total of the debt's other repayments (excluding the one being edited).
     */
    fun validate(
        draft: RepaymentDraft,
        today: LocalDate,
        debt: Debt,
        repaidByOthersMinor: Long,
    ): List<LedgerError.Invalid> = buildList {
        val remaining = BalanceCalculator.remaining(debt.amount.minor, repaidByOthersMinor)
        when {
            draft.amountMinor <= 0L -> add(LedgerError.Invalid(Field.AMOUNT, Reason.NOT_POSITIVE))
            draft.amountMinor > remaining -> add(LedgerError.Invalid(Field.AMOUNT, Reason.EXCEEDS_REMAINING))
        }
        if (draft.date.isAfter(today)) add(LedgerError.Invalid(Field.REPAYMENT_DATE, Reason.IN_FUTURE))
        if (draft.date.isBefore(debt.transactionDate)) {
            add(LedgerError.Invalid(Field.REPAYMENT_DATE, Reason.BEFORE_TRANSACTION_DATE))
        }
        checkLength(draft.note, Limits.REPAYMENT_NOTE, Field.NOTES)
    }
}
