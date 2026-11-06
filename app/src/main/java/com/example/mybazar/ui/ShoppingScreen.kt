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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.TransactionType
import com.example.mybazar.ui.theme.LocalFinanceColors
import com.example.mybazar.util.MoneyUtils
import com.example.mybazar.util.YearMonth
import com.example.mybazar.voice.AudioRecorder
import com.example.mybazar.voice.ElevenLabsUserClient
import com.example.mybazar.voice.NetworkUtils
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ShoppingScreen(
    viewModel: ShoppingViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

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

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val canUseElevenLabs = NetworkUtils.isNetworkAvailable(context) && ElevenLabsUserClient.isAvailable
            if (canUseElevenLabs) {
                viewModel.openVoiceRecordDialog()
            } else {
                launchGoogleVoiceFallback()
            }
        } else {
            Toast.makeText(context, "মাইক্রোফোন পারমিশন প্রয়োজন", Toast.LENGTH_SHORT).show()
        }
    }

    val startVoiceInput = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val canUseElevenLabs = NetworkUtils.isNetworkAvailable(context) && ElevenLabsUserClient.isAvailable

        if (hasPermission) {
            if (canUseElevenLabs) {
                viewModel.openVoiceRecordDialog()
            } else {
                launchGoogleVoiceFallback()
            }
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
                    uiState.items.isEmpty() -> {
                        item(key = "empty_state_all") {
                            EmptyStateView()
                        }
                    }
                    filteredItems.isEmpty() -> {
                        item(key = "empty_state_filtered") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val message = when {
                                    uiState.selectedMonth != null && uiState.selectedFilter == TransactionFilter.INCOME -> "এই মাসে কোনো জমা নেই"
                                    uiState.selectedMonth != null && uiState.selectedFilter == TransactionFilter.EXPENSE -> "এই মাসে কোনো খরচ নেই"
                                    uiState.selectedMonth != null -> "এই মাসে কোনো হিসাব নেই"
                                    uiState.selectedFilter == TransactionFilter.INCOME -> "কোনো জমা নেই"
                                    uiState.selectedFilter == TransactionFilter.EXPENSE -> "কোনো খরচ নেই"
                                    else -> "কোনো হিসাব পাওয়া যায়নি"
                                }
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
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
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { dismissValue ->
                                        if (dismissValue == SwipeToDismissBoxValue.EndToStart) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.deleteItem(item)
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                )

                                SwipeToDismissBox(
                                    modifier = Modifier.animateItem(),
                                    state = dismissState,
                                    enableDismissFromStartToEnd = false,
                                    enableDismissFromEndToStart = true,
                                    backgroundContent = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(MaterialTheme.colorScheme.errorContainer)
                                                .padding(horizontal = 20.dp),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "মুছে ফেলুন",
                                                tint = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    },
                                    content = {
                                        ShoppingItemCard(item = item)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showVoiceRecordDialog) {
        VoiceRecordDialog(
            onStopRecording = { audioFile ->
                viewModel.dismissVoiceRecordDialog()
                viewModel.processAudioFile(audioFile) {
                    launchGoogleVoiceFallback()
                }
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
            currentTheme = uiState.appTheme,
            onThemeSelected = { theme -> viewModel.setAppTheme(theme) },
            onDismiss = { viewModel.closeThemeDialog() }
        )
    }
}

@Composable
fun MonthSelectorAndFilters(
    selectedMonth: YearMonth?,
    selectedFilter: TransactionFilter,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMonthClick: () -> Unit,
    onFilterSelected: (TransactionFilter) -> Unit
) {
    val financeColors = LocalFinanceColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Month Selector with fixed width pill and conditional disabled state
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = onPreviousMonth,
                        enabled = canGoPrevious,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "পূর্ববর্তী মাস",
                            tint = if (canGoPrevious) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(150.dp)
                            .clickable(onClick = onMonthClick)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = selectedMonth?.displayName ?: "সব সময়",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onNextMonth,
                        enabled = canGoNext,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "পরবর্তী মাস",
                            tint = if (canGoNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Filter Chips with outlineVariant border and semantic colors
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = selectedFilter == TransactionFilter.ALL,
                onClick = { onFilterSelected(TransactionFilter.ALL) },
                label = { Text("সব") },
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedFilter == TransactionFilter.ALL,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                ),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
            FilterChip(
                selected = selectedFilter == TransactionFilter.INCOME,
                onClick = { onFilterSelected(TransactionFilter.INCOME) },
                label = { Text("জমা") },
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedFilter == TransactionFilter.INCOME,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = financeColors.income
                ),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = financeColors.income.copy(alpha = 0.2f),
                    selectedLabelColor = financeColors.income
                )
            )
            FilterChip(
                selected = selectedFilter == TransactionFilter.EXPENSE,
                onClick = { onFilterSelected(TransactionFilter.EXPENSE) },
                label = { Text("খরচ") },
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedFilter == TransactionFilter.EXPENSE,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = financeColors.expense
                ),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = financeColors.expense.copy(alpha = 0.2f),
                    selectedLabelColor = financeColors.expense
                )
            )
        }
    }
}

