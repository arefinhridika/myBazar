package com.example.mybazar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.mybazar.data.TransactionType
import com.example.mybazar.ui.theme.LocalFinanceColors
import com.example.mybazar.util.LocalAppStrings
import com.example.mybazar.util.MoneyUtils

@Composable
fun ConfirmSaveDialog(
    draftItem: DraftItem,
    onConfirm: (name: String, amountPaise: Long, type: TransactionType) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    val financeColors = LocalFinanceColors.current

    var name by remember(draftItem) { mutableStateOf(draftItem.name) }
    var selectedType by remember(draftItem) { mutableStateOf(draftItem.type) }
    var takaText by remember(draftItem) {
        mutableStateOf(MoneyUtils.formatPaiseToTakaPlain(draftItem.amountPaise, lang))
    }

    val parsedPaise = remember(takaText) { MoneyUtils.parseTakaToPaise(takaText) }
    val isFormValid = name.isNotBlank() && parsedPaise > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (draftItem.amountPaise > 0) strings.verifyNewEntry else strings.enterAmountTitle
            )
        },
        text = {
            Column {
                if (draftItem.rawText.isNotBlank()) {
                    Text(
                        text = "${strings.heardPrefix} \"${draftItem.rawText}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (draftItem.autoDetectedIncome) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = financeColors.incomeContainer,
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = strings.autoDetectedIncomeBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = financeColors.onIncomeContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = strings.entryTypeLabel,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == TransactionType.EXPENSE,
                        onClick = { selectedType = TransactionType.EXPENSE },
                        label = { Text(strings.expense) }
                    )
                    FilterChip(
                        selected = selectedType == TransactionType.INCOME,
                        onClick = { selectedType = TransactionType.INCOME },
                        label = { Text(strings.income) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.itemNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = takaText,
                    onValueChange = { takaText = it },
                    label = { Text(strings.amountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isFormValid,
                onClick = { onConfirm(name, parsedPaise, selectedType) },
                modifier = Modifier.testTag("confirm_save_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
