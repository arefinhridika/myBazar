package com.example.mybazar.ui

import com.example.mybazar.data.AppTheme
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.TransactionType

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
    val statusMessage: String? = null,
    val lastDeletedItem: ShoppingItem? = null
) {
    val netBalancePaise: Long get() = totalIncomePaise - totalExpensePaise
    val totalIncomeTaka: Double get() = totalIncomePaise / 100.0
    val totalExpenseTaka: Double get() = totalExpensePaise / 100.0
    val netBalanceTaka: Double get() = netBalancePaise / 100.0
}
