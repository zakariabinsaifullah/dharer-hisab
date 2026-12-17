package com.devzakaria.dharerhisab.ui.people

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.dharerhisab.domain.ledger.Outcome
import com.devzakaria.dharerhisab.domain.model.PersonDraft
import com.devzakaria.dharerhisab.domain.repository.PersonRepository
import com.devzakaria.dharerhisab.ui.format.FormErrors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditPersonUiState(
    val isEdit: Boolean = false,
    val loading: Boolean = false,
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val notes: String = "",
    val errors: FormErrors = FormErrors(),
    val saving: Boolean = false,
)

sealed interface EditPersonEvent {
    data class Saved(val personId: String, val wasNew: Boolean) : EditPersonEvent
}

@HiltViewModel
class EditPersonViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val people: PersonRepository,
) : ViewModel() {

    private val personId: String? = savedStateHandle["personId"]
    private val state = MutableStateFlow(EditPersonUiState(isEdit = personId != null, loading = personId != null))
    val uiState: StateFlow<EditPersonUiState> = state.asStateFlow()
    private val events = Channel<EditPersonEvent>(Channel.BUFFERED)
    val eventFlow: Flow<EditPersonEvent> = events.receiveAsFlow()

    init {
        if (personId != null) {
            viewModelScope.launch {
                val person = people.observePerson(personId).first()
                state.update {
                    it.copy(
                        loading = false,
                        name = person?.name.orEmpty(),
                        phone = person?.phone.orEmpty(),
                        email = person?.email.orEmpty(),
                        notes = person?.notes.orEmpty(),
                    )
                }
            }
        }
    }

    fun setName(value: String) = state.update { it.copy(name = value, errors = FormErrors()) }
    fun setPhone(value: String) = state.update { it.copy(phone = value, errors = FormErrors()) }

    /** Fills name and phone from a contact the user picked. */
    fun fillFromContact(name: String, phone: String?) =
        state.update { it.copy(name = name.trim(), phone = phone ?: it.phone, errors = FormErrors()) }
    fun setEmail(value: String) = state.update { it.copy(email = value, errors = FormErrors()) }
    fun setNotes(value: String) = state.update { it.copy(notes = value, errors = FormErrors()) }

    fun save() {
        val current = state.value
        if (current.saving) return
        state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val draft = PersonDraft(current.name, current.phone, current.email, current.notes)
            val result = if (personId == null) {
                people.addPerson(draft)
            } else {
                when (val updated = people.updatePerson(personId, draft)) {
                    is Outcome.Success -> Outcome.Success(personId)
                    is Outcome.Failure -> updated
                }
            }
            when (result) {
                is Outcome.Success -> events.send(EditPersonEvent.Saved(result.value, wasNew = personId == null))
                is Outcome.Failure -> state.update { it.copy(saving = false, errors = FormErrors.from(result.errors)) }
            }
        }
    }
}
