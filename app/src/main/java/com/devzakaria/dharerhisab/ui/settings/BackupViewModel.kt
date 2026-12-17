package com.devzakaria.dharerhisab.ui.settings

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.data.backup.BackupCodec
import com.devzakaria.dharerhisab.data.backup.BackupFile
import com.devzakaria.dharerhisab.data.backup.BackupManager
import com.devzakaria.dharerhisab.data.backup.BackupPreview
import com.devzakaria.dharerhisab.data.backup.BackupProblem
import com.devzakaria.dharerhisab.data.backup.BackupReadResult
import com.devzakaria.dharerhisab.data.backup.DocumentStore
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.ui.snackbar.SnackbarManager
import com.devzakaria.dharerhisab.ui.snackbar.SnackbarMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BackupUiState(
    val busy: Boolean = false,
    /** A checked backup waiting for the user to confirm the restore. */
    val restorePreview: BackupPreview? = null,
)

/** Backup, restore and CSV export. Files are chosen by the user in the system file picker. */
@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backups: BackupManager,
    private val documents: DocumentStore,
    private val snackbar: SnackbarManager,
    private val time: TimeProvider,
) : ViewModel() {

    private val state = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = state.asStateFlow()
    private var pendingRestore: BackupFile? = null

    fun backupFileName() = "dharer-hisab-backup-${time.today()}.json"
    fun exportFileName() = "dharer-hisab-export-${time.today()}.zip"

    fun exportBackup(uri: Uri) = work(R.string.backup_saved, R.string.backup_save_failed) {
        documents.write(uri, backups.createBackup().toByteArray(Charsets.UTF_8))
    }

    fun exportCsv(uri: Uri) = work(R.string.export_saved, R.string.export_failed) {
        documents.write(uri, backups.createCsvExport())
    }

    /** Reads and checks the chosen file; shows a preview, or explains why it cannot be used. */
    fun pickRestoreFile(uri: Uri) {
        viewModelScope.launch {
            state.update { it.copy(busy = true) }
            val result = runCatching { BackupCodec.decode(documents.read(uri, BackupCodec.MAX_BYTES)) }
                .getOrElse { BackupReadResult.Problem(BackupProblem.NOT_A_BACKUP) }
            when (result) {
                is BackupReadResult.Ok -> {
                    pendingRestore = result.file
                    state.update { it.copy(busy = false, restorePreview = result.preview) }
                }
                is BackupReadResult.Problem -> {
                    state.update { it.copy(busy = false) }
                    snackbar.show(SnackbarMessage(result.problem.messageRes()))
                }
            }
        }
    }

    fun confirmRestore() {
        val file = pendingRestore ?: return
        pendingRestore = null
        state.update { it.copy(restorePreview = null) }
        work(R.string.restore_done, R.string.restore_failed) { backups.restore(file) }
    }

    fun cancelRestore() {
        pendingRestore = null
        state.update { it.copy(restorePreview = null) }
    }

    private fun work(@StringRes success: Int, @StringRes failure: Int, block: suspend () -> Unit) {
        viewModelScope.launch {
            state.update { it.copy(busy = true) }
            val ok = runCatching { block() }.isSuccess
            state.update { it.copy(busy = false) }
            snackbar.show(SnackbarMessage(if (ok) success else failure))
        }
    }
}

@StringRes
fun BackupProblem.messageRes(): Int = when (this) {
    BackupProblem.NOT_A_BACKUP -> R.string.restore_not_a_backup
    BackupProblem.NEWER_VERSION -> R.string.restore_newer_version
    BackupProblem.DAMAGED -> R.string.restore_damaged
    BackupProblem.INVALID_DATA -> R.string.restore_invalid
    BackupProblem.TOO_LARGE -> R.string.restore_too_large
}
