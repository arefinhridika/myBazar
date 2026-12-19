package com.example.mybazar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.mybazar.util.LocalAppStrings
import com.example.mybazar.util.MoneyUtils

@Composable
fun ManualAddDialog(
    onConfirm: (name: String, amountPaise: Long, type: TransactionType) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<TransactionType?>(null) }
    var takaText by remember { mutableStateOf("") }

    val parsedPaise = remember(takaText) { MoneyUtils.parseTakaToPaise(takaText) }
    val isFormValid = selectedType != null && name.isNotBlank() && parsedPaise > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addNewEntryTitle) },
        text = {
            Column {
                Text(
                    text = strings.selectEntryTypeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selectedType == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == TransactionType.EXPENSE,
                        onClick = { selectedType = TransactionType.EXPENSE },
                        label = { Text(strings.expense) },
                        modifier = Modifier.testTag("manual_type_expense")
                    )
                    FilterChip(
                        selected = selectedType == TransactionType.INCOME,
                        onClick = { selectedType = TransactionType.INCOME },
                        label = { Text(strings.income) },
                        modifier = Modifier.testTag("manual_type_income")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.itemNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_name_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = takaText,
                    onValueChange = { takaText = it },
                    label = { Text(strings.amountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_amount_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isFormValid,
                onClick = {
                    selectedType?.let { currentType ->
                        onConfirm(name, parsedPaise, currentType)
                    }
                },
                modifier = Modifier.testTag("manual_add_confirm_button")
            ) {
                Text(strings.add)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
