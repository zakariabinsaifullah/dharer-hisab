package com.devzakaria.dharerhisab.domain.ledger

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Source of "now" and "today", replaced by a fixed clock in tests. */
interface TimeProvider {
    fun now(): Instant
    fun today(): LocalDate
}

/** Reads the zone on every call, so a time-zone change on the phone takes effect immediately. */
class SystemTimeProvider : TimeProvider {
    override fun now(): Instant = Instant.now()
    override fun today(): LocalDate = LocalDate.now(ZoneId.systemDefault())
}
