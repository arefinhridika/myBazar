package com.example.mybazar.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mybazar.data.AppLanguage
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.TransactionType
import com.example.mybazar.ui.theme.LocalFinanceColors
import com.example.mybazar.util.LocalAppStrings
import com.example.mybazar.util.MoneyUtils
import com.example.mybazar.util.YearMonth
import com.google.firebase.auth.FirebaseUser
import kotlin.math.max

private data class MonthlyBucket(
    val month: YearMonth,
    val incomePaise: Long,
    val expensePaise: Long
)

@Composable
fun InsightsScreen(
    uiState: ShoppingUiState,
    currentUser: FirebaseUser?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMonthClick: () -> Unit,
    onShareSummary: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenCloudSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    val financeColors = LocalFinanceColors.current

    val expenseItems = remember(uiState.items) {
        uiState.items.filter { it.type == TransactionType.EXPENSE }
    }
    val avgExpensePaise = remember(expenseItems, uiState.totalExpensePaise) {
        if (expenseItems.isEmpty()) 0L else uiState.totalExpensePaise / expenseItems.size
    }
    val topExpense = remember(expenseItems) {
        expenseItems.maxByOrNull { it.amountPaise }
    }
    val savingsRatePct = remember(uiState.totalIncomePaise, uiState.totalExpensePaise) {
        if (uiState.totalIncomePaise <= 0L) null
        else (((uiState.totalIncomePaise - uiState.totalExpensePaise) * 100.0) / uiState.totalIncomePaise).toInt()
    }

    val trendBuckets = remember(uiState.allItems, uiState.selectedMonth) {
        val anchor = uiState.selectedMonth ?: YearMonth.current()
        val months = generateSequence(anchor) { it.previous() }
            .take(6)
            .toList()
            .reversed()
        val totals = HashMap<YearMonth, Pair<Long, Long>>()
        for (item in uiState.allItems) {
            val ym = YearMonth.fromTimestamp(item.timestamp) ?: continue
            val (inc, exp) = totals[ym] ?: (0L to 0L)
            totals[ym] = if (item.type == TransactionType.INCOME) {
                (inc + item.amountPaise) to exp
            } else {
                inc to (exp + item.amountPaise)
            }
        }
        months.map { m ->
            val (inc, exp) = totals[m] ?: (0L to 0L)
            MonthlyBucket(m, inc, exp)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "insights_month_selector") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(onClick = onPreviousMonth, enabled = uiState.canGoPrevious) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = strings.prevMonth,
                            tint = if (uiState.canGoPrevious) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(160.dp)
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onMonthClick)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiState.selectedMonth?.displayNameFor(lang) ?: strings.allTime,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onNextMonth, enabled = uiState.canGoNext) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = strings.nextMonth,
                            tint = if (uiState.canGoNext) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (uiState.items.isEmpty()) {
            item(key = "insights_empty") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Text(
                        text = strings.noDataForInsights,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp)
                    )
                }
            }
        } else {
            item(key = "income_vs_expense_card") {
                val totalFlow = uiState.totalIncomePaise + uiState.totalExpensePaise
                val incomeFraction = if (totalFlow > 0L) uiState.totalIncomePaise.toFloat() / totalFlow.toFloat() else 0f
                val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                val incomeColor = financeColors.income
                val expenseColor = financeColors.expense

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = strings.incomeVsExpense,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(120.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 16.dp.toPx()
                                    val inset = strokeWidth / 2f
                                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                    val topLeft = Offset(inset, inset)
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth)
                                    )
                                    if (totalFlow > 0L) {
                                        val incomeSweep = incomeFraction * 360f
                                        val expenseSweep = 360f - incomeSweep
                                        if (incomeSweep > 0f) {
                                            drawArc(
                                                color = incomeColor,
                                                startAngle = -90f,
                                                sweepAngle = incomeSweep,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                            )
                                        }
                                        if (expenseSweep > 0f) {
                                            drawArc(
                                                color = expenseColor,
                                                startAngle = -90f + incomeSweep,
                                                sweepAngle = expenseSweep,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                            )
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (lang == AppLanguage.BENGALI) {
                                            MoneyUtils.toBanglaDigits("${(incomeFraction * 100).toInt()}%")
                                        } else {
                                            "${(incomeFraction * 100).toInt()}%"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = strings.income,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LegendRow(
                                    dotColor = incomeColor,
                                    label = strings.totalIncome,
                                    value = MoneyUtils.formatAmount(uiState.totalIncomePaise, language = lang)
                                )
                                LegendRow(
                                    dotColor = expenseColor,
                                    label = strings.totalExpense,
                                    value = MoneyUtils.formatAmount(uiState.totalExpensePaise, language = lang)
                                )
                                LegendRow(
                                    dotColor = MaterialTheme.colorScheme.primary,
                                    label = strings.balanceLabel,
                                    value = MoneyUtils.formatAmount(uiState.netBalancePaise, language = lang)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "key_stats_card") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.keyStats,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile(
                                label = strings.transactionCountLabel,
                                value = if (lang == AppLanguage.BENGALI) MoneyUtils.toBanglaDigits("${uiState.items.size}") else "${uiState.items.size}",
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                label = strings.avgExpense,
                                value = MoneyUtils.formatAmount(avgExpensePaise, language = lang),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile(
                                label = strings.topExpense,
                                value = topExpense?.let {
                                    "${it.name} (${MoneyUtils.formatAmount(it.amountPaise, language = lang)})"
                                } ?: "—",
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                label = strings.savingsRate,
                                value = savingsRatePct?.let { pct ->
                                    val txt = "$pct%"
                                    if (lang == AppLanguage.BENGALI) MoneyUtils.toBanglaDigits(txt) else txt
                                } ?: "—",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item(key = "monthly_trend_card") {
            val maxVal = trendBuckets.maxOfOrNull { max(it.incomePaise, it.expensePaise) } ?: 0L
            val incomeColor = financeColors.income
            val expenseColor = financeColors.expense

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.monthlyTrend,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MiniLegend(color = incomeColor, label = strings.income)
                            MiniLegend(color = expenseColor, label = strings.expense)
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val groupWidth = size.width / trendBuckets.size.coerceAtLeast(1)
                        val barWidth = (groupWidth * 0.28f).coerceAtMost(18.dp.toPx())
                        val gap = 3.dp.toPx()
                        val baseline = size.height

                        trendBuckets.forEachIndexed { index, bucket ->
                            val centerX = groupWidth * index + groupWidth / 2f
                            val incHeight = if (maxVal > 0L) (bucket.incomePaise.toFloat() / maxVal) * (baseline - 8.dp.toPx()) else 0f
                            val expHeight = if (maxVal > 0L) (bucket.expensePaise.toFloat() / maxVal) * (baseline - 8.dp.toPx()) else 0f

                            drawRoundRect(
                                color = incomeColor.copy(alpha = if (incHeight > 0f) 1f else 0.15f),
                                topLeft = Offset(centerX - barWidth - gap / 2f, baseline - incHeight.coerceAtLeast(4.dp.toPx())),
                                size = Size(barWidth, incHeight.coerceAtLeast(4.dp.toPx())),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            drawRoundRect(
                                color = expenseColor.copy(alpha = if (expHeight > 0f) 1f else 0.15f),
                                topLeft = Offset(centerX + gap / 2f, baseline - expHeight.coerceAtLeast(4.dp.toPx())),
                                size = Size(barWidth, expHeight.coerceAtLeast(4.dp.toPx())),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        trendBuckets.forEach { bucket ->
                            Text(
                                text = bucket.month.shortLabel(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item(key = "share_report_card") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.shareReport,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = onShareSummary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_summary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.shareSummary)
                    }

                    OutlinedButton(
                        onClick = onExportCsv,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.exportCsv)
                    }
                }
            }
        }

        item(key = "cloud_backup_card") {
            Card(
                onClick = onOpenCloudSync,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .testTag("insights_cloud_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (currentUser != null) Icons.Default.CloudDone else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.cloudSyncTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentUser?.email ?: strings.signInWithGoogle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendRow(
    dotColor: androidx.compose.ui.graphics.Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniLegend(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
