package com.example.mybazar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.ShoppingRepository
import com.example.mybazar.voice.BanglaPriceParser
import com.example.mybazar.voice.ParseResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ShoppingViewModel(
    private val repository: ShoppingRepository
) : ViewModel() {

    private val _internalState = MutableStateFlow(ShoppingUiState())

    val uiState: StateFlow<ShoppingUiState> = combine(
        repository.allItems,
        repository.totalTaka,
        _internalState
    ) { items, total, internal ->
        internal.copy(
            items = items,
            totalTaka = total ?: 0.0,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ShoppingUiState(isLoading = true)
    )

    fun processVoiceResults(recognizedTexts: List<String>?) {
        if (recognizedTexts.isNullOrEmpty()) {
            _internalState.update {
                it.copy(
                    statusMessage = "কোন কণ্ঠস্বর পাওয়া যায়নি (No voice recognized)",
                    showManualAddDialog = true
                )
            }
            return
        }

        val parsed = recognizedTexts.map { BanglaPriceParser.parse(it) }
        val bestSuccess = parsed.filterIsInstance<ParseResult.Success>().firstOrNull()

        if (bestSuccess != null) {
            _internalState.update {
                it.copy(
                    draftItem = DraftItem(
                        rawText = bestSuccess.rawText,
                        name = bestSuccess.name,
                        taka = bestSuccess.taka
                    ),
                    showManualAddDialog = false,
                    statusMessage = "শোনা গেছে: \"${bestSuccess.rawText}\""
                )
            }
        } else {
            val firstText = recognizedTexts.firstOrNull() ?: ""
            val failure = parsed.firstOrNull() as? ParseResult.Failure
            val suggestedName = failure?.suggestedName?.ifBlank { firstText } ?: firstText
            _internalState.update {
                it.copy(
                    draftItem = DraftItem(
                        rawText = firstText,
                        name = suggestedName,
                        taka = 0.0
                    ),
                    showManualAddDialog = false,
                    statusMessage = "শোনা গেছে: \"$firstText\" (দাম উদ্ধার করা যায়নি, দাম লিখুন)"
                )
            }
        }
    }

    fun processVoiceResult(recognizedText: String?) {
        processVoiceResults(if (recognizedText != null) listOf(recognizedText) else null)
    }

    fun confirmSave(name: String, taka: Double) {
        if (name.isBlank() || taka <= 0) return

        viewModelScope.launch {
            repository.addItem(name = name.trim(), taka = taka)
            _internalState.update {
                it.copy(
                    draftItem = null,
                    showManualAddDialog = false,
                    statusMessage = "\"${name.trim()}\" ৳${String.format("%.2f", taka)} যোগ করা হয়েছে"
                )
            }
        }
    }

    fun dismissDraftDialog() {
        _internalState.update { it.copy(draftItem = null) }
    }

    fun openManualAddDialog() {
        _internalState.update { it.copy(showManualAddDialog = true) }
    }

    fun dismissManualAddDialog() {
        _internalState.update { it.copy(showManualAddDialog = false) }
    }

    fun deleteItem(item: ShoppingItem) {
        viewModelScope.launch {
            repository.deleteItem(item)
            _internalState.update {
                it.copy(
                    lastDeletedItem = item,
                    statusMessage = "\"${item.name}\" মুছে ফেলা হয়েছে"
                )
            }
        }
    }

    fun undoDelete() {
        val deleted = _internalState.value.lastDeletedItem ?: return
        viewModelScope.launch {
            repository.restoreItem(deleted)
            _internalState.update {
                it.copy(
                    lastDeletedItem = null,
                    statusMessage = "\"${deleted.name}\" আবার পুনরুদ্ধার করা হয়েছে"
                )
            }
        }
    }

    fun clearStatusMessage() {
        _internalState.update { it.copy(statusMessage = null) }
    }
}
