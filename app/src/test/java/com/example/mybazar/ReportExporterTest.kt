package com.example.mybazar

import com.example.mybazar.data.AppLanguage
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.TransactionType
import com.example.mybazar.util.ReportExporter
import com.example.mybazar.util.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportExporterTest {

    @Test
    fun csvEscape_quotesCommasAndQuotes() {
        assertEquals("চাল", ReportExporter.csvEscape("চাল"))
        assertEquals("\"চাল, ডাল\"", ReportExporter.csvEscape("চাল, ডাল"))
        assertEquals("\"বল\"\"হয়েছে\"\"\"", ReportExporter.csvEscape("বল\"হয়েছে\""))
    }

    @Test
    fun buildCsvContent_includesUtf8BomAndRows() {
        val items = listOf(
            ShoppingItem(id = 1, name = "চাল, মিনিকেট", amountPaise = 50050L, type = TransactionType.EXPENSE, timestamp = 1700000000000L),
            ShoppingItem(id = 2, name = "বেতন", amountPaise = 2500000L, type = TransactionType.INCOME, timestamp = 1700003600000L)
        )
        val csv = ReportExporter.buildCsvContent(items)
        assertTrue(csv.startsWith("\uFEFFDate,Type,Name,Amount (BDT),Amount (Paise)\n"))
        assertTrue(csv.contains("INCOME,বেতন,25000.00,2500000"))
        assertTrue(csv.contains("EXPENSE,\"চাল, মিনিকেট\",500.50,50050"))
    }

    @Test
    fun buildTextSummary_localizesBengaliAndEnglish() {
        val items = listOf(
            ShoppingItem(id = 1, name = "বেতন", amountPaise = 1000000L, type = TransactionType.INCOME, timestamp = 1700000000000L),
            ShoppingItem(id = 2, name = "চাল", amountPaise = 50000L, type = TransactionType.EXPENSE, timestamp = 1700003600000L)
        )
        val month = YearMonth(2026, 12)
        val bn = ReportExporter.buildTextSummary(items, month, AppLanguage.BENGALI)
        assertTrue(bn.contains("আমার বাজার"))
        assertTrue(bn.contains("মোট জমা"))
        assertTrue(bn.contains("মোট খরচ"))
        assertTrue(bn.contains("চাল"))

        val en = ReportExporter.buildTextSummary(items, month, AppLanguage.ENGLISH)
        assertTrue(en.contains("My Bazar"))
        assertTrue(en.contains("Total Income"))
        assertTrue(en.contains("Total Expense"))
        assertTrue(en.contains("December 2026"))
    }
}
