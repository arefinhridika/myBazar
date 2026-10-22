package com.example.mybazar.ui

import com.example.mybazar.data.ShoppingItem

data class DraftItem(
    val rawText: String,
    val name: String,
    val taka: Double
)

data class ShoppingUiState(
    val items: List<ShoppingItem> = emptyList(),
    val totalTaka: Double = 0.0,
    val isLoading: Boolean = false,
    val draftItem: DraftItem? = null,
    val showManualAddDialog: Boolean = false,
    val showVoiceRecordDialog: Boolean = false,
    val statusMessage: String? = null,
    val lastDeletedItem: ShoppingItem? = null
)
