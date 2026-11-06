package com.example.mybazar.ui

import com.example.mybazar.data.AppTheme
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.TransactionType
import com.example.mybazar.util.YearMonth

enum class TransactionFilter {
    ALL,
    INCOME,
    EXPENSE
}

data class DraftItem(
    val rawText: String,
    val name: String,
    val amountPaise: Long,
    val type: TransactionType = TransactionType.EXPENSE
) {
    val taka: Double get() = amountPaise / 100.0
}

data class ShoppingUiState(
    val items: List<ShoppingItem> = emptyList(),
    val totalIncomePaise: Long = 0L,
    val totalExpensePaise: Long = 0L,
    val isLoading: Boolean = false,
    val draftItem: DraftItem? = null,
    val showManualAddDialog: Boolean = false,
    val showVoiceRecordDialog: Boolean = false,
    val showThemeDialog: Boolean = false,
    val showMoreMenu: Boolean = false,
    val appTheme: AppTheme = AppTheme.SYSTEM,
    val selectedMonth: YearMonth? = null, // null = all time
    val selectedFilter: TransactionFilter = TransactionFilter.ALL,
    val availableMonths: List<YearMonth?> = listOf(null),
    val statusMessage: String? = null,
    val lastDeletedItem: ShoppingItem? = null
) {
    val netBalancePaise: Long get() = totalIncomePaise - totalExpensePaise

    val canGoPrevious: Boolean
        get() = availableMonths.indexOf(selectedMonth).let { it in 0 until availableMonths.lastIndex }
    val canGoNext: Boolean
        get() = availableMonths.indexOf(selectedMonth) > 0

    val filteredItems: List<ShoppingItem>
        get() = when (selectedFilter) {
            TransactionFilter.ALL -> items
            TransactionFilter.INCOME -> items.filter { it.type == TransactionType.INCOME }
            TransactionFilter.EXPENSE -> items.filter { it.type == TransactionType.EXPENSE }
        }
}
