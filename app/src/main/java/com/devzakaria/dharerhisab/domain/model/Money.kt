package com.devzakaria.dharerhisab.domain.model

/**
 * An exact amount of money: [minor] units (for example poisha for BDT) of [currency] (ISO 4217 code).
 * Money is never stored or calculated as Double or Float.
 */
data class Money(val minor: Long, val currency: String)
