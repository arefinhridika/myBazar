package com.example.mybazar.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mybazar.auth.GoogleAuthHelper
import com.example.mybazar.auth.GoogleSignInResult
import com.example.mybazar.auth.authStateFlow
import com.example.mybazar.data.AppLanguage
import com.example.mybazar.data.SttMode
import com.example.mybazar.ui.components.EmptyStateView
import com.example.mybazar.ui.components.FilteredEmptyState
import com.example.mybazar.ui.components.HeaderTotalCard
import com.example.mybazar.ui.components.MonthSelectorAndFilters
import com.example.mybazar.ui.components.SwipeToDeleteTransaction
import com.example.mybazar.ui.components.emptyTransactionMessage
import com.example.mybazar.util.LocalAppStrings
import com.example.mybazar.util.ReportExporter
import com.example.mybazar.util.groupItemsByDateHeader
import com.example.mybazar.voice.AudioRecorder
import com.example.mybazar.voice.ElevenLabsUserClient
import com.example.mybazar.voice.NetworkUtils
import com.example.mybazar.voice.VoiceInputRoute
import com.example.mybazar.voice.VoiceInputRouter
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ShoppingScreen(
    viewModel: ShoppingViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val appTheme by viewModel.appThemeFlow.collectAsStateWithLifecycle()
    val sttMode by viewModel.sttModeFlow.collectAsStateWithLifecycle(SttMode.AUTO)
    val appLanguage by viewModel.appLanguageFlow.collectAsStateWithLifecycle(AppLanguage.BENGALI)
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val voiceScope = rememberCoroutineScope()

    val auth = remember { Firebase.auth }
    val currentUser by remember(auth) { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isSigningIn by remember { mutableStateOf(false) }

    // Silent auto sign-in for previously authorized accounts
    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(context, auth)
    }

    if (uiState.currentTab == AppTab.INSIGHTS) {
        BackHandler { viewModel.selectTab(AppTab.HOME) }
    }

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
            putExtra(RecognizerIntent.EXTRA_PROMPT, strings.googleVoicePrompt)
        }
        try {
            googleVoiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, strings.googleVoiceUnavailable, Toast.LENGTH_LONG).show()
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
            Toast.makeText(context, strings.micPermissionRequired, Toast.LENGTH_SHORT).show()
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
                actionLabel = if (hasUndo) strings.undo else null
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
                            contentDescription = strings.appTitle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.currentTab == AppTab.HOME) strings.appTitle else strings.insightsTitle,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.openCloudSyncDialog() },
                        modifier = Modifier.testTag("top_cloud_sync_button")
                    ) {
                        Icon(
                            imageVector = if (currentUser != null) Icons.Default.CloudDone else Icons.Default.CloudSync,
                            contentDescription = strings.cloudBackupMenu,
                            tint = if (currentUser != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { viewModel.openMoreMenu() },
                            modifier = Modifier.testTag("more_options_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = strings.moreOptions,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        DropdownMenu(
                            expanded = uiState.showMoreMenu,
                            onDismissRequest = { viewModel.closeMoreMenu() }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.cloudBackupMenu) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = null
                                    )
                                },
                                onClick = { viewModel.openCloudSyncDialog() }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.languageMenu) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null
                                    )
                                },
                                onClick = { viewModel.openLanguageDialog() }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.themeMenu) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Palette,
                                        contentDescription = null
                                    )
                                },
                                onClick = { viewModel.openThemeDialog() }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.voiceSettingsMenu) },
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
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = uiState.currentTab == AppTab.HOME,
                    onClick = { viewModel.selectTab(AppTab.HOME) },
                    icon = {
                        Icon(
                            imageVector = if (uiState.currentTab == AppTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = strings.navHome
                        )
                    },
                    label = { Text(strings.navHome) },
                    modifier = Modifier.testTag("tab_home")
                )
                NavigationBarItem(
                    selected = uiState.currentTab == AppTab.INSIGHTS,
                    onClick = { viewModel.selectTab(AppTab.INSIGHTS) },
                    icon = {
                        Icon(
                            imageVector = if (uiState.currentTab == AppTab.INSIGHTS) Icons.Filled.BarChart else Icons.Outlined.BarChart,
                            contentDescription = strings.navInsights
                        )
                    },
                    label = { Text(strings.navInsights) },
                    modifier = Modifier.testTag("tab_insights")
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (uiState.currentTab == AppTab.HOME) {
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
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.testTag("manual_add_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = strings.manualAddDesc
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
                                text = strings.recordButton,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("voice_record_fab")
                    )
                }
            }
        }
    ) { innerPadding ->
        if (uiState.currentTab == AppTab.HOME) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                val filteredItems = remember(uiState.items, uiState.selectedFilter) {
                    uiState.filteredItems
                }
                val groupedItems = remember(filteredItems, appLanguage) {
                    groupItemsByDateHeader(filteredItems, appLanguage)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 120.dp),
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
                                    emptyTransactionMessage(uiState.selectedMonth, uiState.selectedFilter, strings)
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
        } else {
            InsightsScreen(
                uiState = uiState,
                currentUser = currentUser,
                onPreviousMonth = { viewModel.previousMonth() },
                onNextMonth = { viewModel.nextMonth() },
                onMonthClick = {
                    val latest = uiState.availableMonths.firstOrNull { it != null }
                    viewModel.selectMonth(if (uiState.selectedMonth == null) latest else null)
                },
                onShareSummary = {
                    if (uiState.items.isEmpty()) {
                        viewModel.showStatusMessage(strings.noTransactionsToExport)
                    } else {
                        val ok = ReportExporter.shareTextSummary(
                            context = context,
                            items = uiState.items,
                            selectedMonth = uiState.selectedMonth,
                            language = appLanguage,
                            chooserTitle = strings.shareChooserTitle
                        )
                        if (!ok) viewModel.showStatusMessage(strings.exportFailed)
                    }
                },
                onExportCsv = {
                    if (uiState.items.isEmpty()) {
                        viewModel.showStatusMessage(strings.noTransactionsToExport)
                    } else {
                        val ok = ReportExporter.shareCsv(
                            context = context,
                            items = uiState.items,
                            selectedMonth = uiState.selectedMonth,
                            chooserTitle = strings.shareChooserTitle
                        )
                        if (!ok) viewModel.showStatusMessage(strings.exportFailed)
                    }
                },
                onOpenCloudSync = { viewModel.openCloudSyncDialog() },
                modifier = Modifier.padding(innerPadding)
            )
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
                    viewModel.showStatusMessage(strings.recorderUnavailableGoogle)
                    launchGoogleVoiceFallback()
                } else {
                    viewModel.showStatusMessage(strings.recorderUnavailableManual)
                    viewModel.openManualAddDialog()
                }
            },
            onNoSpeech = {
                viewModel.showStatusMessage(strings.noSpeechHeard)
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

    if (uiState.showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = appLanguage,
            onLanguageSelected = { language -> viewModel.setAppLanguage(language) },
            onDismiss = { viewModel.closeLanguageDialog() }
        )
    }

    if (uiState.showCloudSyncDialog) {
        CloudSyncDialog(
            currentUser = currentUser,
            isSigningIn = isSigningIn,
            isSyncing = uiState.isSyncing,
            lastSyncedAtMs = uiState.lastSyncedAtMs,
            onSignInClick = {
                if (!isSigningIn) {
                    isSigningIn = true
                    voiceScope.launch {
                        try {
                            when (val result = GoogleAuthHelper.onGoogleSignInClicked(context, auth)) {
                                is GoogleSignInResult.Success -> {
                                    viewModel.syncWithCloud(result.user.uid)
                                }
                                is GoogleSignInResult.Cancelled -> {
                                    viewModel.showStatusMessage(strings.signInCancelled)
                                }
                                is GoogleSignInResult.ReauthFailed -> {
                                    viewModel.showStatusMessage(strings.signInReauthFailed)
                                }
                                is GoogleSignInResult.Error -> {
                                    viewModel.showStatusMessage(
                                        result.message?.takeIf { it.isNotBlank() }
                                            ?: strings.signInFailed
                                    )
                                }
                            }
                        } finally {
                            isSigningIn = false
                        }
                    }
                }
            },
            onSyncNowClick = {
                val uid = currentUser?.uid
                if (!uid.isNullOrBlank()) {
                    viewModel.syncWithCloud(uid)
                }
            },
            onSignOutClick = {
                voiceScope.launch {
                    GoogleAuthHelper.signOut(context, auth)
                    viewModel.closeCloudSyncDialog()
                }
            },
            onDismiss = { viewModel.closeCloudSyncDialog() }
        )
    }
}
