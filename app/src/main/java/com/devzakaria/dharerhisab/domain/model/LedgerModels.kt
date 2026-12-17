package com.devzakaria.dharerhisab.domain.model

import java.time.Instant
import java.time.LocalDate

/** Stable keys are stored in the database and in backups. Never rename a key; add new entries instead. */
enum class Direction(val key: String) {
    /** I lent money: the other person needs to repay me. */
    LENT("lent"),

    /** I borrowed money: I need to repay the other person. */
    BORROWED("borrowed"),
    ;

    companion object {
        fun fromKey(key: String): Direction =
            entries.firstOrNull { it.key == key } ?: error("Unknown direction key: $key")
    }
}

enum class Category(val key: String) {
    FAMILY("family"),
    PERSONAL("personal"),
    BUSINESS("business"),
    MEDICAL("medical"),
    EDUCATION("education"),
    EMERGENCY("emergency"),
    OTHER("other"),
    ;

    companion object {
        /** Unknown keys (for example from a newer backup) become [OTHER] rather than failing. */
        fun fromKey(key: String): Category = entries.firstOrNull { it.key == key } ?: OTHER
    }
}

enum class RepaymentMethod(val key: String) {
    CASH("cash"),
    BKASH("bkash"),
    NAGAD("nagad"),
    ROCKET("rocket"),
    BANK("bank"),
    OTHER("other"),
    ;

    companion object {
        fun fromKey(key: String): RepaymentMethod = entries.firstOrNull { it.key == key } ?: OTHER
    }
}

/** Derived from amounts and dates every time; never stored. */
enum class DebtStatus { ACTIVE, PARTIALLY_PAID, OVERDUE, SETTLED }

data class Person(
    val id: String,
    val name: String,
    val phone: String?,
    val email: String?,
    val photoPath: String?,
    val notes: String?,
    val isArchived: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** The original record. Its [amount] is never replaced by the remaining balance. */
data class Debt(
    val id: String,
    val personId: String,
    val direction: Direction,
    val amount: Money,
    val transactionDate: LocalDate,
    val dueDate: LocalDate?,
    val description: String?,
    val category: Category?,
    val notes: String?,
    val isArchived: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** A repayment against one debt. Its currency is always the debt's currency. */
data class Repayment(
    val id: String,
    val debtId: String,
    val amountMinor: Long,
    val date: LocalDate,
    val method: RepaymentMethod?,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** A debt with its repaid total, ready for lists and the dashboard. */
data class DebtSummary(
    val debt: Debt,
    val personName: String,
    val personArchived: Boolean,
    val repaidMinor: Long,
) {
    val remainingMinor: Long get() = Math.subtractExact(debt.amount.minor, repaidMinor)
    val remaining: Money get() = Money(remainingMinor, debt.amount.currency)
    val isSettled: Boolean get() = remainingMinor == 0L
}

data class DebtDetail(
    val summary: DebtSummary,
    /** Newest first. */
    val repayments: List<Repayment>,
)

// Input for create and edit operations. Text is trimmed and blank text becomes null before saving.

data class PersonDraft(
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    val notes: String? = null,
)

data class DebtDraft(
    val personId: String,
    val direction: Direction,
    val amountMinor: Long,
    val currency: String,
    val transactionDate: LocalDate,
    val dueDate: LocalDate? = null,
    val description: String? = null,
    val category: Category? = null,
    val notes: String? = null,
)

data class RepaymentDraft(
    val debtId: String,
    val amountMinor: Long,
    val date: LocalDate,
    val method: RepaymentMethod? = null,
    val note: String? = null,
)
