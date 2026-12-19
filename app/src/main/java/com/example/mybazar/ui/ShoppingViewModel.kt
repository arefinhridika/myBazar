package com.example.mybazar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mybazar.data.AppLanguage
import com.example.mybazar.data.AppTheme
import com.example.mybazar.data.LanguagePreferences
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.ShoppingRepository
import com.example.mybazar.data.SttMode
import com.example.mybazar.data.SttPreferences
import com.example.mybazar.data.ThemePreferences
import com.example.mybazar.data.TransactionType
import com.example.mybazar.firebase.CloudSyncRepository
import com.example.mybazar.util.AppStrings
import com.example.mybazar.util.MoneyUtils
import com.example.mybazar.util.YearMonth
import com.example.mybazar.util.stringsFor
import com.example.mybazar.voice.BanglaPriceParser
import com.example.mybazar.voice.ElevenLabsConfig
import com.example.mybazar.voice.ElevenLabsScribeClient
import com.example.mybazar.voice.ElevenLabsUserClient
import com.example.mybazar.voice.ParseResult
import com.example.mybazar.voice.SttFailureClassifier
import com.example.mybazar.voice.SttFailureKind
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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
import java.util.UUID

private data class DbData(
    val items: List<ShoppingItem>,
    val incomePaise: Long,
    val expensePaise: Long
)

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingViewModel(
    private val repository: ShoppingRepository,
    private val themePreferences: ThemePreferences,
    private val sttPreferences: SttPreferences,
    private val languagePreferences: LanguagePreferences,
    private val cloudSyncRepository: CloudSyncRepository? = null
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow<YearMonth?>(null)
    private val _internalState = MutableStateFlow(ShoppingUiState())

    private val currentStrings: AppStrings
        get() = stringsFor(languagePreferences.languageFlow.value)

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

    val uiState: StateFlow<ShoppingUiState> = combine(
        dbDataFlow,
        repository.allItems,
        selectedMonthFlow,
        repository.timestampBounds,
        _internalState
    ) { dbData, allItems, month, bounds, internal ->
        internal.copy(
            items = dbData.items,
            allItems = allItems,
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
    val appLanguageFlow: StateFlow<AppLanguage> = languagePreferences.languageFlow

    fun selectTab(tab: AppTab) {
        _internalState.update { it.copy(currentTab = tab) }
    }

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

    fun openLanguageDialog() {
        _internalState.update { it.copy(showMoreMenu = false, showLanguageDialog = true) }
    }

    fun closeLanguageDialog() {
        _internalState.update { it.copy(showLanguageDialog = false) }
    }

    fun setAppLanguage(language: AppLanguage) {
        languagePreferences.setLanguage(language)
        closeLanguageDialog()
    }

    fun openCloudSyncDialog() {
        _internalState.update { it.copy(showMoreMenu = false, showCloudSyncDialog = true) }
    }

    fun closeCloudSyncDialog() {
        _internalState.update { it.copy(showCloudSyncDialog = false) }
    }

    fun openVoiceRecordDialog() {
        _internalState.update { it.copy(showVoiceRecordDialog = true) }
    }

    fun dismissVoiceRecordDialog() {
        _internalState.update { it.copy(showVoiceRecordDialog = false) }
    }

    fun syncWithCloud(userId: String) {
        val cloudRepo = cloudSyncRepository ?: return
        if (_internalState.value.isSyncing) return
        _internalState.update { it.copy(isSyncing = true) }
        val s = currentStrings

        viewModelScope.launch {
            var uploaded = 0
            var downloaded = 0
            try {
                val remoteResult = cloudRepo.fetchAllTransactions(userId)
                val remoteItems = remoteResult.getOrElse {
                    _internalState.update {
                        it.copy(
                            isSyncing = false,
                            lastDeletedItem = null,
                            statusMessage = s.syncFailed
                        )
                    }
                    return@launch
                }

                val localItems = repository.getAllItemsOnce()
                val localByCloudId = mutableMapOf<String, ShoppingItem>()
                for (item in localItems) {
                    val ensuredItem = if (item.cloudId.isBlank()) {
                        val updated = item.copy(
                            cloudId = UUID.randomUUID().toString(),
                            updatedAtMs = if (item.updatedAtMs > 0L) item.updatedAtMs else item.timestamp
                        )
                        repository.updateItem(updated)
                        updated
                    } else {
                        item
                    }
                    localByCloudId[ensuredItem.cloudId] = ensuredItem
                }

                val remoteById = remoteItems.associateBy { it.id }

                // Upload local items missing remotely or newer than remote
                for ((cloudId, local) in localByCloudId) {
                    val remote = remoteById[cloudId]
                    val remoteUpdated = remote?.updatedAtMillis() ?: 0L
                    if (remote == null || local.updatedAtMs > remoteUpdated + 2000L) {
                        val res = cloudRepo.upsertTransaction(userId, local)
                        if (res.isSuccess) uploaded++
                    }
                }

                // Download remote items missing locally or newer than local
                for (remote in remoteItems) {
                    if (remote.id.isBlank() || remote.amountPaise <= 0L || remote.name.isBlank()) continue
                    val local = localByCloudId[remote.id]
                    val remoteUpdated = remote.updatedAtMillis()
                    if (local == null) {
                        repository.restoreItem(
                            ShoppingItem(
                                name = remote.name,
                                amountPaise = remote.amountPaise,
                                type = remote.toTransactionType(),
                                timestamp = if (remote.timestampMs > 0L) remote.timestampMs else remoteUpdated,
                                cloudId = remote.id,
                                updatedAtMs = remoteUpdated
                            )
                        )
                        downloaded++
                    } else if (remoteUpdated > local.updatedAtMs + 2000L) {
                        repository.updateItem(
                            local.copy(
                                name = remote.name,
                                amountPaise = remote.amountPaise,
                                type = remote.toTransactionType(),
                                timestamp = if (remote.timestampMs > 0L) remote.timestampMs else local.timestamp,
                                updatedAtMs = remoteUpdated
                            )
                        )
                        downloaded++
                    }
                }

                _internalState.update {
                    it.copy(
                        isSyncing = false,
                        lastSyncedAtMs = System.currentTimeMillis(),
                        lastDeletedItem = null,
                        statusMessage = s.syncSuccess(uploaded, downloaded)
                    )
                }
            } catch (_: Exception) {
                _internalState.update {
                    it.copy(
                        isSyncing = false,
                        lastDeletedItem = null,
                        statusMessage = s.syncFailed
                    )
                }
            }
        }
    }

    private fun currentSignedInUid(): String? = try {
        Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }

    private fun pushItemToCloudIfSignedIn(item: ShoppingItem) {
        val cloudRepo = cloudSyncRepository ?: return
        val uid = currentSignedInUid() ?: return
        viewModelScope.launch {
            cloudRepo.upsertTransaction(uid, item)
        }
    }

    private fun deleteItemFromCloudIfSignedIn(cloudId: String) {
        val cloudRepo = cloudSyncRepository ?: return
        val uid = currentSignedInUid() ?: return
        if (cloudId.isBlank()) return
        viewModelScope.launch {
            cloudRepo.deleteTransaction(uid, cloudId)
        }
    }

    fun processAudioFile(
        audioFile: File,
        googleFallbackAllowed: Boolean,
        onFallbackToGoogle: () -> Unit
    ) {
        dismissVoiceRecordDialog()
        val s = currentStrings
        viewModelScope.launch {
            try {
                if (ElevenLabsConfig.apiKey.isBlank()) {
                    handleTranscriptionFailure(
                        reason = s.elevenLabsNotConfigured,
                        googleFallbackAllowed = googleFallbackAllowed,
                        onFallbackToGoogle = onFallbackToGoogle
                    )
                    return@launch
                }

                ElevenLabsScribeClient.transcribeAudioFile(audioFile).fold(
                    onSuccess = { transcribedText ->
                        if (transcribedText.isBlank()) {
                            handleTranscriptionFailure(
                                reason = s.speechNotUnderstood,
                                googleFallbackAllowed = googleFallbackAllowed,
                                onFallbackToGoogle = onFallbackToGoogle
                            )
                        } else {
                            ElevenLabsUserClient.markAvailable()
                            applyRecognizedText(transcribedText, "ElevenLabs")
                        }
                    },
                    onFailure = { throwable ->
                        if (SttFailureClassifier.classify(throwable) == SttFailureKind.PERMANENT) {
                            ElevenLabsUserClient.markPermanentFailure(
                                SttFailureClassifier.statusForPermanent(throwable)
                            )
                        }
                        handleTranscriptionFailure(
                            reason = s.elevenLabsFailed,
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
        val s = currentStrings
        if (googleFallbackAllowed) {
            showStatusMessage("$reason — ${s.tryWithGoogleSuffix}")
            onFallbackToGoogle()
        } else {
            _internalState.update {
                it.copy(
                    lastDeletedItem = null,
                    statusMessage = "$reason — ${s.addManuallySuffix}",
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
                    statusMessage = currentStrings.noSpeechManual,
                    showManualAddDialog = true
                )
            }
            return
        }

        applyRecognizedText(text, "Google")
    }

    private fun applyRecognizedText(text: String, source: String) {
        val parsed = BanglaPriceParser.parse(text)
        val s = currentStrings
        if (parsed is ParseResult.Success) {
            val amountPaise = MoneyUtils.doubleTakaToPaise(parsed.taka)
            _internalState.update {
                it.copy(
                    draftItem = DraftItem(
                        rawText = text,
                        name = parsed.name,
                        amountPaise = amountPaise,
                        type = parsed.type,
                        autoDetectedIncome = parsed.type == TransactionType.INCOME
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
                    statusMessage = "$source: \"$text\" (${s.enterPriceHint})"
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

        _internalState.update {
            it.copy(
                draftItem = null,
                showManualAddDialog = false,
                lastDeletedItem = null
            )
        }

        val s = currentStrings
        val lang = s.language
        viewModelScope.launch {
            val insertedId = repository.addItem(name = trimmedName, amountPaise = amountPaise, type = type)
            repository.getItemById(insertedId)?.let { saved ->
                pushItemToCloudIfSignedIn(saved)
            }
            val takaString = MoneyUtils.formatAmount(amountPaise, language = lang)
            val label = if (type == TransactionType.INCOME) s.income else s.expense
            _internalState.update {
                it.copy(
                    lastDeletedItem = null,
                    statusMessage = s.addedMessage(trimmedName, takaString, label)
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

        val ensuredCloudId = original.cloudId.ifBlank { UUID.randomUUID().toString() }
        val updated = original.copy(
            name = name.trim(),
            amountPaise = amountPaise,
            type = type,
            timestamp = timestamp,
            cloudId = ensuredCloudId,
            updatedAtMs = System.currentTimeMillis()
        )
        _internalState.update { it.copy(editingItem = null) }

        val s = currentStrings
        viewModelScope.launch {
            repository.updateItem(updated)
            pushItemToCloudIfSignedIn(updated)
            _internalState.update {
                it.copy(
                    lastDeletedItem = null,
                    statusMessage = s.updatedMessage(updated.name)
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
        val s = currentStrings
        viewModelScope.launch {
            repository.deleteItem(item)
            deleteItemFromCloudIfSignedIn(item.cloudId)
            _internalState.update {
                it.copy(
                    lastDeletedItem = item,
                    statusMessage = s.deletedMessage(item.name)
                )
            }
        }
    }

    fun undoDelete() {
        val deleted = _internalState.value.lastDeletedItem ?: return
        _internalState.update { it.copy(lastDeletedItem = null) }
        val s = currentStrings
        viewModelScope.launch {
            val restored = if (deleted.cloudId.isBlank()) {
                deleted.copy(cloudId = UUID.randomUUID().toString(), updatedAtMs = System.currentTimeMillis())
            } else {
                deleted.copy(updatedAtMs = System.currentTimeMillis())
            }
            repository.restoreItem(restored)
            pushItemToCloudIfSignedIn(restored)
            _internalState.update {
                it.copy(
                    lastDeletedItem = null,
                    statusMessage = s.restoredMessage(restored.name)
                )
            }
        }
    }

    fun clearStatusMessage() {
        _internalState.update { it.copy(statusMessage = null, lastDeletedItem = null) }
    }
}
