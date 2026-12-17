package com.devzakaria.dharerhisab.data.db

import androidx.room.TypeConverter
import com.devzakaria.dharerhisab.domain.model.Category
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.RepaymentMethod

/** Enums are stored by their stable keys, never by name or position. */
class LedgerConverters {
    @TypeConverter fun directionToKey(value: Direction): String = value.key

    @TypeConverter fun keyToDirection(key: String): Direction = Direction.fromKey(key)

    @TypeConverter fun categoryToKey(value: Category?): String? = value?.key

    @TypeConverter fun keyToCategory(key: String?): Category? = key?.let(Category::fromKey)

    @TypeConverter fun methodToKey(value: RepaymentMethod?): String? = value?.key

    @TypeConverter fun keyToMethod(key: String?): RepaymentMethod? = key?.let(RepaymentMethod::fromKey)
}
