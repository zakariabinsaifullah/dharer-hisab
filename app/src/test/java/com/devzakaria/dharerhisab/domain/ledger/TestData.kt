package com.devzakaria.dharerhisab.domain.ledger

import com.devzakaria.dharerhisab.domain.model.Debt
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.Money
import java.time.Instant
import java.time.LocalDate

internal val TODAY: LocalDate = LocalDate.of(2026, 12, 15)

internal fun debt(
    amountMinor: Long = 100_000,
    currency: String = "BDT",
    direction: Direction = Direction.LENT,
    transactionDate: LocalDate = TODAY.minusDays(30),
    dueDate: LocalDate? = null,
    id: String = "debt-1",
) = Debt(
    id = id,
    personId = "person-1",
    direction = direction,
    amount = Money(amountMinor, currency),
    transactionDate = transactionDate,
    dueDate = dueDate,
    description = null,
    category = null,
    notes = null,
    isArchived = false,
    createdAt = Instant.EPOCH,
    updatedAt = Instant.EPOCH,
)

internal fun summary(
    amountMinor: Long,
    repaidMinor: Long = 0,
    currency: String = "BDT",
    direction: Direction = Direction.LENT,
    dueDate: LocalDate? = null,
) = DebtSummary(
    debt = debt(amountMinor = amountMinor, currency = currency, direction = direction, dueDate = dueDate),
    personName = "Rahim",
    personArchived = false,
    repaidMinor = repaidMinor,
)
