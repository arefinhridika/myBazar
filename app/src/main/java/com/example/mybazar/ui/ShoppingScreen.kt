package com.example.mybazar.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mybazar.data.SttMode
import com.example.mybazar.ui.components.EmptyStateView
import com.example.mybazar.ui.components.FilteredEmptyState
import com.example.mybazar.ui.components.HeaderTotalCard
import com.example.mybazar.ui.components.MonthSelectorAndFilters
import com.example.mybazar.ui.components.SwipeToDeleteTransaction
import com.example.mybazar.ui.components.emptyTransactionMessage
import com.example.mybazar.util.groupItemsByDateHeader
import com.example.mybazar.voice.AudioRecorder
import com.example.mybazar.voice.ElevenLabsUserClient
import com.example.mybazar.voice.NetworkUtils
import com.example.mybazar.voice.VoiceInputRoute
import com.example.mybazar.voice.VoiceInputRouter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ShoppingScreen(
    viewModel: ShoppingViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val appTheme by viewModel.appThemeFlow.collectAsStateWithLifecycle()
    val sttMode by viewModel.sttModeFlow.collectAsStateWithLifecycle(SttMode.AUTO)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val voiceScope = rememberCoroutineScope()

    val googleVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            viewModel.processVoiceResults(matches)
        }
    }

    val launchGoogleVoiceFallback = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "বলুন: জিনিসের নাম ও টাকা (যেমন: চাল ৫ কেজি ৫০০ টাকা)")
        }
        try {
            googleVoiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "গুগল ভয়েস সার্ভিস পাওয়া যায়নি", Toast.LENGTH_LONG).show()
            viewModel.openManualAddDialog()
        }
    }

    var isCheckingVoice by remember { mutableStateOf(false) }

    val startVoiceCapture: () -> Unit = {
        if (!isCheckingVoice) {
            isCheckingVoice = true
            voiceScope.launch {
                try {
                    val elevenLabsUsable = sttMode == SttMode.AUTO &&
                        NetworkUtils.isNetworkAvailable(context) &&
                        ElevenLabsUserClient.ensureAvailable()

                    when (VoiceInputRouter.route(sttMode, elevenLabsUsable)) {
                        VoiceInputRoute.ELEVENLABS -> viewModel.openVoiceRecordDialog()
                        VoiceInputRoute.GOOGLE -> launchGoogleVoiceFallback()
                    }
                } finally {
                    isCheckingVoice = false
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startVoiceCapture()
        } else {
            Toast.makeText(context, "মাইক্রোফোন পারমিশন প্রয়োজন", Toast.LENGTH_SHORT).show()
        }
    }

    val startVoiceInput = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            startVoiceCapture()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (!message.isNullOrBlank()) {
            val hasUndo = uiState.lastDeletedItem != null
            val snackbarResult = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (hasUndo) "বাতিল (Undo)" else null
            )
            if (hasUndo && snackbarResult == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete()
            }
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = "আমার বাজার লোগো",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "আমার বাজার (My Bazar)",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { viewModel.openMoreMenu() }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "আরো অপশন (More options)",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        DropdownMenu(
                            expanded = uiState.showMoreMenu,
                            onDismissRequest = { viewModel.closeMoreMenu() }
                        ) {
                            DropdownMenuItem(
                                text = { Text("থিম পরিবর্তন") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Palette,
                                        contentDescription = null
                                    )
                                },
                                onClick = { viewModel.openThemeDialog() }
                            )
                            DropdownMenuItem(
                                text = { Text("ভয়েস সেটিংস") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.RecordVoiceOver,
                                        contentDescription = null
                                    )
                                },
                                onClick = { viewModel.openSttDialog() }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                scrollBehavior = scrollBehavior
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.openManualAddDialog()
                    },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "হাতে যোগ করুন (Manual Add)"
                    )
                }

                ExtendedFloatingActionButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        startVoiceInput()
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    text = {
                        Text(
                            text = "রেকর্ড করুন",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val filteredItems = remember(uiState.items, uiState.selectedFilter) {
                uiState.filteredItems
            }
            val groupedItems = remember(filteredItems) {
                groupItemsByDateHeader(filteredItems)
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 160.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "header_total_card") {
                    HeaderTotalCard(
                        totalIncomePaise = uiState.totalIncomePaise,
                        totalExpensePaise = uiState.totalExpensePaise,
                        netBalancePaise = uiState.netBalancePaise,
                        itemCount = uiState.items.size
                    )
                }

                item(key = "month_selector_filters") {
                    MonthSelectorAndFilters(
                        selectedMonth = uiState.selectedMonth,
                        selectedFilter = uiState.selectedFilter,
                        canGoPrevious = uiState.canGoPrevious,
                        canGoNext = uiState.canGoNext,
                        onPreviousMonth = { viewModel.previousMonth() },
                        onNextMonth = { viewModel.nextMonth() },
                        onMonthClick = {
                            val latest = uiState.availableMonths.firstOrNull { it != null }
                            viewModel.selectMonth(if (uiState.selectedMonth == null) latest else null)
                        },
                        onFilterSelected = { filter -> viewModel.setFilter(filter) }
                    )
                }

                when {
                    uiState.isLoading -> Unit
                    uiState.selectedMonth == null && uiState.items.isEmpty() -> {
                        item(key = "empty_state_all") {
                            EmptyStateView()
                        }
                    }
                    filteredItems.isEmpty() -> {
                        item(key = "empty_state_filtered") {
                            FilteredEmptyState(
                                emptyTransactionMessage(uiState.selectedMonth, uiState.selectedFilter)
                            )
                        }
                    }
                    else -> {
                        groupedItems.forEach { (dateHeader, itemsInGroup) ->
                            stickyHeader(key = "header_$dateHeader") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.background
                                ) {
                                    Text(
                                        text = dateHeader,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            items(
                                items = itemsInGroup,
                                key = { it.id }
                            ) { item ->
                                SwipeToDeleteTransaction(
                                    item = item,
                                    onEditRequested = { viewModel.startEdit(item) },
                                    onDeleteRequested = { viewModel.requestDelete(item) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    uiState.editingItem?.let { item ->
        EditTransactionDialog(
            item = item,
            onConfirm = { name, amountPaise, type, timestamp ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.confirmEdit(name, amountPaise, type, timestamp)
            },
            onDismiss = { viewModel.dismissEditDialog() }
        )
    }

    uiState.pendingDeleteItem?.let { item ->
        ConfirmDeleteDialog(
            item = item,
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.confirmDelete()
            },
            onDismiss = { viewModel.cancelDelete() }
        )
    }

    if (uiState.showVoiceRecordDialog) {
        VoiceRecordDialog(
            onStopRecording = { audioFile ->
                viewModel.dismissVoiceRecordDialog()
                viewModel.processAudioFile(
                    audioFile = audioFile,
                    googleFallbackAllowed = VoiceInputRouter.allowsGoogleFallback(sttMode),
                    onFallbackToGoogle = { launchGoogleVoiceFallback() }
                )
            },
            onRecorderError = {
                viewModel.dismissVoiceRecordDialog()
                if (VoiceInputRouter.allowsGoogleFallback(sttMode)) {
                    viewModel.showStatusMessage("রেকর্ডার পাওয়া যায়নি — Google দিয়ে চেষ্টা করুন")
                    launchGoogleVoiceFallback()
                } else {
                    viewModel.showStatusMessage("রেকর্ডার পাওয়া যায়নি — হাতে লিখে যোগ করুন")
                    viewModel.openManualAddDialog()
                }
            },
            onNoSpeech = {
                viewModel.showStatusMessage("কিছু শোনা যায়নি, আবার চেষ্টা করুন")
                viewModel.dismissVoiceRecordDialog()
            },
            onDismiss = {
                @Suppress("DEPRECATION")
                AudioRecorder.clearWavCache(context)
                viewModel.dismissVoiceRecordDialog()
            }
        )
    }

    uiState.draftItem?.let { draft ->
        ConfirmSaveDialog(
            draftItem = draft,
            onConfirm = { name, taka, type ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.confirmSave(name, taka, type)
            },
            onDismiss = { viewModel.dismissDraftDialog() }
        )
    }

    if (uiState.showManualAddDialog) {
        ManualAddDialog(
            onConfirm = { name, taka, type ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.confirmSave(name, taka, type)
            },
            onDismiss = { viewModel.dismissManualAddDialog() }
        )
    }

    if (uiState.showThemeDialog) {
        ThemeSelectionDialog(
            currentTheme = appTheme,
            onThemeSelected = { theme -> viewModel.setAppTheme(theme) },
            onDismiss = { viewModel.closeThemeDialog() }
        )
    }

    if (uiState.showSttDialog) {
        SttSelectionDialog(
            currentMode = sttMode,
            onModeSelected = { mode -> viewModel.setSttMode(mode) },
            onDismiss = { viewModel.closeSttDialog() }
        )
    }
}
