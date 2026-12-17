package com.devzakaria.dharerhisab.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.devzakaria.dharerhisab.data.db.DharerHisabDatabase
import com.devzakaria.dharerhisab.domain.ledger.Outcome
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.model.DebtDraft
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.PersonDraft
import com.devzakaria.dharerhisab.domain.model.RepaymentDraft
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import java.time.Instant
import java.time.LocalDate

class FakeTimeProvider(var today: LocalDate = LocalDate.of(2026, 12, 15)) : TimeProvider {
    var nowMillis = 1_800_000_000_000L
    override fun now(): Instant = Instant.ofEpochMilli(nowMillis++)
    override fun today(): LocalDate = today
}

/** A fresh in-memory database per test, with the real repositories on top. */
abstract class RepositoryTestBase {
    protected lateinit var db: DharerHisabDatabase
    protected val time = FakeTimeProvider()
    protected lateinit var people: RoomPersonRepository
    protected lateinit var ledger: RoomLedgerRepository
    protected val today: LocalDate get() = time.today

    @Before
    fun createDatabase() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), DharerHisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        people = RoomPersonRepository(db, time)
        ledger = RoomLedgerRepository(db, time)
    }

    @After
    fun closeDatabase() = db.close()

    protected fun <T> Outcome<T>.value(): T {
        assertThat(this).isInstanceOf(Outcome.Success::class.java)
        return (this as Outcome.Success).value
    }

    protected suspend fun addPerson(name: String = "রহিম"): String = people.addPerson(PersonDraft(name)).value()

    protected suspend fun addDebt(
        personId: String,
        amountMinor: Long = 100_000,
        direction: Direction = Direction.LENT,
        currency: String = "BDT",
        transactionDate: LocalDate = today.minusDays(30),
        dueDate: LocalDate? = null,
    ): String = ledger.addDebt(DebtDraft(personId, direction, amountMinor, currency, transactionDate, dueDate)).value()

    protected suspend fun repay(debtId: String, amountMinor: Long, date: LocalDate = today): String =
        ledger.addRepayment(RepaymentDraft(debtId, amountMinor, date)).value()
}
