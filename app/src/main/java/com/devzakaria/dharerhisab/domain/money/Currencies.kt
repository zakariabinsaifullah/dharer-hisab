package com.devzakaria.dharerhisab.domain.money

import java.util.Currency

object Currencies {
    const val DEFAULT = "BDT"

    /** Largest amount accepted, in whole units (999,999,999,999). Keeps every sum far from Long overflow. */
    const val MAX_MAJOR_UNITS = 999_999_999_999L

    /**
     * Currencies offered in the app: BDT first, then currencies common among Bangladeshis abroad.
     * Includes 0-decimal (JPY) and 3-decimal (KWD, OMR, BHD) currencies, which the money code handles.
     */
    val supported: List<String> = listOf(
        "BDT", "USD", "EUR", "GBP", "INR", "SAR", "AED", "QAR", "KWD",
        "OMR", "BHD", "MYR", "SGD", "JPY", "AUD", "CAD",
    )

    private val symbols = mapOf(
        "BDT" to "৳", "USD" to "$", "EUR" to "€", "GBP" to "£", "INR" to "₹", "JPY" to "¥",
    )

    fun isSupported(code: String): Boolean = code in supported

    /** Number of digits after the decimal point: BDT 2, JPY 0, KWD 3. */
    fun fractionDigits(code: String): Int = Currency.getInstance(code).defaultFractionDigits.coerceAtLeast(0)

    /** Minor units in one whole unit: 100 for BDT, 1 for JPY, 1000 for KWD. */
    fun minorPerMajor(code: String): Long {
        var factor = 1L
        repeat(fractionDigits(code)) { factor *= 10 }
        return factor
    }

    fun maxMinor(code: String): Long = (MAX_MAJOR_UNITS + 1) * minorPerMajor(code) - 1

    /** A one-character symbol where it is unambiguous, otherwise the ISO code (for example "SAR"). */
    fun symbol(code: String): String = symbols[code] ?: code
}
