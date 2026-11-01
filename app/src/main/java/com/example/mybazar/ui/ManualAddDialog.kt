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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.mybazar.data.TransactionType
import com.example.mybazar.util.MoneyUtils

@Composable
fun ManualAddDialog(
    onConfirm: (name: String, amountPaise: Long, type: TransactionType) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<TransactionType?>(null) }
    var takaText by remember { mutableStateOf("") }

    val parsedPaise = MoneyUtils.parseTakaToPaise(takaText)
    val isFormValid = selectedType != null && name.isNotBlank() && parsedPaise > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন হিসাব যোগ করুন (Add Entry)") },
        text = {
            Column {
                Text(
                    text = "এন্ট্রির ধরন নির্বাচন করুন (Select Type): *",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = if (selectedType == null) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == TransactionType.EXPENSE,
                        onClick = { selectedType = TransactionType.EXPENSE },
                        label = { Text("খরচ (Expense)") }
                    )
                    FilterChip(
                        selected = selectedType == TransactionType.INCOME,
                        onClick = { selectedType = TransactionType.INCOME },
                        label = { Text("জমা (Income)") }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("বিবরণ / নাম (Item Name)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = takaText,
                    onValueChange = { takaText = it },
                    label = { Text("টাকা / পরিমাণ (Taka)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isFormValid,
                onClick = {
                    val currentType = selectedType
                    if (currentType != null && isFormValid) {
                        onConfirm(name, parsedPaise, currentType)
                    }
                }
            ) {
                Text("যোগ করুন (Add)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল (Cancel)")
            }
        }
    )
}
