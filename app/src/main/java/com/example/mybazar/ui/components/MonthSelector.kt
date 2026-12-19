package com.example.mybazar.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mybazar.ui.TransactionFilter
import com.example.mybazar.ui.theme.LocalFinanceColors
import com.example.mybazar.util.LocalAppStrings
import com.example.mybazar.util.YearMonth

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
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
                        enabled = canGoPrevious
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = strings.prevMonth,
                            tint = if (canGoPrevious) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(150.dp)
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onMonthClick)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = selectedMonth?.displayNameFor(strings.language) ?: strings.allTime,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onNextMonth,
                        enabled = canGoNext
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = strings.nextMonth,
                            tint = if (canGoNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = selectedFilter == TransactionFilter.ALL,
                onClick = { onFilterSelected(TransactionFilter.ALL) },
                label = { Text(strings.all) },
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
                label = { Text(strings.income) },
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
                label = { Text(strings.expense) },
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
