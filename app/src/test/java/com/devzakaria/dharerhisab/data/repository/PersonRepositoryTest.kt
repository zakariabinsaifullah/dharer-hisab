package com.devzakaria.dharerhisab.data.repository

import com.devzakaria.dharerhisab.domain.ledger.BalanceCalculator
import com.devzakaria.dharerhisab.domain.ledger.Field
import com.devzakaria.dharerhisab.domain.ledger.LedgerError
import com.devzakaria.dharerhisab.domain.ledger.Outcome
import com.devzakaria.dharerhisab.domain.ledger.Reason
import com.devzakaria.dharerhisab.domain.model.PersonDraft
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PersonRepositoryTest : RepositoryTestBase() {

    @Test
    fun `add a person with only a name, or with every field`() = runTest {
        val simple = addPerson("Karim")
        val full = people.addPerson(PersonDraft(" সুমি ", phone = "০১৭১২৩৪৫৬৭৮", email = "sumi@example.com", notes = "neighbour")).value()

        assertThat(people.observePerson(simple).first()!!.phone).isNull()
        val sumi = people.observePerson(full).first()!!
        assertThat(sumi.name).isEqualTo("সুমি")
        assertThat(sumi.phone).isEqualTo("01712345678")
        assertThat(sumi.email).isEqualTo("sumi@example.com")
    }

    @Test
    fun `invalid people are rejected`() = runTest {
        assertThat(people.addPerson(PersonDraft("")))
            .isEqualTo(Outcome.Failure(LedgerError.Invalid(Field.NAME, Reason.REQUIRED)))
        assertThat(people.observePeople().first()).isEmpty()
    }

    @Test
    fun `people are listed by name, case-insensitively`() = runTest {
        addPerson("charlie")
        addPerson("Alice")
        addPerson("bob")
        assertThat(people.observePeople().first().map { it.name }).containsExactly("Alice", "bob", "charlie").inOrder()
    }

    @Test
    fun `editing keeps the id and creation time`() = runTest {
        val id = addPerson("Old")
        val before = people.observePerson(id).first()!!
        people.updatePerson(id, PersonDraft("New", phone = "01700000000")).value()
        val after = people.observePerson(id).first()!!
        assertThat(after.name).isEqualTo("New")
        assertThat(after.createdAt).isEqualTo(before.createdAt)
        assertThat(after.updatedAt).isGreaterThan(before.updatedAt)

        assertThat(people.updatePerson(id, PersonDraft(" ")))
            .isEqualTo(Outcome.Failure(LedgerError.Invalid(Field.NAME, Reason.REQUIRED)))
        assertThat(people.updatePerson("missing", PersonDraft("X"))).isEqualTo(Outcome.Failure(LedgerError.PersonNotFound))
    }

    @Test
    fun `archived people are hidden but their balances still count`() = runTest {
        val id = addPerson()
        addDebt(id, amountMinor = 100_000)

        people.setArchived(id, true).value()

        assertThat(people.observePeople().first()).isEmpty()
        assertThat(people.observePeople(includeArchived = true).first().single().isArchived).isTrue()
        val summaries = ledger.observeDebtSummaries().first()
        assertThat(summaries.single().personArchived).isTrue()
        assertThat(BalanceCalculator.totals(summaries).single().toReceiveMinor).isEqualTo(100_000)

        people.setArchived(id, false).value()
        assertThat(people.observePeople().first()).hasSize(1)
        assertThat(people.setArchived("missing", true)).isEqualTo(Outcome.Failure(LedgerError.PersonNotFound))
    }

    @Test
    fun `a person with records cannot be deleted`() = runTest {
        val id = addPerson()
        addDebt(id)
        assertThat(people.deletePerson(id)).isEqualTo(Outcome.Failure(LedgerError.PersonHasRecords))
        assertThat(people.observePerson(id).first()).isNotNull()
    }

    @Test
    fun `a person whose records were all deleted can be deleted`() = runTest {
        val id = addPerson()
        val debt = addDebt(id)
        repay(debt, 1_000)
        ledger.deleteDebt(debt).value()

        people.deletePerson(id).value()

        assertThat(people.observePerson(id).first()).isNull()
        assertThat(people.deletePerson(id)).isEqualTo(Outcome.Failure(LedgerError.PersonNotFound))
    }
}