@Composable
fun HeaderTotalCard(
    totalIncomePaise: Long,
    totalExpensePaise: Long,
    netBalancePaise: Long,
    itemCount: Int
) {
    val financeColors = LocalFinanceColors.current
    val neutralColor = MaterialTheme.colorScheme.onSurfaceVariant

    val netBalanceColor = when {
        netBalancePaise > 0 -> financeColors.income
        netBalancePaise < 0 -> financeColors.expense
        else -> neutralColor
    }
    val sign = when {
        netBalancePaise > 0 -> "+ "
        netBalancePaise < 0 -> "- "
        else -> ""
    }
    val (intPart, decPart) = MoneyUtils.formatAmountParts(netBalancePaise, hideZeroDecimals = true)
    val netBalanceText = if (netBalancePaise == 0L) "৳ ০" else (sign + intPart)

    val incomeText = if (totalIncomePaise == 0L) "৳ ০" else ("+ " + MoneyUtils.formatAmount(totalIncomePaise, hideZeroDecimals = true))
    val incomeColor = if (totalIncomePaise == 0L) neutralColor else financeColors.income

    val expenseText = if (totalExpensePaise == 0L) "৳ ০" else ("- " + MoneyUtils.formatAmount(totalExpensePaise, hideZeroDecimals = true))
    val expenseColor = if (totalExpensePaise == 0L) neutralColor else financeColors.expense

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "অবশিষ্ট ব্যালেন্স",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = netBalanceText,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = netBalanceColor,
                    maxLines = 1,
                    softWrap = false
                )
                if (netBalancePaise != 0L && decPart.isNotEmpty()) {
                    Text(
                        text = decPart,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = netBalanceColor,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = MoneyUtils.toBanglaDigits("$itemCount টি হিসাব"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // মোট জমা (Income Chip)
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = (if (totalIncomePaise == 0L) neutralColor else financeColors.income).copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background((if (totalIncomePaise == 0L) neutralColor else financeColors.income).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SouthWest,
                                contentDescription = "জমা",
                                tint = incomeColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "মোট জমা",
                                style = MaterialTheme.typography.labelSmall,
                                color = incomeColor,
                                maxLines = 1
                            )
                            Text(
                                text = incomeText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = incomeColor,
                                maxLines = 1,
                                softWrap = false,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // মোট খরচ (Expense Chip)
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = (if (totalExpensePaise == 0L) neutralColor else financeColors.expense).copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background((if (totalExpensePaise == 0L) neutralColor else financeColors.expense).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NorthEast,
                                contentDescription = "খরচ",
                                tint = expenseColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "মোট খরচ",
                                style = MaterialTheme.typography.labelSmall,
                                color = expenseColor,
                                maxLines = 1
                            )
                            Text(
                                text = expenseText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = expenseColor,
                                maxLines = 1,
                                softWrap = false,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShoppingItemCard(
    item: ShoppingItem
) {
    val financeColors = LocalFinanceColors.current
    val isIncome = item.type == TransactionType.INCOME
    val timeString = remember(item.timestamp) { MoneyUtils.formatTime(item.timestamp) }

    val iconColor = if (isIncome) financeColors.income else financeColors.expense
    val containerColor = if (isIncome) financeColors.income.copy(alpha = 0.15f) else financeColors.expense.copy(alpha = 0.15f)
    val amountSign = if (isIncome) "+ " else "- "
    val amountText = remember(item.amountPaise, isIncome) {
        amountSign + MoneyUtils.formatAmount(item.amountPaise, hideZeroDecimals = true)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Default.SouthWest else Icons.Default.NorthEast,
                    contentDescription = if (isIncome) "জমা" else "খরচ",
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timeString,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = amountText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = iconColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun EmptyStateView() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "কোন হিসাব পাওয়া যায়নি",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "নিচের \"রেকর্ড করুন\" বাটনে চেপে মুখে বলুন:\n\"চাল ৫ কেজি ৫০০ টাকা\" বা \"ডাল ৫০ টাকা\"",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }
    }
}

/**
 * Groups items (already sorted by timestamp DESC) under date headers.
 * Items on the same day share one header, so [MoneyUtils.formatDateHeader]
 * is only invoked once per distinct day instead of once per item.
 */
private fun groupItemsByDateHeader(items: List<ShoppingItem>): Map<String, List<ShoppingItem>> {
    if (items.isEmpty()) return emptyMap()
    val result = LinkedHashMap<String, MutableList<ShoppingItem>>()
    val cal = Calendar.getInstance()
    var lastDayKey = Int.MIN_VALUE
    var currentHeader: String? = null
    for (item in items) {
        cal.timeInMillis = item.timestamp
        val dayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        if (dayKey != lastDayKey) {
            lastDayKey = dayKey
            currentHeader = MoneyUtils.formatDateHeader(item.timestamp)
        }
        result.getOrPut(currentHeader!!) { mutableListOf() }.add(item)
    }
    return result
}
