package com.example.mybazar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.ShoppingRepository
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
import java.util.Locale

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

    fun openVoiceRecordDialog() {
        _internalState.update { it.copy(showVoiceRecordDialog = true) }
    }

    fun dismissVoiceRecordDialog() {
        _internalState.update { it.copy(showVoiceRecordDialog = false) }
    }

    fun processAudioFile(audioFile: File, onFallbackToGoogle: () -> Unit) {
        dismissVoiceRecordDialog()
        viewModelScope.launch {
            try {
                if (ElevenLabsConfig.apiKey.isNotBlank() && ElevenLabsUserClient.isAvailable) {
                    val result = ElevenLabsScribeClient.transcribeAudioFile(audioFile)
                    if (result.isSuccess) {
                        val transcribedText = result.getOrNull()
                        if (!transcribedText.isNullOrBlank()) {
                            val parsed = BanglaPriceParser.parse(transcribedText)
                            if (parsed is ParseResult.Success) {
                                _internalState.update {
                                    it.copy(
                                        draftItem = DraftItem(
                                            rawText = transcribedText,
                                            name = parsed.name,
                                            taka = parsed.taka
                                        ),
                                        statusMessage = "ElevenLabs Scribe: \"$transcribedText\""
                                    )
                                }
                                audioFile.delete()
                                return@launch
                            }
                        }
                    } else {
                        // Trip circuit breaker on runtime failure
                        ElevenLabsUserClient.disableForSession()
                    }
                }
                onFallbackToGoogle()
            } finally {
                audioFile.delete()
            }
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
            _internalState.update {
                it.copy(
                    draftItem = DraftItem(
                        rawText = text,
                        name = parsed.name,
                        taka = parsed.taka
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
                        taka = 0.0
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

    fun confirmSave(name: String, taka: Double) {
        if (name.isBlank() || taka <= 0) return

        viewModelScope.launch {
            repository.addItem(name = name.trim(), taka = taka)
            _internalState.update {
                it.copy(
                    draftItem = null,
                    showManualAddDialog = false,
                    statusMessage = "\"${name.trim()}\" ৳${String.format(Locale.getDefault(), "%.2f", taka)} যোগ করা হয়েছে"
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
