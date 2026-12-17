package com.devzakaria.dharerhisab.ui

import com.devzakaria.dharerhisab.data.repository.RepositoryTestBase
import com.devzakaria.dharerhisab.testing.FakeSettingsRepository
import com.devzakaria.dharerhisab.testing.MainDispatcherRule
import com.devzakaria.dharerhisab.ui.snackbar.SnackbarManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Rule

/** ViewModels on top of the real repositories and an in-memory database. */
abstract class ViewModelTestBase : RepositoryTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    protected val settings = FakeSettingsRepository()
    protected val snackbar = SnackbarManager()
    protected val reminders by lazy { com.devzakaria.dharerhisab.data.repository.RoomReminderRepository(db) }

    private val viewModels = mutableListOf<ViewModel>()

    /** Registers a ViewModel so its work is stopped before the database closes and Main is reset. */
    protected fun <T : ViewModel> T.tracked(): T = also { viewModels += it }

    // Runs before RepositoryTestBase closes the database and before MainDispatcherRule resets Main:
    // otherwise a flow finishing on a background thread can touch Dispatchers.Main while it is being reset.
    @After
    fun stopViewModels() = runBlocking {
        withTimeout(5_000) { viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
    }
}
