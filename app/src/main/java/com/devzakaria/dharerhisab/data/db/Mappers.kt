package com.devzakaria.dharerhisab.data.db

import com.devzakaria.dharerhisab.domain.ledger.RepaymentActivity
import com.devzakaria.dharerhisab.domain.model.Debt
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.domain.model.Person
import com.devzakaria.dharerhisab.domain.model.Repayment
import java.time.Instant
import java.time.LocalDate

internal fun LocalDate.toEpochDayLong(): Long = toEpochDay()

internal fun Long.toLocalDate(): LocalDate = LocalDate.ofEpochDay(this)

internal fun Long.toInstant(): Instant = Instant.ofEpochMilli(this)

internal fun PersonEntity.toDomain() = Person(
    id = id,
    name = name,
    phone = phone,
    email = email,
    photoPath = photoPath,
    notes = notes,
    isArchived = isArchived,
    createdAt = createdAt.toInstant(),
    updatedAt = updatedAt.toInstant(),
)

internal fun DebtEntity.toDomain() = Debt(
    id = id,
    personId = personId,
    direction = direction,
    amount = Money(amountMinor, currencyCode),
    transactionDate = transactionDate.toLocalDate(),
    dueDate = dueDate?.toLocalDate(),
    description = description,
    category = category,
    notes = notes,
    isArchived = isArchived,
    createdAt = createdAt.toInstant(),
    updatedAt = updatedAt.toInstant(),
)

internal fun RepaymentEntity.toDomain() = Repayment(
    id = id,
    debtId = debtId,
    amountMinor = amountMinor,
    date = date.toLocalDate(),
    method = method,
    note = note,
    createdAt = createdAt.toInstant(),
    updatedAt = updatedAt.toInstant(),
)

internal fun DebtSummaryRow.toDomain() = DebtSummary(
    debt = debt.toDomain(),
    personName = personName,
    personArchived = personArchived,
    repaidMinor = repaidMinor,
)

internal fun RepaymentActivityRow.toDomain() = RepaymentActivity(
    repayment = repayment.toDomain(),
    personName = personName,
    direction = direction,
    currency = currency,
)
