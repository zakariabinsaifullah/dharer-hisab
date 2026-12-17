package com.devzakaria.dharerhisab.ui.snackbar

import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import javax.inject.Inject
import javax.inject.Singleton

data class SnackbarMessage(
    @param:StringRes val message: Int,
    @param:StringRes val actionLabel: Int? = null,
    /** Runs when the action ("Undo") is tapped. */
    val onAction: (suspend () -> Unit)? = null,
)

/**
 * App-wide messages, so a screen can say "Record deleted · Undo" and then close:
 * the message is still shown on the screen the user returns to.
 */
@Singleton
class SnackbarManager @Inject constructor() {
    private val channel = Channel<SnackbarMessage>(Channel.BUFFERED)
    val messages: Flow<SnackbarMessage> = channel.receiveAsFlow()

    fun show(message: SnackbarMessage) {
        channel.trySend(message)
    }
}

/** The one snackbar host, provided by the app shell and placed by each screen's Scaffold. */
val LocalSnackbarHostState = staticCompositionLocalOf { SnackbarHostState() }
