package com.devzakaria.dharerhisab.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.devzakaria.dharerhisab.domain.model.Category
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.RepaymentMethod

// Storage rules: IDs are UUID strings; money is INTEGER minor units; calendar dates are INTEGER
// epoch days (so changing time zone never moves a date); timestamps are INTEGER epoch milliseconds.

@Entity(tableName = "people", indices = [Index("name")])
data class PersonEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String?,
    val email: String?,
    @ColumnInfo(name = "photo_path") val photoPath: String?,
    val notes: String?,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "debts",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("person_id"), Index("transaction_date"), Index("due_date")],
)
data class DebtEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    val direction: Direction,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "transaction_date") val transactionDate: Long,
    @ColumnInfo(name = "due_date") val dueDate: Long?,
    val description: String?,
    val category: Category?,
    val notes: String?,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "repayments",
    foreignKeys = [
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debt_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("debt_id")],
)
data class RepaymentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "debt_id") val debtId: String,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
    val date: Long,
    val method: RepaymentMethod?,
    val note: String?,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** A debt row plus its person's name and the total of its (not deleted) repayments. */
data class DebtSummaryRow(
    @Embedded val debt: DebtEntity,
    @ColumnInfo(name = "person_name") val personName: String,
    @ColumnInfo(name = "person_archived") val personArchived: Boolean,
    @ColumnInfo(name = "repaid_minor") val repaidMinor: Long,
)

data class RepaymentStats(
    @ColumnInfo(name = "total_minor") val totalMinor: Long,
    @ColumnInfo(name = "count") val count: Int,
    @ColumnInfo(name = "first_date") val firstDate: Long?,
)

/** A repayment with its record's direction, currency and person, for activity feeds. */
data class RepaymentActivityRow(
    @Embedded val repayment: RepaymentEntity,
    @ColumnInfo(name = "debt_direction") val direction: Direction,
    @ColumnInfo(name = "debt_currency") val currency: String,
    @ColumnInfo(name = "person_name") val personName: String,
)

/** Reminder settings for one record. Deleting the record deletes its reminder. */
@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debt_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ReminderEntity(
    @PrimaryKey @ColumnInfo(name = "debt_id") val debtId: String,
    @ColumnInfo(name = "days_before") val daysBefore: Int?,
    @ColumnInfo(name = "on_due_date") val onDueDate: Boolean,
    @ColumnInfo(name = "overdue_every_days") val overdueEveryDays: Int?,
    /** Epoch day of a one-off follow-up. */
    @ColumnInfo(name = "custom_date") val customDate: Long?,
    /** Epoch day a notification was last shown, so a record is never notified twice in a day. */
    @ColumnInfo(name = "last_notified") val lastNotified: Long?,
)

