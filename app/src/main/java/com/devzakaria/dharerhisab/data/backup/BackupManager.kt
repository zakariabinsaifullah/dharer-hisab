package com.devzakaria.dharerhisab.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.devzakaria.dharerhisab.BuildConfig
import com.devzakaria.dharerhisab.data.db.DebtEntity
import com.devzakaria.dharerhisab.data.db.DharerHisabDatabase
import com.devzakaria.dharerhisab.data.db.PersonEntity
import com.devzakaria.dharerhisab.data.db.ReminderEntity
import com.devzakaria.dharerhisab.data.db.RepaymentEntity
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.model.Category
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.RepaymentMethod
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Creates and restores backups, and builds the CSV export. Works only with bytes: reading and writing
 * the user's chosen file is done through the system file picker by [DocumentIO].
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: DharerHisabDatabase,
    private val time: TimeProvider,
) {
    private val personDao = db.personDao()
    private val debtDao = db.debtDao()
    private val repaymentDao = db.repaymentDao()
    private val reminderDao = db.reminderDao()

    /** The whole ledger as backup JSON (deleted records are left out). */
    suspend fun createBackup(): String {
        val data = db.withTransaction { snapshot() }
        return BackupCodec.encode(data, BuildConfig.VERSION_NAME, time.now().toString())
    }

    /**
     * Replaces everything with [file]. A safety copy of the current data is written to app-private
     * storage first, and the replacement happens in one transaction: on any error nothing changes.
     */
    suspend fun restore(file: BackupFile) {
        writeSafetyCopy()
        val data = file.data
        db.withTransaction {
            reminderDao.deleteAll()
            repaymentDao.deleteAll()
            debtDao.deleteAll()
            personDao.deleteAll()
            personDao.insertAll(data.people.map { it.toEntity() })
            debtDao.insertAll(data.debts.map { it.toEntity() })
            repaymentDao.insertAll(data.repayments.map { it.toEntity() })
            reminderDao.insertAll(data.reminders.map { it.toEntity() })
        }
    }

    /** ZIP with debts.csv and repayments.csv (UTF-8 with BOM, so Bangla opens correctly in Excel). */
    suspend fun createCsvExport(): ByteArray {
        val data = db.withTransaction { snapshot() }
        return CsvExport.zip(data, time.today())
    }

    private suspend fun snapshot(): BackupData {
        val debts = debtDao.getAllActive()
        val activeIds = debts.map { it.id }.toSet()
        return BackupData(
            people = personDao.getAll().map { it.toBackup() },
            debts = debts.map { it.toBackup() },
            repayments = repaymentDao.getAllActive().map { it.toBackup() },
            reminders = reminderDao.getAll().filter { it.debtId in activeIds }.map { it.toBackup() },
        )
    }

    /** Keeps the last few automatic copies in app-private storage, never shared or uploaded. */
    private suspend fun writeSafetyCopy() {
        val dir = File(context.filesDir, SAFETY_DIR).apply { mkdirs() }
        File(dir, "before-restore-${time.now().toEpochMilli()}.json").writeText(createBackup())
        dir.listFiles()?.sortedByDescending { it.name }?.drop(KEEP_SAFETY_COPIES)?.forEach { it.delete() }
    }

    companion object {
        const val SAFETY_DIR = "safety-backups"
        private const val KEEP_SAFETY_COPIES = 3
    }
}

private fun PersonEntity.toBackup() = BackupPerson(id, name, phone, email, notes, isArchived, createdAt, updatedAt)

private fun DebtEntity.toBackup() = BackupDebt(
    id = id,
    personId = personId,
    direction = direction.key,
    amountMinor = amountMinor,
    currency = currencyCode,
    date = LocalDate.ofEpochDay(transactionDate).toString(),
    dueDate = dueDate?.let { LocalDate.ofEpochDay(it).toString() },
    description = description,
    category = category?.key,
    notes = notes,
    archived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

private fun RepaymentEntity.toBackup() = BackupRepayment(
    id, debtId, amountMinor, LocalDate.ofEpochDay(date).toString(), method?.key, note, createdAt, updatedAt,
)

private fun ReminderEntity.toBackup() = BackupReminder(
    debtId, daysBefore, onDueDate, overdueEveryDays, customDate?.let { LocalDate.ofEpochDay(it).toString() },
)

private fun BackupPerson.toEntity() = PersonEntity(id, name, phone, email, null, notes, archived, createdAt, updatedAt)

private fun BackupDebt.toEntity() = DebtEntity(
    id = id,
    personId = personId,
    direction = Direction.fromKey(direction),
    amountMinor = amountMinor,
    currencyCode = currency,
    transactionDate = LocalDate.parse(date).toEpochDay(),
    dueDate = dueDate?.let { LocalDate.parse(it).toEpochDay() },
    description = description,
    category = category?.let(Category::fromKey),
    notes = notes,
    isArchived = archived,
    deletedAt = null,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

private fun BackupRepayment.toEntity() = RepaymentEntity(
    id, debtId, amountMinor, LocalDate.parse(date).toEpochDay(), method?.let(RepaymentMethod::fromKey), note, null, createdAt, updatedAt,
)

private fun BackupReminder.toEntity() = ReminderEntity(
    debtId, daysBefore, onDueDate, overdueEveryDays, customDate?.let { LocalDate.parse(it).toEpochDay() }, null,
)
