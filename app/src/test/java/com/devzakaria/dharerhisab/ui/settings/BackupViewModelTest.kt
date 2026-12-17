package com.devzakaria.dharerhisab.ui.settings

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.devzakaria.dharerhisab.R
import com.devzakaria.dharerhisab.data.backup.BackupManager
import com.devzakaria.dharerhisab.data.backup.DocumentStore
import com.devzakaria.dharerhisab.ui.ViewModelTestBase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** In-memory stand-in for files chosen in the system picker. */
class FakeDocuments : DocumentStore {
    val files = mutableMapOf<Uri, ByteArray>()
    override suspend fun write(uri: Uri, bytes: ByteArray) {
        files[uri] = bytes
    }
    override suspend fun read(uri: Uri, limit: Int): ByteArray = files[uri] ?: error("missing")
}

@RunWith(RobolectricTestRunner::class)
class BackupViewModelTest : ViewModelTestBase() {

    private val documents = FakeDocuments()
    private val backup = Uri.parse("content://test/backup.json")
    private val viewModel by lazy {
        BackupViewModel(BackupManager(ApplicationProvider.getApplicationContext(), db, time), documents, snackbar, time).tracked()
    }

    @Test
    fun `back up, preview the file, then restore it after confirming`() = runTest {
        addDebt(addPerson("Rahim"), amountMinor = 100_000)
        assertThat(viewModel.backupFileName()).isEqualTo("dharer-hisab-backup-$today.json")

        viewModel.exportBackup(backup)
        assertThat(snackbar.messages.first().message).isEqualTo(R.string.backup_saved)
        assertThat(documents.files[backup]!!.decodeToString()).contains("\"format\": \"dharer-hisab-backup\"")

        addDebt(addPerson("Later"), amountMinor = 1)
        viewModel.pickRestoreFile(backup)
        val preview = viewModel.uiState.first { it.restorePreview != null }.restorePreview!!
        assertThat(preview.records).isEqualTo(1)
        assertThat(ledger.observeDebtSummaries().first()).hasSize(2) // nothing changes before confirming

        viewModel.confirmRestore()
        assertThat(snackbar.messages.first().message).isEqualTo(R.string.restore_done)
        assertThat(ledger.observeDebtSummaries().first().single().personName).isEqualTo("Rahim")
    }

    @Test
    fun `a wrong file explains itself and changes nothing`() = runTest {
        addDebt(addPerson())
        val other = Uri.parse("content://test/photo.jpg")
        documents.files[other] = byteArrayOf(1, 2, 3)
        viewModel.pickRestoreFile(other)
        assertThat(snackbar.messages.first().message).isEqualTo(R.string.restore_not_a_backup)
        assertThat(viewModel.uiState.value.restorePreview).isNull()
        assertThat(ledger.observeDebtSummaries().first()).hasSize(1)
    }

    @Test
    fun `cancelling a restore keeps the current records`() = runTest {
        addDebt(addPerson())
        viewModel.exportBackup(backup)
        snackbar.messages.first()
        viewModel.pickRestoreFile(backup)
        viewModel.uiState.first { it.restorePreview != null }
        viewModel.cancelRestore()
        assertThat(viewModel.uiState.value.restorePreview).isNull()
        viewModel.confirmRestore() // nothing pending: no effect
        assertThat(ledger.observeDebtSummaries().first()).hasSize(1)
    }
}
