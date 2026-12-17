package com.devzakaria.dharerhisab.data.repository

import androidx.room.withTransaction
import com.devzakaria.dharerhisab.data.db.DebtEntity
import com.devzakaria.dharerhisab.data.db.DharerHisabDatabase
import com.devzakaria.dharerhisab.data.db.RepaymentEntity
import com.devzakaria.dharerhisab.data.db.toDomain
import com.devzakaria.dharerhisab.data.db.toEpochDayLong
import com.devzakaria.dharerhisab.data.db.toLocalDate
import com.devzakaria.dharerhisab.domain.ledger.DebtValidator
import com.devzakaria.dharerhisab.domain.ledger.ExistingDebtState
import com.devzakaria.dharerhisab.domain.ledger.Field
import com.devzakaria.dharerhisab.domain.ledger.LedgerError
import com.devzakaria.dharerhisab.domain.ledger.Outcome
import com.devzakaria.dharerhisab.domain.ledger.Reason
import com.devzakaria.dharerhisab.domain.ledger.RepaymentActivity
import com.devzakaria.dharerhisab.domain.ledger.RepaymentValidator
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.model.DebtDetail
import com.devzakaria.dharerhisab.domain.model.DebtDraft
import com.devzakaria.dharerhisab.domain.model.DebtSummary
import com.devzakaria.dharerhisab.domain.model.RepaymentDraft
import com.devzakaria.dharerhisab.domain.repository.LedgerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomLedgerRepository @Inject constructor(
    private val db: DharerHisabDatabase,
    private val time: TimeProvider,
) : LedgerRepository {

    private val personDao = db.personDao()
    private val debtDao = db.debtDao()
    private val repaymentDao = db.repaymentDao()

    override fun observeDebtSummaries(): Flow<List<DebtSummary>> =
        debtDao.observeSummaries().map { rows -> rows.map { it.toDomain() } }

    override fun observeDebtSummariesForPerson(personId: String): Flow<List<DebtSummary>> =
        debtDao.observeSummariesForPerson(personId).map { rows -> rows.map { it.toDomain() } }

    override fun observeDebtDetail(debtId: String): Flow<DebtDetail?> =
        combine(debtDao.observeSummary(debtId), repaymentDao.observeForDebt(debtId)) { summary, repayments ->
            summary?.let { DebtDetail(it.toDomain(), repayments.map { r -> r.toDomain() }) }
        }

    override fun observeRecentRepayments(limit: Int): Flow<List<RepaymentActivity>> =
        repaymentDao.observeRecent(limit).map { rows -> rows.map { it.toDomain() } }

    override fun observeAllRepayments(): Flow<List<RepaymentActivity>> =
        repaymentDao.observeAllActivity().map { rows -> rows.map { it.toDomain() } }

    // ---- Debts ----

    override suspend fun addDebt(draft: DebtDraft): Outcome<String> = db.withTransaction {
        val clean = DebtValidator.normalize(draft)
        val errors = DebtValidator.validate(clean, time.today())
        if (errors.isNotEmpty()) return@withTransaction Outcome.Failure(errors)
        personDao.getById(clean.personId) ?: return@withTransaction Outcome.Failure(LedgerError.PersonNotFound)

        val now = time.now().toEpochMilli()
        val id = UUID.randomUUID().toString()
        debtDao.insert(
            DebtEntity(
                id = id,
                personId = clean.personId,
                direction = clean.direction,
                amountMinor = clean.amountMinor,
                currencyCode = clean.currency,
                transactionDate = clean.transactionDate.toEpochDayLong(),
                dueDate = clean.dueDate?.toEpochDayLong(),
                description = clean.description,
                category = clean.category,
                notes = clean.notes,
                isArchived = false,
                deletedAt = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
        Outcome.Success(id)
    }

    override suspend fun updateDebt(id: String, draft: DebtDraft): Outcome<Unit> = db.withTransaction {
        val existing = debtDao.getActive(id) ?: return@withTransaction Outcome.Failure(LedgerError.DebtNotFound)
        val stats = repaymentDao.stats(id)
        val clean = DebtValidator.normalize(draft)
        val state = ExistingDebtState(
            debt = existing.toDomain(),
            repaidMinor = stats.totalMinor,
            repaymentCount = stats.count,
            firstRepaymentDate = stats.firstDate?.toLocalDate(),
        )
        val errors = DebtValidator.validate(clean, time.today(), state)
        if (errors.isNotEmpty()) return@withTransaction Outcome.Failure(errors)
        if (clean.personId != existing.personId) {
            personDao.getById(clean.personId) ?: return@withTransaction Outcome.Failure(LedgerError.PersonNotFound)
        }

        val stillSettled = clean.amountMinor == stats.totalMinor
        debtDao.update(
            existing.copy(
                personId = clean.personId,
                direction = clean.direction,
                amountMinor = clean.amountMinor,
                currencyCode = clean.currency,
                transactionDate = clean.transactionDate.toEpochDayLong(),
                dueDate = clean.dueDate?.toEpochDayLong(),
                description = clean.description,
                category = clean.category,
                notes = clean.notes,
                // An archived debt that is no longer settled must come back into view.
                isArchived = existing.isArchived && stillSettled,
                updatedAt = time.now().toEpochMilli(),
            ),
        )
        Outcome.Success(Unit)
    }

    override suspend fun setDebtArchived(id: String, archived: Boolean): Outcome<Unit> = db.withTransaction {
        val debt = debtDao.getActive(id) ?: return@withTransaction Outcome.Failure(LedgerError.DebtNotFound)
        if (archived && repaymentDao.stats(id).totalMinor != debt.amountMinor) {
            return@withTransaction Outcome.Failure(LedgerError.DebtNotSettled)
        }
        debtDao.setArchived(id, archived, time.now().toEpochMilli())
        Outcome.Success(Unit)
    }

    override suspend fun deleteDebt(id: String): Outcome<Unit> = db.withTransaction {
        debtDao.getActive(id) ?: return@withTransaction Outcome.Failure(LedgerError.DebtNotFound)
        val now = time.now().toEpochMilli()
        debtDao.setDeletedAt(id, deletedAt = now, now = now)
        Outcome.Success(Unit)
    }

    override suspend fun restoreDebt(id: String): Outcome<Unit> = db.withTransaction {
        val debt = debtDao.getAny(id)
        if (debt?.deletedAt == null) return@withTransaction Outcome.Failure(LedgerError.DebtNotFound)
        debtDao.setDeletedAt(id, deletedAt = null, now = time.now().toEpochMilli())
        Outcome.Success(Unit)
    }

    // ---- Repayments ----

    override suspend fun addRepayment(draft: RepaymentDraft): Outcome<String> = db.withTransaction {
        val clean = RepaymentValidator.normalize(draft)
        val debt = debtDao.getActive(clean.debtId)
            ?: return@withTransaction Outcome.Failure(LedgerError.DebtNotFound)
        val repaid = repaymentDao.stats(debt.id).totalMinor
        val errors = RepaymentValidator.validate(clean, time.today(), debt.toDomain(), repaid)
        if (errors.isNotEmpty()) return@withTransaction Outcome.Failure(errors)

        val now = time.now().toEpochMilli()
        val id = UUID.randomUUID().toString()
        repaymentDao.insert(
            RepaymentEntity(
                id = id,
                debtId = debt.id,
                amountMinor = clean.amountMinor,
                date = clean.date.toEpochDayLong(),
                method = clean.method,
                note = clean.note,
                deletedAt = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
        debtDao.touch(debt.id, now)
        Outcome.Success(id)
    }

    override suspend fun updateRepayment(id: String, draft: RepaymentDraft): Outcome<Unit> = db.withTransaction {
        val existing = repaymentDao.getAny(id)
        if (existing == null || existing.deletedAt != null) {
            return@withTransaction Outcome.Failure(LedgerError.RepaymentNotFound)
        }
        // A repayment always stays on its own debt.
        val clean = RepaymentValidator.normalize(draft).copy(debtId = existing.debtId)
        val debt = debtDao.getActive(existing.debtId)
            ?: return@withTransaction Outcome.Failure(LedgerError.DebtNotFound)
        val repaidByOthers = repaymentDao.stats(debt.id, excludeId = id).totalMinor
        val errors = RepaymentValidator.validate(clean, time.today(), debt.toDomain(), repaidByOthers)
        if (errors.isNotEmpty()) return@withTransaction Outcome.Failure(errors)

        val now = time.now().toEpochMilli()
        repaymentDao.update(
            existing.copy(
                amountMinor = clean.amountMinor,
                date = clean.date.toEpochDayLong(),
                method = clean.method,
                note = clean.note,
                updatedAt = now,
            ),
        )
        unarchiveIfOpen(debt, now)
        Outcome.Success(Unit)
    }

    override suspend fun deleteRepayment(id: String): Outcome<Unit> = db.withTransaction {
        val existing = repaymentDao.getAny(id)
        if (existing == null || existing.deletedAt != null) {
            return@withTransaction Outcome.Failure(LedgerError.RepaymentNotFound)
        }
        val now = time.now().toEpochMilli()
        repaymentDao.setDeletedAt(id, deletedAt = now, now = now)
        debtDao.getActive(existing.debtId)?.let { unarchiveIfOpen(it, now) }
        Outcome.Success(Unit)
    }

    override suspend fun restoreRepayment(id: String): Outcome<Unit> = db.withTransaction {
        val existing = repaymentDao.getAny(id)
        if (existing?.deletedAt == null) return@withTransaction Outcome.Failure(LedgerError.RepaymentNotFound)
        val debt = debtDao.getActive(existing.debtId)
            ?: return@withTransaction Outcome.Failure(LedgerError.DebtNotFound)
        val repaid = repaymentDao.stats(debt.id).totalMinor
        if (Math.addExact(repaid, existing.amountMinor) > debt.amountMinor) {
            return@withTransaction Outcome.Failure(LedgerError.Invalid(Field.AMOUNT, Reason.EXCEEDS_REMAINING))
        }
        val now = time.now().toEpochMilli()
        repaymentDao.setDeletedAt(id, deletedAt = null, now = now)
        debtDao.touch(debt.id, now)
        Outcome.Success(Unit)
    }

    override suspend fun purgeDeleted(olderThan: Instant) {
        db.withTransaction {
            val before = olderThan.toEpochMilli()
            repaymentDao.purgeDeleted(before)
            debtDao.purgeDeleted(before)
        }
    }

    /** Must run inside a transaction. */
    private suspend fun unarchiveIfOpen(debt: DebtEntity, now: Long) {
        if (debt.isArchived && repaymentDao.stats(debt.id).totalMinor < debt.amountMinor) {
            debtDao.setArchived(debt.id, archived = false, now = now)
        } else {
            debtDao.touch(debt.id, now)
        }
    }
}
