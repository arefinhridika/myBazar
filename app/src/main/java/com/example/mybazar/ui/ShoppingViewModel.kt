package com.example.mybazar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mybazar.data.AppTheme
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.ShoppingRepository
import com.example.mybazar.data.SttMode
import com.example.mybazar.data.SttPreferences
import com.example.mybazar.data.ThemePreferences
import com.example.mybazar.data.TransactionType
import com.example.mybazar.util.MoneyUtils
import com.example.mybazar.util.YearMonth
import com.example.mybazar.voice.BanglaPriceParser
import com.example.mybazar.voice.ElevenLabsConfig
import com.example.mybazar.voice.ElevenLabsScribeClient
import com.example.mybazar.voice.ElevenLabsUserClient
import com.example.mybazar.voice.ParseResult
import com.example.mybazar.voice.SttFailureClassifier
import com.example.mybazar.voice.SttFailureKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

private data class DbData(
    val items: List<ShoppingItem>,
    val incomePaise: Long,
    val expensePaise: Long
)

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingViewModel(
    private val repository: ShoppingRepository,
    private val themePreferences: ThemePreferences,
    private val sttPreferences: SttPreferences
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow<YearMonth?>(null)
    private val _internalState = MutableStateFlow(ShoppingUiState())

    // Totals are derived from the items the UI already loads, so a data change
    // submits one query instead of separate items/income/expense subscriptions.
    private val dbDataFlow = selectedMonthFlow.flatMapLatest { month ->
        val itemsFlow = if (month != null) {
            repository.getItemsForDateRange(month.startTimestamp, month.endTimestamp)
        } else {
            repository.allItems
        }
        itemsFlow.map { items ->
            var income = 0L
            var expense = 0L
            for (item in items) {
                if (item.type == TransactionType.INCOME) {
                    income += item.amountPaise
                } else {
                    expense += item.amountPaise
                }
            }
            DbData(items, income, expense)
        }
    }

    // Merge database outputs with UI-only states (dialogs, filter, status messages).
    // Theme is exposed separately so toggling it does not recompose every list state.
    val uiState: StateFlow<ShoppingUiState> = combine(
        dbDataFlow,
        selectedMonthFlow,
        repository.timestampBounds,
        _internalState
    ) { dbData, month, bounds, internal ->
        internal.copy(
            items = dbData.items,
            totalIncomePaise = dbData.incomePaise,
            totalExpensePaise = dbData.expensePaise,
            selectedMonth = month,
            availableMonths = ShoppingUiState.monthOptions(bounds, month),
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ShoppingUiState(isLoading = true)
    )

    val appThemeFlow: StateFlow<AppTheme> = themePreferences.themeFlow
    val sttModeFlow: StateFlow<SttMode> = sttPreferences.modeFlow

    fun selectMonth(month: YearMonth?) {
        selectedMonthFlow.value = month
    }

    fun nextMonth() {
        val months = uiState.value.availableMonths
        val idx = months.indexOf(selectedMonthFlow.value)
        if (idx > 0) {
            selectedMonthFlow.value = months[idx - 1]
        }
    }

    fun previousMonth() {
        val months = uiState.value.availableMonths
        val idx = months.indexOf(selectedMonthFlow.value)
        if (idx in 0 until months.lastIndex) {
            selectedMonthFlow.value = months[idx + 1]
        }
    }

    fun setFilter(filter: TransactionFilter) {
        _internalState.update { it.copy(selectedFilter = filter) }
    }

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

    fun openSttDialog() {
        _internalState.update { it.copy(showMoreMenu = false, showSttDialog = true) }
    }

    fun closeSttDialog() {
        _internalState.update { it.copy(showSttDialog = false) }
    }

    fun setSttMode(mode: SttMode) {
        sttPreferences.setMode(mode)
        closeSttDialog()
    }

    fun openVoiceRecordDialog() {
        _internalState.update { it.copy(showVoiceRecordDialog = true) }
    }

    fun dismissVoiceRecordDialog() {
        _internalState.update { it.copy(showVoiceRecordDialog = false) }
    }

    fun processAudioFile(
        audioFile: File,
        googleFallbackAllowed: Boolean,
        onFallbackToGoogle: () -> Unit
    ) {
        dismissVoiceRecordDialog()
        viewModelScope.launch {
            try {
                if (ElevenLabsConfig.apiKey.isBlank()) {
                    handleTranscriptionFailure(
                        reason = "ElevenLabs কনফিগার করা নেই",
                        googleFallbackAllowed = googleFallbackAllowed,
                        onFallbackToGoogle = onFallbackToGoogle
                    )
                    return@launch
                }

                ElevenLabsScribeClient.transcribeAudioFile(audioFile).fold(
                    onSuccess = { transcribedText ->
                        if (transcribedText.isBlank()) {
                            handleTranscriptionFailure(
                                reason = "শব্দ বোঝা যায়নি",
                                googleFallbackAllowed = googleFallbackAllowed,
                                onFallbackToGoogle = onFallbackToGoogle
                            )
                        } else {
                            ElevenLabsUserClient.markAvailable()
                            applyRecognizedText(transcribedText, "ElevenLabs Scribe")
                        }
                    },
                    onFailure = { throwable ->
                        if (SttFailureClassifier.classify(throwable) == SttFailureKind.PERMANENT) {
                            ElevenLabsUserClient.markPermanentFailure(
                                SttFailureClassifier.statusForPermanent(throwable)
                            )
                        }
                        handleTranscriptionFailure(
                            reason = "ElevenLabs দিয়ে শব্দ বোঝা যায়নি",
                            googleFallbackAllowed = googleFallbackAllowed,
                            onFallbackToGoogle = onFallbackToGoogle
                        )
                    }
                )
            } finally {
                if (audioFile.exists()) audioFile.delete()
            }
        }
    }

    private fun handleTranscriptionFailure(
        reason: String,
        googleFallbackAllowed: Boolean,
        onFallbackToGoogle: () -> Unit
    ) {
        if (googleFallbackAllowed) {
            showStatusMessage("$reason — Google দিয়ে চেষ্টা করুন")
            onFallbackToGoogle()
        } else {
            _internalState.update {
                it.copy(
                    lastDeletedItem = null,
                    statusMessage = "$reason — হাতে লিখে যোগ করুন",
                    showManualAddDialog = true
                )
            }
        }
    }

    fun showStatusMessage(message: String) {
        _internalState.update { it.copy(lastDeletedItem = null, statusMessage = message) }
    }

    fun handleGoogleSttResult(text: String?) {
        if (text.isNullOrBlank()) {
            _internalState.update {
                it.copy(
                    lastDeletedItem = null,
                    statusMessage = "ভয়েস শোনা যায়নি, অনুগ্রহ করে হাতে লিখুন",
                    showManualAddDialog = true
                )
            }
            return
        }

        applyRecognizedText(text, "Google STT")
    }

    private fun applyRecognizedText(text: String, source: String) {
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
                    statusMessage = "$source: \"$text\""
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
                    statusMessage = "$source: \"$text\" (দাম লিখুন)"
                )
            }
        }
    }

    fun processVoiceResults(recognizedTexts: List<String>?) {
        val text = recognizedTexts?.firstOrNull()
        handleGoogleSttResult(text)
    }

    fun confirmSave(name: String, amountPaise: Long, type: TransactionType) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank() || amountPaise <= 0L) return

        // Close dialogs immediately so rapid double-taps cannot insert duplicates.
        _internalState.update {
            it.copy(
                draftItem = null,
                showManualAddDialog = false,
                lastDeletedItem = null
            )
        }

        viewModelScope.launch {
            repository.addItem(name = trimmedName, amountPaise = amountPaise, type = type)
            val takaString = MoneyUtils.formatAmount(amountPaise)
            val label = if (type == TransactionType.INCOME) "জমা" else "খরচ"
            _internalState.update {
                it.copy(
                    lastDeletedItem = null,
                    statusMessage = "\"$trimmedName\" $takaString ($label) যোগ করা হয়েছে"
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

    fun startEdit(item: ShoppingItem) {
        _internalState.update { it.copy(editingItem = item) }
    }

    fun dismissEditDialog() {
        _internalState.update { it.copy(editingItem = null) }
    }

    fun confirmEdit(name: String, amountPaise: Long, type: TransactionType, timestamp: Long) {
        if (name.isBlank() || amountPaise <= 0L) return
        val original = _internalState.value.editingItem ?: return

        val updated = original.copy(
            name = name.trim(),
            amountPaise = amountPaise,
            type = type,
            timestamp = timestamp
        )
        _internalState.update { it.copy(editingItem = null) }

        viewModelScope.launch {
            repository.updateItem(updated)
            _internalState.update {
                it.copy(
                    lastDeletedItem = null,
                    statusMessage = "\"${updated.name}\" আপডেট করা হয়েছে"
                )
            }
        }
    }

    fun requestDelete(item: ShoppingItem) {
        _internalState.update { it.copy(pendingDeleteItem = item) }
    }

    fun cancelDelete() {
        _internalState.update { it.copy(pendingDeleteItem = null) }
    }

    fun confirmDelete() {
        val item = _internalState.value.pendingDeleteItem ?: return
        _internalState.update { it.copy(pendingDeleteItem = null) }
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
        _internalState.update { it.copy(lastDeletedItem = null) }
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
        _internalState.update { it.copy(statusMessage = null, lastDeletedItem = null) }
    }
}
