package com.devzakaria.dharerhisab.data.repository

import androidx.room.withTransaction
import com.devzakaria.dharerhisab.data.db.DharerHisabDatabase
import com.devzakaria.dharerhisab.data.db.PersonEntity
import com.devzakaria.dharerhisab.data.db.toDomain
import com.devzakaria.dharerhisab.domain.ledger.LedgerError
import com.devzakaria.dharerhisab.domain.ledger.Outcome
import com.devzakaria.dharerhisab.domain.ledger.PersonValidator
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.model.Person
import com.devzakaria.dharerhisab.domain.model.PersonDraft
import com.devzakaria.dharerhisab.domain.repository.PersonRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomPersonRepository @Inject constructor(
    private val db: DharerHisabDatabase,
    private val time: TimeProvider,
) : PersonRepository {

    private val personDao = db.personDao()
    private val debtDao = db.debtDao()

    override fun observePeople(includeArchived: Boolean): Flow<List<Person>> =
        personDao.observeAll(includeArchived).map { list -> list.map { it.toDomain() } }

    override fun observePerson(id: String): Flow<Person?> = personDao.observeById(id).map { it?.toDomain() }

    override suspend fun addPerson(draft: PersonDraft): Outcome<String> {
        val clean = PersonValidator.normalize(draft)
        val errors = PersonValidator.validate(clean)
        if (errors.isNotEmpty()) return Outcome.Failure(errors)

        val now = time.now().toEpochMilli()
        val id = UUID.randomUUID().toString()
        personDao.insert(
            PersonEntity(
                id = id,
                name = clean.name,
                phone = clean.phone,
                email = clean.email,
                photoPath = null,
                notes = clean.notes,
                isArchived = false,
                createdAt = now,
                updatedAt = now,
            ),
        )
        return Outcome.Success(id)
    }

    override suspend fun updatePerson(id: String, draft: PersonDraft): Outcome<Unit> = db.withTransaction {
        val existing = personDao.getById(id) ?: return@withTransaction Outcome.Failure(LedgerError.PersonNotFound)
        val clean = PersonValidator.normalize(draft)
        val errors = PersonValidator.validate(clean)
        if (errors.isNotEmpty()) return@withTransaction Outcome.Failure(errors)

        personDao.update(
            existing.copy(
                name = clean.name,
                phone = clean.phone,
                email = clean.email,
                notes = clean.notes,
                updatedAt = time.now().toEpochMilli(),
            ),
        )
        Outcome.Success(Unit)
    }

    override suspend fun setArchived(id: String, archived: Boolean): Outcome<Unit> = db.withTransaction {
        val existing = personDao.getById(id) ?: return@withTransaction Outcome.Failure(LedgerError.PersonNotFound)
        personDao.update(existing.copy(isArchived = archived, updatedAt = time.now().toEpochMilli()))
        Outcome.Success(Unit)
    }

    override suspend fun deletePerson(id: String): Outcome<Unit> = db.withTransaction {
        personDao.getById(id) ?: return@withTransaction Outcome.Failure(LedgerError.PersonNotFound)
        if (debtDao.countActiveForPerson(id) > 0) {
            return@withTransaction Outcome.Failure(LedgerError.PersonHasRecords)
        }
        debtDao.purgeDeletedForPerson(id)
        personDao.delete(id)
        Outcome.Success(Unit)
    }
}
