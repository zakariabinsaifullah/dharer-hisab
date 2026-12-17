package com.devzakaria.dharerhisab.data.backup

import kotlinx.serialization.Serializable

/**
 * The backup file. Plain, readable JSON so a user (or a future version of the app) can always get the
 * data back. [checksum] is the SHA-256 of [data] encoded with [BackupJson], so damage is detected.
 * Amounts are integer minor units (poisha) with their currency; dates are ISO dates (2026-12-15).
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val schemaVersion: Int = SCHEMA_VERSION,
    val appVersion: String,
    val exportedAt: String,
    val checksum: String,
    val data: BackupData,
) {
    companion object {
        const val FORMAT = "dharer-hisab-backup"
        const val SCHEMA_VERSION = 1
    }
}

@Serializable
data class BackupData(
    val people: List<BackupPerson>,
    val debts: List<BackupDebt>,
    val repayments: List<BackupRepayment>,
    val reminders: List<BackupReminder> = emptyList(),
)

@Serializable
data class BackupPerson(
    val id: String,
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    val notes: String? = null,
    val archived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupDebt(
    val id: String,
    val personId: String,
    /** "lent" or "borrowed". */
    val direction: String,
    val amountMinor: Long,
    val currency: String,
    val date: String,
    val dueDate: String? = null,
    val description: String? = null,
    val category: String? = null,
    val notes: String? = null,
    val archived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupRepayment(
    val id: String,
    val debtId: String,
    val amountMinor: Long,
    val date: String,
    val method: String? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupReminder(
    val debtId: String,
    val daysBefore: Int? = null,
    val onDueDate: Boolean = false,
    val overdueEveryDays: Int? = null,
    val customDate: String? = null,
)

/** What a backup contains, shown before restoring. */
data class BackupPreview(
    val people: Int,
    val records: Int,
    val repayments: Int,
    val exportedAt: String,
)

/** Why a file cannot be restored. Nothing is changed in any of these cases. */
enum class BackupProblem {
    /** Not a Dharer Hisab backup, or not readable JSON. */
    NOT_A_BACKUP,

    /** Made by a newer version of the app; update the app first. */
    NEWER_VERSION,

    /** The checksum does not match: the file was changed or damaged. */
    DAMAGED,

    /** Readable, but the data breaks the app's rules (missing people, overpayments...). */
    INVALID_DATA,

    /** Larger than any real backup; refused to protect the phone. */
    TOO_LARGE,
}
