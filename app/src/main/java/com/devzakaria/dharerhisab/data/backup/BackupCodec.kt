package com.devzakaria.dharerhisab.data.backup

import com.devzakaria.dharerhisab.domain.model.Category
import com.devzakaria.dharerhisab.domain.model.Direction
import com.devzakaria.dharerhisab.domain.model.RepaymentMethod
import com.devzakaria.dharerhisab.domain.money.Currencies
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.time.LocalDate

/** Stable JSON settings: changing these would change checksums of new backups. */
val BackupJson = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}

sealed interface BackupReadResult {
    data class Ok(val file: BackupFile, val preview: BackupPreview) : BackupReadResult
    data class Problem(val problem: BackupProblem) : BackupReadResult
}

object BackupCodec {

    /** 20 MB is far beyond any realistic ledger; anything larger is refused. */
    const val MAX_BYTES = 20 * 1024 * 1024

    fun checksum(data: BackupData): String {
        val bytes = BackupJson.encodeToString(BackupData.serializer(), data).toByteArray(Charsets.UTF_8)
        return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }

    fun encode(data: BackupData, appVersion: String, exportedAt: String): String =
        BackupJson.encodeToString(
            BackupFile.serializer(),
            BackupFile(appVersion = appVersion, exportedAt = exportedAt, checksum = checksum(data), data = data),
        )

    /** Reads and fully checks a backup. Only an [BackupReadResult.Ok] result may be restored. */
    fun decode(bytes: ByteArray): BackupReadResult {
        if (bytes.size > MAX_BYTES) return BackupReadResult.Problem(BackupProblem.TOO_LARGE)
        val file = runCatching { BackupJson.decodeFromString(BackupFile.serializer(), bytes.toString(Charsets.UTF_8)) }
            .getOrNull()
            ?.takeIf { it.format == BackupFile.FORMAT }
            ?: return BackupReadResult.Problem(BackupProblem.NOT_A_BACKUP)
        if (file.schemaVersion > BackupFile.SCHEMA_VERSION) return BackupReadResult.Problem(BackupProblem.NEWER_VERSION)
        if (checksum(file.data) != file.checksum) return BackupReadResult.Problem(BackupProblem.DAMAGED)
        if (!isValid(file.data)) return BackupReadResult.Problem(BackupProblem.INVALID_DATA)
        val data = file.data
        return BackupReadResult.Ok(file, BackupPreview(data.people.size, data.debts.size, data.repayments.size, file.exportedAt))
    }

    /** The same rules the app enforces when saving, applied to the whole file. */
    internal fun isValid(data: BackupData): Boolean = runCatching {
        val personIds = data.people.map { it.id }
        val debtIds = data.debts.map { it.id }
        require(personIds.size == personIds.toSet().size && debtIds.size == debtIds.toSet().size)
        require(data.repayments.map { it.id }.toSet().size == data.repayments.size)
        require(data.reminders.map { it.debtId }.toSet().size == data.reminders.size)
        require(data.people.all { it.name.isNotBlank() })

        val people = personIds.toSet()
        val debtsById = data.debts.associateBy { it.id }
        data.debts.forEach { debt ->
            require(debt.personId in people)
            Direction.fromKey(debt.direction)
            require(Currencies.isSupported(debt.currency))
            require(debt.amountMinor in 1..Currencies.maxMinor(debt.currency))
            val date = LocalDate.parse(debt.date)
            debt.dueDate?.let { require(!LocalDate.parse(it).isBefore(date)) }
            debt.category?.let { Category.fromKey(it) }
        }
        val repaidByDebt = mutableMapOf<String, Long>()
        data.repayments.forEach { repayment ->
            val debt = requireNotNull(debtsById[repayment.debtId])
            require(repayment.amountMinor > 0)
            LocalDate.parse(repayment.date)
            repayment.method?.let { RepaymentMethod.fromKey(it) }
            repaidByDebt[debt.id] = Math.addExact(repaidByDebt[debt.id] ?: 0L, repayment.amountMinor)
        }
        // Never more repaid than lent or borrowed.
        require(repaidByDebt.all { (id, repaid) -> repaid <= debtsById.getValue(id).amountMinor })
        data.reminders.forEach { reminder ->
            require(reminder.debtId in debtsById)
            reminder.customDate?.let { LocalDate.parse(it) }
        }
    }.isSuccess
}
