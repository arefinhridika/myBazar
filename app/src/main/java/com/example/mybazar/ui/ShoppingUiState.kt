package com.example.mybazar.ui

import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.TimestampBounds
import com.example.mybazar.data.TransactionType
import com.example.mybazar.util.YearMonth

enum class AppTab {
    HOME,
    INSIGHTS
}

enum class TransactionFilter {
    ALL,
    INCOME,
    EXPENSE
}

data class DraftItem(
    val rawText: String,
    val name: String,
    val amountPaise: Long,
    val type: TransactionType = TransactionType.EXPENSE,
    val autoDetectedIncome: Boolean = false
) {
    val taka: Double get() = amountPaise / 100.0
}

data class ShoppingUiState(
    val currentTab: AppTab = AppTab.HOME,
    val items: List<ShoppingItem> = emptyList(),
    val allItems: List<ShoppingItem> = emptyList(),
    val totalIncomePaise: Long = 0L,
    val totalExpensePaise: Long = 0L,
    val isLoading: Boolean = false,
    val draftItem: DraftItem? = null,
    val showManualAddDialog: Boolean = false,
    val showVoiceRecordDialog: Boolean = false,
    val showThemeDialog: Boolean = false,
    val showSttDialog: Boolean = false,
    val showLanguageDialog: Boolean = false,
    val showCloudSyncDialog: Boolean = false,
    val showMoreMenu: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedAtMs: Long? = null,
    val selectedMonth: YearMonth? = null, // null = all time
    val selectedFilter: TransactionFilter = TransactionFilter.ALL,
    val availableMonths: List<YearMonth?> = listOf(null),
    val statusMessage: String? = null,
    val lastDeletedItem: ShoppingItem? = null,
    val pendingDeleteItem: ShoppingItem? = null,
    val editingItem: ShoppingItem? = null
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

    companion object {
        /**
         * One "সব সময়" entry followed by every calendar month from the newest
         * transaction (or the current month, whichever is later) back to the oldest.
         * A selection outside that span is kept so deleting a month's last item
         * does not move the user to a different view.
         */
        fun monthOptions(
            bounds: TimestampBounds,
            selectedMonth: YearMonth?,
            now: YearMonth = YearMonth.current()
        ): List<YearMonth?> {
            val earliest = YearMonth.fromTimestamp(bounds.minTimestamp)
            val latestData = YearMonth.fromTimestamp(bounds.maxTimestamp)
            val latest = if (latestData != null && latestData > now) latestData else now

            val months = if (earliest == null) {
                emptyList()
            } else {
                generateSequence(latest) { it.previous() }
                    .takeWhile { it >= earliest }
                    .toList()
            }

            val withSelection = if (selectedMonth != null && selectedMonth !in months) {
                (months + selectedMonth).sortedDescending()
            } else {
                months
            }
            return listOf<YearMonth?>(null) + withSelection
        }
    }
}
