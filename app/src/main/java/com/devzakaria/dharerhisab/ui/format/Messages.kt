package com.devzakaria.dharerhisab.ui.format

import androidx.annotation.StringRes
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.Field
import com.devzakaria.dharerhisab.domain.ledger.LedgerError
import com.devzakaria.dharerhisab.domain.ledger.Reason
import com.devzakaria.dharerhisab.domain.model.Category
import com.devzakaria.dharerhisab.domain.model.DebtStatus
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.RepaymentMethod

@StringRes
fun Reason.messageRes(field: Field): Int = when (this) {
    Reason.REQUIRED -> if (field == Field.PERSON) R.string.error_person_required else R.string.error_required
    Reason.TOO_LONG -> R.string.error_too_long
    Reason.INVALID_FORMAT -> when (field) {
        Field.PHONE -> R.string.error_phone_invalid
        Field.EMAIL -> R.string.error_email_invalid
        else -> R.string.error_amount_invalid
    }
    Reason.NOT_POSITIVE -> R.string.error_amount_not_positive
    Reason.TOO_LARGE -> R.string.error_amount_too_large
    Reason.TOO_MANY_DECIMALS -> R.string.error_amount_decimals
    Reason.UNSUPPORTED -> R.string.error_currency_unsupported
    Reason.IN_FUTURE -> R.string.error_date_future
    Reason.BEFORE_TRANSACTION_DATE ->
        if (field == Field.DUE_DATE) R.string.error_due_before_date else R.string.error_repayment_before_date
    Reason.AFTER_FIRST_REPAYMENT -> R.string.error_date_after_repayment
    Reason.EXCEEDS_REMAINING -> R.string.error_exceeds_remaining
    Reason.BELOW_REPAID -> R.string.error_below_repaid
    Reason.LOCKED_BY_REPAYMENTS -> R.string.error_locked_by_repayments
}

@StringRes
fun LedgerError.messageRes(): Int = when (this) {
    is LedgerError.Invalid -> reason.messageRes(field)
    LedgerError.PersonNotFound -> R.string.error_person_not_found
    LedgerError.DebtNotFound -> R.string.error_debt_not_found
    LedgerError.RepaymentNotFound -> R.string.error_repayment_not_found
    LedgerError.PersonHasRecords -> R.string.error_person_has_records
    LedgerError.DebtNotSettled -> R.string.error_debt_not_settled
}

/** Splits errors into per-field messages and one general message (the first non-field error). */
data class FormErrors(val fields: Map<Field, Int> = emptyMap(), @param:StringRes val general: Int? = null) {
    companion object {
        fun from(errors: List<LedgerError>): FormErrors = FormErrors(
            fields = errors.filterIsInstance<LedgerError.Invalid>()
                .associate { it.field to it.reason.messageRes(it.field) },
            general = errors.firstOrNull { it !is LedgerError.Invalid }?.messageRes(),
        )
    }
}

@StringRes
fun Direction.labelRes(): Int = when (this) {
    Direction.LENT -> R.string.direction_lent
    Direction.BORROWED -> R.string.direction_borrowed
}

@StringRes
fun DebtStatus.labelRes(): Int = when (this) {
    DebtStatus.ACTIVE -> R.string.status_active
    DebtStatus.PARTIALLY_PAID -> R.string.status_partially_paid
    DebtStatus.OVERDUE -> R.string.status_overdue
    DebtStatus.SETTLED -> R.string.status_settled
}

@StringRes
fun Category.labelRes(): Int = when (this) {
    Category.FAMILY -> R.string.category_family
    Category.PERSONAL -> R.string.category_personal
    Category.BUSINESS -> R.string.category_business
    Category.MEDICAL -> R.string.category_medical
    Category.EDUCATION -> R.string.category_education
    Category.EMERGENCY -> R.string.category_emergency
    Category.OTHER -> R.string.category_other
}

@StringRes
fun RepaymentMethod.labelRes(): Int = when (this) {
    RepaymentMethod.CASH -> R.string.method_cash
    RepaymentMethod.BKASH -> R.string.method_bkash
    RepaymentMethod.NAGAD -> R.string.method_nagad
    RepaymentMethod.ROCKET -> R.string.method_rocket
    RepaymentMethod.BANK -> R.string.method_bank
    RepaymentMethod.OTHER -> R.string.method_other
}
