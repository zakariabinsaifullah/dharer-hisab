package com.devzakaria.dharerhisab.domain.money

/** Converts between Bangla digits (০-৯) and ASCII digits (0-9). Other characters are unchanged. */
object Digits {
    private const val BANGLA_ZERO = '০'
    private const val BANGLA_NINE = '৯'

    fun toLatin(text: String): String = buildString(text.length) {
        for (c in text) append(if (c in BANGLA_ZERO..BANGLA_NINE) '0' + (c - BANGLA_ZERO) else c)
    }

    fun toBangla(text: String): String = buildString(text.length) {
        for (c in text) append(if (c in '0'..'9') BANGLA_ZERO + (c - '0') else c)
    }
}
