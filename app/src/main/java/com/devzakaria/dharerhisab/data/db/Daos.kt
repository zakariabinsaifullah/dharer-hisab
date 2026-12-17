package com.devzakaria.dharerhisab.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM people WHERE is_archived = 0 OR :includeArchived ORDER BY name COLLATE NOCASE")
    fun observeAll(includeArchived: Boolean): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people WHERE id = :id")
    fun observeById(id: String): Flow<PersonEntity?>

    @Query("SELECT * FROM people WHERE id = :id")
    suspend fun getById(id: String): PersonEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(person: PersonEntity)

    @Update
    suspend fun update(person: PersonEntity)

    @Query("DELETE FROM people WHERE id = :id")
    suspend fun delete(id: String)

    // ---- Backup and restore ----
    @Query("SELECT * FROM people ORDER BY created_at")
    suspend fun getAll(): List<PersonEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(people: List<PersonEntity>)

    @Query("DELETE FROM people")
    suspend fun deleteAll()
}

private const val SUMMARY_SELECT = """
    SELECT d.*, p.name AS person_name, p.is_archived AS person_archived,
        COALESCE((SELECT SUM(r.amount_minor) FROM repayments r
                  WHERE r.debt_id = d.id AND r.deleted_at IS NULL), 0) AS repaid_minor
    FROM debts d JOIN people p ON p.id = d.person_id
    WHERE d.deleted_at IS NULL
"""
private const val SUMMARY_ORDER = " ORDER BY d.transaction_date DESC, d.created_at DESC"

@Dao
interface DebtDao {
    @Query(SUMMARY_SELECT + SUMMARY_ORDER)
    fun observeSummaries(): Flow<List<DebtSummaryRow>>

    @Query(SUMMARY_SELECT + " AND d.person_id = :personId" + SUMMARY_ORDER)
    fun observeSummariesForPerson(personId: String): Flow<List<DebtSummaryRow>>

    @Query(SUMMARY_SELECT + " AND d.id = :id")
    fun observeSummary(id: String): Flow<DebtSummaryRow?>

    @Query("SELECT * FROM debts WHERE id = :id AND deleted_at IS NULL")
    suspend fun getActive(id: String): DebtEntity?

    @Query("SELECT * FROM debts WHERE id = :id")
    suspend fun getAny(id: String): DebtEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(debt: DebtEntity)

    @Update
    suspend fun update(debt: DebtEntity)

    @Query("UPDATE debts SET deleted_at = :deletedAt, updated_at = :now WHERE id = :id")
    suspend fun setDeletedAt(id: String, deletedAt: Long?, now: Long)

    @Query("UPDATE debts SET is_archived = :archived, updated_at = :now WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, now: Long)

    @Query("UPDATE debts SET updated_at = :now WHERE id = :id")
    suspend fun touch(id: String, now: Long)

    @Query("SELECT COUNT(*) FROM debts WHERE person_id = :personId AND deleted_at IS NULL")
    suspend fun countActiveForPerson(personId: String): Int

    /** Removes a person's soft-deleted debts (their repayments cascade). */
    @Query("DELETE FROM debts WHERE person_id = :personId AND deleted_at IS NOT NULL")
    suspend fun purgeDeletedForPerson(personId: String)

    @Query("DELETE FROM debts WHERE deleted_at IS NOT NULL AND deleted_at < :before")
    suspend fun purgeDeleted(before: Long)

    // ---- Backup and restore (deleted records are not backed up) ----
    @Query("SELECT * FROM debts WHERE deleted_at IS NULL ORDER BY created_at")
    suspend fun getAllActive(): List<DebtEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(debts: List<DebtEntity>)

    @Query("DELETE FROM debts")
    suspend fun deleteAll()
}

@Dao
interface RepaymentDao {
    @Query("SELECT * FROM repayments WHERE debt_id = :debtId AND deleted_at IS NULL ORDER BY date DESC, created_at DESC")
    fun observeForDebt(debtId: String): Flow<List<RepaymentEntity>>

    @Query(
        """SELECT r.*, d.direction AS debt_direction, d.currency_code AS debt_currency, p.name AS person_name
           FROM repayments r
           JOIN debts d ON d.id = r.debt_id
           JOIN people p ON p.id = d.person_id
           WHERE r.deleted_at IS NULL AND d.deleted_at IS NULL
           ORDER BY r.date DESC, r.created_at DESC
           LIMIT :limit""",
    )
    fun observeRecent(limit: Int): Flow<List<RepaymentActivityRow>>

    /** Every repayment that is not deleted, for the History tab. */
    @Query(
        """SELECT r.*, d.direction AS debt_direction, d.currency_code AS debt_currency, p.name AS person_name
           FROM repayments r
           JOIN debts d ON d.id = r.debt_id
           JOIN people p ON p.id = d.person_id
           WHERE r.deleted_at IS NULL AND d.deleted_at IS NULL
           ORDER BY r.date DESC, r.created_at DESC""",
    )
    fun observeAllActivity(): Flow<List<RepaymentActivityRow>>

    @Query("SELECT * FROM repayments WHERE id = :id")
    suspend fun getAny(id: String): RepaymentEntity?

    /** Totals of a debt's repayments that are not deleted, optionally leaving one out (for edits). */
    @Query(
        """SELECT COALESCE(SUM(amount_minor), 0) AS total_minor, COUNT(*) AS count, MIN(date) AS first_date
           FROM repayments
           WHERE debt_id = :debtId AND deleted_at IS NULL AND (:excludeId IS NULL OR id != :excludeId)""",
    )
    suspend fun stats(debtId: String, excludeId: String? = null): RepaymentStats

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(repayment: RepaymentEntity)

    @Update
    suspend fun update(repayment: RepaymentEntity)

    @Query("UPDATE repayments SET deleted_at = :deletedAt, updated_at = :now WHERE id = :id")
    suspend fun setDeletedAt(id: String, deletedAt: Long?, now: Long)

    @Query("DELETE FROM repayments WHERE deleted_at IS NOT NULL AND deleted_at < :before")
    suspend fun purgeDeleted(before: Long)

    // ---- Backup and restore ----
    @Query(
        """SELECT r.* FROM repayments r JOIN debts d ON d.id = r.debt_id
           WHERE r.deleted_at IS NULL AND d.deleted_at IS NULL ORDER BY r.created_at""",
    )
    suspend fun getAllActive(): List<RepaymentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(repayments: List<RepaymentEntity>)

    @Query("DELETE FROM repayments")
    suspend fun deleteAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE debt_id = :debtId")
    fun observe(debtId: String): Flow<ReminderEntity?>

    @Query("SELECT * FROM reminders WHERE debt_id = :debtId")
    suspend fun get(debtId: String): ReminderEntity?

    @Query("SELECT * FROM reminders")
    suspend fun getAll(): List<ReminderEntity>

    @Query("SELECT COUNT(*) FROM reminders")
    fun observeCount(): Flow<Int>

    @Upsert
    suspend fun upsert(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE debt_id = :debtId")
    suspend fun delete(debtId: String)

    @Query("UPDATE reminders SET last_notified = :day WHERE debt_id = :debtId")
    suspend fun setLastNotified(debtId: String, day: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(reminders: List<ReminderEntity>)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}
