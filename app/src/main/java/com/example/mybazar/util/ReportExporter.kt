package com.example.mybazar.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.mybazar.data.AppLanguage
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.TransactionType
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    private const val UTF8_BOM = "\uFEFF"

    private val ISO_DATE_FORMAT = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH)
    }

    fun buildCsvContent(items: List<ShoppingItem>): String = buildString {
        append(UTF8_BOM)
        append("Date,Type,Name,Amount (BDT),Amount (Paise)\n")
        val sorted = items.sortedByDescending { it.timestamp }
        for (item in sorted) {
            val dateStr = ISO_DATE_FORMAT.get()!!.format(Date(item.timestamp))
            val bdtStr = String.format(Locale.ENGLISH, "%.2f", item.amountPaise / 100.0)
            append(csvEscape(dateStr))
            append(',')
            append(csvEscape(item.type.name))
            append(',')
            append(csvEscape(item.name))
            append(',')
            append(csvEscape(bdtStr))
            append(',')
            append(item.amountPaise)
            append('\n')
        }
    }

    fun buildTextSummary(
        items: List<ShoppingItem>,
        selectedMonth: YearMonth?,
        language: AppLanguage
    ): String {
        val strings = stringsFor(language)
        val periodLabel = selectedMonth?.displayNameFor(language) ?: strings.allTime
        var totalIncome = 0L
        var totalExpense = 0L
        for (item in items) {
            if (item.type == TransactionType.INCOME) totalIncome += item.amountPaise
            else totalExpense += item.amountPaise
        }
        val netBalance = totalIncome - totalExpense

        return buildString {
            appendLine(strings.summaryHeader(periodLabel))
            appendLine("────────────────────────")
            appendLine("${strings.totalIncome}: ${MoneyUtils.formatAmount(totalIncome, language = language)}")
            appendLine("${strings.totalExpense}: ${MoneyUtils.formatAmount(totalExpense, language = language)}")
            appendLine("${strings.summaryNetLabel}: ${MoneyUtils.formatAmount(netBalance, language = language)}")
            appendLine(strings.countLabel(items.size))
            if (items.isNotEmpty()) {
                appendLine()
                for (item in items.sortedByDescending { it.timestamp }) {
                    val date = DateTimeUtils.formatFullDate(item.timestamp, language = language)
                    val typeLabel = if (item.type == TransactionType.INCOME) strings.income else strings.expense
                    val amount = MoneyUtils.formatAmount(item.amountPaise, language = language)
                    appendLine(strings.summaryLine(date, typeLabel, item.name, amount))
                }
            }
        }.trimEnd()
    }

    fun writeCsvFile(context: Context, items: List<ShoppingItem>, selectedMonth: YearMonth?): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val suffix = if (selectedMonth != null) {
            String.format(Locale.ENGLISH, "%04d_%02d", selectedMonth.year, selectedMonth.month)
        } else {
            "all"
        }
        val file = File(exportDir, "mybazar_$suffix.csv")
        file.writeText(buildCsvContent(items), Charsets.UTF_8)
        return file
    }

    fun shareCsv(context: Context, items: List<ShoppingItem>, selectedMonth: YearMonth?, chooserTitle: String): Boolean {
        return try {
            val file = writeCsvFile(context, items, selectedMonth)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareTextSummary(
        context: Context,
        items: List<ShoppingItem>,
        selectedMonth: YearMonth?,
        language: AppLanguage,
        chooserTitle: String
    ): Boolean {
        return try {
            val text = buildTextSummary(items, selectedMonth, language)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
            true
        } catch (_: Exception) {
            false
        }
    }

    internal fun csvEscape(value: String): String {
        val needsQuoting = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuoting) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }
}
