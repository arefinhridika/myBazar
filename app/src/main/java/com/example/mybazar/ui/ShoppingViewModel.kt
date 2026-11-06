package com.example.mybazar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mybazar.data.AppTheme
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.ShoppingRepository
import com.example.mybazar.data.ThemePreferences
import com.example.mybazar.data.TransactionType
import com.example.mybazar.util.MoneyUtils
import com.example.mybazar.voice.BanglaPriceParser
import com.example.mybazar.voice.ElevenLabsConfig
import com.example.mybazar.voice.ElevenLabsScribeClient
import com.example.mybazar.voice.ElevenLabsUserClient
import com.example.mybazar.voice.ParseResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class ShoppingViewModel(
    private val repository: ShoppingRepository,
    private val themePreferences: ThemePreferences
) : ViewModel() {

    private val _internalState = MutableStateFlow(ShoppingUiState())

    val uiState: StateFlow<ShoppingUiState> = combine(
        repository.allItems,
        repository.totalIncomePaise,
        repository.totalExpensePaise,
        themePreferences.themeFlow,
        _internalState
    ) { items, totalIncome, totalExpense, currentTheme, internal ->
        internal.copy(
            items = items,
            totalIncomePaise = totalIncome,
            totalExpensePaise = totalExpense,
            appTheme = currentTheme,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ShoppingUiState(isLoading = true)
    )

    fun openMoreMenu() {
        _internalState.update { it.copy(showMoreMenu = true) }
    }

    fun closeMoreMenu() {
        _internalState.update { it.copy(showMoreMenu = false) }
    }

    fun openThemeDialog() {
        _internalState.update { it.copy(showMoreMenu = false, showThemeDialog = true) }
    }

    fun closeThemeDialog() {
        _internalState.update { it.copy(showThemeDialog = false) }
    }

    fun setAppTheme(theme: AppTheme) {
        themePreferences.setTheme(theme)
        closeThemeDialog()
    }

    fun openVoiceRecordDialog() {
        _internalState.update { it.copy(showVoiceRecordDialog = true) }
    }

    fun dismissVoiceRecordDialog() {
        _internalState.update { it.copy(showVoiceRecordDialog = false) }
    }

    fun processAudioFile(audioFile: File, onFallbackToGoogle: () -> Unit) {
        dismissVoiceRecordDialog()
        viewModelScope.launch {
            if (ElevenLabsConfig.apiKey.isNotBlank() && ElevenLabsUserClient.isAvailable) {
                val result = ElevenLabsScribeClient.transcribeAudioFile(audioFile)
                if (result.isSuccess) {
                    val transcribedText = result.getOrNull()
                    if (!transcribedText.isNullOrBlank()) {
                        val parsed = BanglaPriceParser.parse(transcribedText)
                        if (parsed is ParseResult.Success) {
                            val amountPaise = MoneyUtils.doubleTakaToPaise(parsed.taka)
                            _internalState.update {
                                it.copy(
                                    draftItem = DraftItem(
                                        rawText = transcribedText,
                                        name = parsed.name,
                                        amountPaise = amountPaise,
                                        type = TransactionType.EXPENSE
                                    ),
                                    statusMessage = "ElevenLabs Scribe: \"$transcribedText\""
                                )
                            }
                            return@launch
                        }
                    }
                } else {
                    ElevenLabsUserClient.disableForSession()
                }
            }
            onFallbackToGoogle()
        }
    }

    fun handleGoogleSttResult(text: String?) {
        if (text.isNullOrBlank()) {
            _internalState.update {
                it.copy(
                    statusMessage = "ভয়েস শোনা যায়নি, অনুগ্রহ করে হাতে লিখুন",
                    showManualAddDialog = true
                )
            }
            return
        }

        val parsed = BanglaPriceParser.parse(text)
        if (parsed is ParseResult.Success) {
            val amountPaise = MoneyUtils.doubleTakaToPaise(parsed.taka)
            _internalState.update {
                it.copy(
                    draftItem = DraftItem(
                        rawText = text,
                        name = parsed.name,
                        amountPaise = amountPaise,
                        type = TransactionType.EXPENSE
                    ),
                    statusMessage = "Google STT: \"$text\""
                )
            }
        } else {
            _internalState.update {
                it.copy(
                    draftItem = DraftItem(
                        rawText = text,
                        name = text,
                        amountPaise = 0L,
                        type = TransactionType.EXPENSE
                    ),
                    statusMessage = "Google STT: \"$text\" (দাম লিখুন)"
                )
            }
        }
    }

    fun processVoiceResults(recognizedTexts: List<String>?) {
        val text = recognizedTexts?.firstOrNull()
        handleGoogleSttResult(text)
    }

    fun confirmSave(name: String, amountPaise: Long, type: TransactionType) {
        if (name.isBlank() || amountPaise <= 0L) return

        viewModelScope.launch {
            repository.addItem(name = name.trim(), amountPaise = amountPaise, type = type)
            val takaString = MoneyUtils.formatPaiseToCurrency(amountPaise)
            val label = if (type == TransactionType.INCOME) "জমা" else "খরচ"
            _internalState.update {
                it.copy(
                    draftItem = null,
                    showManualAddDialog = false,
                    statusMessage = "\"${name.trim()}\" $takaString ($label) যোগ করা হয়েছে"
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
