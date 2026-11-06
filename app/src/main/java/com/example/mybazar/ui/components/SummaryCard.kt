package com.example.mybazar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mybazar.ui.theme.LocalFinanceColors
import com.example.mybazar.util.MoneyUtils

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
    val netParts = remember(netBalancePaise) { MoneyUtils.formatAmountParts(netBalancePaise) }
    val netBalanceText = if (netBalancePaise == 0L) {
        "৳ ০"
    } else {
        val sign = if (netBalancePaise > 0) "+ " else "- "
        sign + netParts.first
    }
    val decPart = netParts.second

    val incomeText = remember(totalIncomePaise) {
        if (totalIncomePaise == 0L) "৳ ০" else "+ " + MoneyUtils.formatAmount(totalIncomePaise)
    }
    val incomeColor = if (totalIncomePaise == 0L) neutralColor else financeColors.income

    val expenseText = remember(totalExpensePaise) {
        if (totalExpensePaise == 0L) "৳ ০" else "- " + MoneyUtils.formatAmount(totalExpensePaise)
    }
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
