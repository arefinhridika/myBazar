package com.example.mybazar.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.TransactionType
import com.example.mybazar.ui.theme.LocalFinanceColors
import com.example.mybazar.util.LocalAppStrings
import com.example.mybazar.util.MoneyUtils

@Composable
fun ConfirmDeleteDialog(
    item: ShoppingItem,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val strings = LocalAppStrings.current
    val lang = strings.language
    val isIncome = item.type == TransactionType.INCOME
    val amountText = remember(item.amountPaise, isIncome, lang) {
        val sign = if (isIncome) "+ " else "- "
        sign + MoneyUtils.formatAmount(item.amountPaise, language = lang)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.deleteConfirmTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isIncome) financeColors.income else financeColors.expense
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.deleteConfirmHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(strings.delete)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}
