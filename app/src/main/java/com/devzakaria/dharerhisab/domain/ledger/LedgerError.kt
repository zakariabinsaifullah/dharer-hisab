package com.devzakaria.dharerhisab.domain.ledger

/** The form field an error belongs to, so the UI can show the message next to it. */
enum class Field {
    PERSON, NAME, PHONE, EMAIL, DIRECTION, AMOUNT, CURRENCY,
    TRANSACTION_DATE, DUE_DATE, REPAYMENT_DATE, DESCRIPTION, NOTES,
}

/** Why a value was rejected. The UI turns each one into a translated message. */
enum class Reason {
    REQUIRED,
    TOO_LONG,
    INVALID_FORMAT,
    NOT_POSITIVE,
    TOO_LARGE,
    TOO_MANY_DECIMALS,
    UNSUPPORTED,
    IN_FUTURE,
    BEFORE_TRANSACTION_DATE,
    AFTER_FIRST_REPAYMENT,
    EXCEEDS_REMAINING,
    BELOW_REPAID,
    LOCKED_BY_REPAYMENTS,
}

sealed interface LedgerError {
    data class Invalid(val field: Field, val reason: Reason) : LedgerError
    data object PersonNotFound : LedgerError
    data object DebtNotFound : LedgerError
    data object RepaymentNotFound : LedgerError

    /** A person can only be deleted when they have no records. Archive them instead. */
    data object PersonHasRecords : LedgerError

    /** Only settled debts can be archived, so money still owed never disappears from view. */
    data object DebtNotSettled : LedgerError
}

/** Result of a write. On failure nothing was saved. */
sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val errors: List<LedgerError>) : Outcome<Nothing> {
        constructor(error: LedgerError) : this(listOf(error))
    }
}
