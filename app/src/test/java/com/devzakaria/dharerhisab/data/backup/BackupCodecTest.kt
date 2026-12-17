package com.devzakaria.dharerhisab.data.backup

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BackupCodecTest {

    private val data = BackupData(
        people = listOf(BackupPerson("p1", "রহিম", phone = "01700000000", createdAt = 1, updatedAt = 1)),
        debts = listOf(BackupDebt("d1", "p1", "lent", 100_000, "BDT", "2026-12-01", "2026-12-20", "bazar", "family", null, false, 2, 2)),
        repayments = listOf(BackupRepayment("r1", "d1", 40_000, "2026-12-05", "bkash", null, 3, 3)),
        reminders = listOf(BackupReminder("d1", 1, true, 3, null)),
    )

    private fun decode(text: String) = BackupCodec.decode(text.toByteArray())
    private fun encoded(d: BackupData = data) = BackupCodec.encode(d, "1.0.0", "2026-12-15T10:00:00Z")

    @Test
    fun `round trip keeps every value`() {
        val result = decode(encoded()) as BackupReadResult.Ok
        assertThat(result.file.data).isEqualTo(data)
        assertThat(result.preview).isEqualTo(BackupPreview(1, 1, 1, "2026-12-15T10:00:00Z"))
    }

    @Test
    fun `a changed file is detected as damaged`() {
        val tampered = encoded().replace("100000", "900000")
        assertThat(decode(tampered)).isEqualTo(BackupReadResult.Problem(BackupProblem.DAMAGED))
    }

    @Test
    fun `other files are not backups`() {
        assertThat(decode("hello")).isEqualTo(BackupReadResult.Problem(BackupProblem.NOT_A_BACKUP))
        assertThat(decode("""{"format":"something-else","appVersion":"1","exportedAt":"x","checksum":"x","data":{"people":[],"debts":[],"repayments":[]}}"""))
            .isEqualTo(BackupReadResult.Problem(BackupProblem.NOT_A_BACKUP))
        assertThat(BackupCodec.decode(ByteArray(BackupCodec.MAX_BYTES + 1)))
            .isEqualTo(BackupReadResult.Problem(BackupProblem.TOO_LARGE))
    }

    @Test
    fun `backups from a newer app version are refused`() {
        val newer = encoded().replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")
        assertThat(decode(newer)).isEqualTo(BackupReadResult.Problem(BackupProblem.NEWER_VERSION))
    }

    @Test
    fun `data that breaks the app's rules is refused even with a valid checksum`() {
        fun invalid(d: BackupData) = assertThat(decode(encoded(d))).isEqualTo(BackupReadResult.Problem(BackupProblem.INVALID_DATA))
        invalid(data.copy(debts = listOf(data.debts[0].copy(personId = "missing"))))
        invalid(data.copy(repayments = listOf(data.repayments[0].copy(amountMinor = 100_001))))
        invalid(data.copy(debts = listOf(data.debts[0].copy(currency = "XYZ"))))
        invalid(data.copy(debts = listOf(data.debts[0].copy(direction = "gift"))))
        invalid(data.copy(debts = listOf(data.debts[0].copy(amountMinor = 0))))
        invalid(data.copy(debts = listOf(data.debts[0].copy(dueDate = "2026-11-01"))))
        invalid(data.copy(people = data.people + data.people))
        invalid(data.copy(people = listOf(data.people[0].copy(name = " "))))
        invalid(data.copy(reminders = listOf(BackupReminder("missing"))))
    }

    @Test
    fun `unknown extra fields from future versions are ignored`() {
        val withExtra = encoded().replaceFirst("{", "{\n  \"futureField\": true,")
        assertThat(decode(withExtra)).isInstanceOf(BackupReadResult.Ok::class.java)
    }
}
