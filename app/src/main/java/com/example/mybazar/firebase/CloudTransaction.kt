package com.example.mybazar.firebase

import androidx.annotation.Keep
import com.example.mybazar.data.TransactionType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val amountPaise: Long = 0L,
    val type: String = TransactionType.EXPENSE.name,
    val timestampMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toTransactionType(): TransactionType {
        return TransactionType.entries.firstOrNull { it.name == type } ?: TransactionType.EXPENSE
    }

    fun updatedAtMillis(): Long {
        return updatedAt?.toDate()?.time ?: createdAt?.toDate()?.time ?: 0L
    }
}
