package com.devzakaria.dharerhisab.data.db

import com.devzakaria.dharerhisab.domain.model.Category
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.RepaymentMethod
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class LedgerConvertersTest {
    private val converters = LedgerConverters()

    @Test
    fun `stored keys are stable`() {
        // These strings are in users' databases and backups. Changing them would break old data.
        assertThat(Direction.entries.map { it.key }).containsExactly("lent", "borrowed")
        assertThat(Category.entries.map { it.key })
            .containsExactly("family", "personal", "business", "medical", "education", "emergency", "other")
        assertThat(RepaymentMethod.entries.map { it.key })
            .containsExactly("cash", "bkash", "nagad", "rocket", "bank", "other")
    }

    @Test
    fun `round trips and unknown values`() {
        Direction.entries.forEach { assertThat(converters.keyToDirection(converters.directionToKey(it))).isEqualTo(it) }
        Category.entries.forEach { assertThat(converters.keyToCategory(converters.categoryToKey(it))).isEqualTo(it) }
        RepaymentMethod.entries.forEach { assertThat(converters.keyToMethod(converters.methodToKey(it))).isEqualTo(it) }
        assertThat(converters.keyToCategory(null)).isNull()
        assertThat(converters.keyToMethod(null)).isNull()
        assertThat(converters.categoryToKey(null)).isNull()
        assertThat(converters.methodToKey(null)).isNull()
        assertThat(converters.keyToCategory("future-category")).isEqualTo(Category.OTHER)
        assertThat(converters.keyToMethod("future-wallet")).isEqualTo(RepaymentMethod.OTHER)
        assertThrows(IllegalStateException::class.java) { converters.keyToDirection("gift") }
    }
}
