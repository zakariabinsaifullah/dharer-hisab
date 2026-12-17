package com.devzakaria.dharerhisab.ui.people

import androidx.lifecycle.SavedStateHandle
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.domain.ledger.Field
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.ui.ViewModelTestBase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PeopleViewModelsTest : ViewModelTestBase() {

    @Test
    fun `people list shows balances, searches and switches to archived`() = runTest {
        val rahim = addPerson("Rahim")
        addPerson("Karim")
        addDebt(rahim, amountMinor = 10_000)
        addDebt(rahim, amountMinor = 4_000, direction = Direction.BORROWED)
        val vm = PeopleViewModel(people, ledger).tracked()

        val all = vm.uiState.first { !it.loading && it.rows.size == 2 }
        val rahimRow = all.rows.first { it.person.id == rahim }
        assertThat(rahimRow.totals.single().toReceiveMinor).isEqualTo(10_000)
        assertThat(rahimRow.totals.single().toPayMinor).isEqualTo(4_000)

        vm.setQuery("kar")
        assertThat(vm.uiState.first { it.query == "kar" }.rows.map { it.person.name }).containsExactly("Karim")
        vm.setQuery("zzz")
        assertThat(vm.uiState.first { it.query == "zzz" }.noMatches).isTrue()

        vm.setQuery("")
        people.setArchived(rahim, true)
        vm.setShowArchived(true)
        assertThat(vm.uiState.first { it.showArchived && it.rows.isNotEmpty() }.rows.map { it.person.name }).containsExactly("Rahim")
    }

    @Test
    fun `person page filters by direction and refuses to delete someone with records`() = runTest {
        val rahim = addPerson("Rahim")
        addDebt(rahim, amountMinor = 10_000)
        addDebt(rahim, amountMinor = 4_000, direction = Direction.BORROWED)
        val vm = PersonDetailViewModel(SavedStateHandle(mapOf("personId" to rahim)), people, ledger, time, snackbar).tracked()

        assertThat(vm.uiState.first { !it.loading }.debts).hasSize(2)
        vm.setFilter(DirectionFilter.BORROWED)
        assertThat(vm.uiState.first { it.filter == DirectionFilter.BORROWED }.debts.single().debt.amount.minor).isEqualTo(4_000)

        vm.delete()
        assertThat(snackbar.messages.first().message).isEqualTo(R.string.error_person_has_records)
        assertThat(people.observePerson(rahim).first()).isNotNull()
    }

    @Test
    fun `archiving a person can be undone from the message`() = runTest {
        val id = addPerson("Rahim")
        val vm = PersonDetailViewModel(SavedStateHandle(mapOf("personId" to id)), people, ledger, time, snackbar).tracked()
        vm.setArchived(true)
        val message = snackbar.messages.first()
        assertThat(people.observePerson(id).first()!!.isArchived).isTrue()
        message.onAction!!.invoke()
        assertThat(people.observePerson(id).first()!!.isArchived).isFalse()
    }

    @Test
    fun `a person without records can be deleted`() = runTest {
        val id = addPerson("Temp")
        val vm = PersonDetailViewModel(SavedStateHandle(mapOf("personId" to id)), people, ledger, time, snackbar).tracked()
        vm.delete()
        assertThat(vm.eventFlow.first()).isEqualTo(PersonDetailEvent.Deleted)
        assertThat(people.observePerson(id).first()).isNull()
    }

    @Test
    fun `add and edit person form`() = runTest {
        val add = EditPersonViewModel(SavedStateHandle(), people).tracked()
        add.setName(" ")
        add.save()
        add.uiState.first { !it.saving }
        assertThat(add.uiState.value.errors.fields[Field.NAME]).isEqualTo(R.string.error_required)

        add.setName("Nadia")
        add.setPhone("০১৭০০০০০০০০")
        add.save()
        val saved = add.eventFlow.first() as EditPersonEvent.Saved
        assertThat(saved.wasNew).isTrue()
        assertThat(people.observePerson(saved.personId).first()!!.phone).isEqualTo("01700000000")

        val edit = EditPersonViewModel(SavedStateHandle(mapOf("personId" to saved.personId)), people).tracked()
        assertThat(edit.uiState.first { !it.loading }.name).isEqualTo("Nadia")
        edit.setEmail("not-an-email")
        edit.save()
        edit.uiState.first { !it.saving }
        assertThat(edit.uiState.value.errors.fields[Field.EMAIL]).isEqualTo(R.string.error_email_invalid)
    }

    @Test
    fun `add person can be filled from a picked contact`() = runTest {
        val add = EditPersonViewModel(SavedStateHandle(), people).tracked()
        add.fillFromContact("Nusrat Jahan ", "01911-000111")
        add.save()
        val saved = add.eventFlow.first() as EditPersonEvent.Saved
        val person = people.observePerson(saved.personId).first()!!
        assertThat(person.name).isEqualTo("Nusrat Jahan")
        assertThat(person.phone).isEqualTo("01911-000111")
    }
}
