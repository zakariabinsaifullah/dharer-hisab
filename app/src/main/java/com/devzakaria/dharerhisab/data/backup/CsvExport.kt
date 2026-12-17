package com.devzakaria.dharerhisab.data.backup

import com.devzakaria.dharerhisab.domain.ledger.DebtStatusResolver
import com.devzakaria.dharerhisab.domain.model.Money
import com.devzakaria.dharerhisab.domain.money.MoneyFormatter
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Spreadsheet export. Column names and codes are English and amounts use ASCII digits with a dot, so
 * other programs can read the numbers; names and notes keep their original Bangla or English text.
 */
object CsvExport {

    private const val BOM = "\uFEFF"

    fun zip(data: BackupData, today: LocalDate): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("debts.csv"))
            zip.write(debtsCsv(data, today).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("repayments.csv"))
            zip.write(repaymentsCsv(data).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return out.toByteArray()
    }

    fun debtsCsv(data: BackupData, today: LocalDate): String {
        val names = data.people.associate { it.id to it.name }
        val repaid = data.repayments.groupBy { it.debtId }.mapValues { (_, list) -> list.sumOf { it.amountMinor } }
        val rows = data.debts.map { d ->
            val paid = repaid[d.id] ?: 0L
            val status = DebtStatusResolver.resolve(d.amountMinor, paid, d.dueDate?.let(LocalDate::parse), today)
            listOf(
                d.id, names[d.personId].orEmpty(), d.direction, plain(d.amountMinor, d.currency), d.currency,
                d.date, d.dueDate.orEmpty(), plain(paid, d.currency), plain(d.amountMinor - paid, d.currency),
                status.name.lowercase(), d.category.orEmpty(), d.description.orEmpty(), d.notes.orEmpty(),
            )
        }
        return table(
            listOf("id", "person", "direction", "amount", "currency", "date", "due_date", "repaid", "remaining", "status", "category", "description", "notes"),
            rows,
        )
    }

    fun repaymentsCsv(data: BackupData): String {
        val debts = data.debts.associateBy { it.id }
        val names = data.people.associate { it.id to it.name }
        val rows = data.repayments.mapNotNull { r ->
            val debt = debts[r.debtId] ?: return@mapNotNull null
            listOf(
                r.id, r.debtId, names[debt.personId].orEmpty(), debt.direction, plain(r.amountMinor, debt.currency),
                debt.currency, r.date, r.method.orEmpty(), r.note.orEmpty(),
            )
        }
        return table(listOf("id", "record_id", "person", "direction", "amount", "currency", "date", "method", "note"), rows)
    }

    private fun plain(minor: Long, currency: String) = MoneyFormatter.plain(Money(minor, currency))

    private fun table(header: List<String>, rows: List<List<String>>): String =
        BOM + (listOf(header) + rows).joinToString("\r\n", postfix = "\r\n") { row -> row.joinToString(",") { escape(it) } }

    /** RFC 4180 quoting; a leading = + - @ is prefixed so spreadsheets never run it as a formula. */
    internal fun escape(value: String): String {
        val safe = if (value.isNotEmpty() && value[0] in "=+-@" && value.toDoubleOrNull() == null) "'$value" else value
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }
}
