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

    fun processVoiceResult(recognizedText: String?) {
        if (recognizedText.isNullOrBlank()) {
            _internalState.update {
                it.copy(
                    statusMessage = "কোন কণ্ঠস্বর পাওয়া যায়নি (No voice recognized)",
                    showManualAddDialog = true
                )
            }
            return
        }

        when (val parseResult = BanglaPriceParser.parse(recognizedText)) {
            is ParseResult.Success -> {
                _internalState.update {
                    it.copy(
                        draftItem = DraftItem(
                            rawText = parseResult.rawText,
                            name = parseResult.name,
                            taka = parseResult.taka
                        ),
                        statusMessage = "শোনা গেছে: \"$recognizedText\""
                    )
                }
            }
            is ParseResult.Failure -> {
                _internalState.update {
                    it.copy(
                        statusMessage = "শোনা গেছে: \"$recognizedText\" (দাম উদ্ধার করা যায়নি, হাতে লিখুন)",
                        showManualAddDialog = true
                    )
                }
            }
        }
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
