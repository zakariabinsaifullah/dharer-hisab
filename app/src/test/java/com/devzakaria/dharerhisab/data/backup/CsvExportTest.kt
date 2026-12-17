package com.devzakaria.dharerhisab.data.backup

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.ByteArrayInputStream
import java.time.LocalDate
import java.util.zip.ZipInputStream

class CsvExportTest {

    private val today = LocalDate.of(2026, 12, 15)
    private val data = BackupData(
        people = listOf(BackupPerson("p1", "রহিম, \"বড় ভাই\"", createdAt = 1, updatedAt = 1)),
        debts = listOf(BackupDebt("d1", "p1", "lent", 150_050, "BDT", "2026-12-01", "2026-12-10", "=HYPERLINK(\"x\")", null, "line1\nline2", false, 2, 2)),
        repayments = listOf(BackupRepayment("r1", "d1", 50_000, "2026-12-05", "bkash", null, 3, 3)),
    )

    @Test
    fun `starts with a BOM so Excel reads Bangla correctly`() {
        assertThat(CsvExport.debtsCsv(data, today)).startsWith("\uFEFFid,person,direction,amount")
    }

    @Test
    fun `values are quoted, amounts are plain, status is computed`() {
        val row = CsvExport.debtsCsv(data, today).lines()[1]
        assertThat(row).startsWith("d1,\"রহিম, \"\"বড় ভাই\"\"\",lent,1500.50,BDT,2026-12-01,2026-12-10,500,1000.50,overdue,")
        // A value starting with = is never run as a spreadsheet formula.
        assertThat(row).contains("\"'=HYPERLINK(\"\"x\"\")\"")
    }

    @Test
    fun `repayments name their record and person`() {
        val row = CsvExport.repaymentsCsv(data).lines()[1]
        assertThat(row).isEqualTo("r1,d1,\"রহিম, \"\"বড় ভাই\"\"\",lent,500,BDT,2026-12-05,bkash,")
    }

    @Test
    fun `zip contains both files`() {
        val names = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(CsvExport.zip(data, today))).use { zip ->
            while (true) names += (zip.nextEntry ?: break).name
        }
        assertThat(names).containsExactly("debts.csv", "repayments.csv")
    }

    @Test
    fun `escaping rules`() {
        assertThat(CsvExport.escape("plain")).isEqualTo("plain")
        assertThat(CsvExport.escape("-500")).isEqualTo("-500")
        assertThat(CsvExport.escape("+880171")).isEqualTo("+880171")
        assertThat(CsvExport.escape("@sum")).isEqualTo("'@sum")
        assertThat(CsvExport.escape("a\"b")).isEqualTo("\"a\"\"b\"")
    }
}
