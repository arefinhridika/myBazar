package com.example.mybazar.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionType {
    EXPENSE, // খরচ
    INCOME   // জমা
}

@Entity(
    tableName = "shopping_items",
    indices = [Index(value = ["timestamp"])]
)
data class ShoppingItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "amountPaise")
    val amountPaise: Long,
    @ColumnInfo(name = "type")
    val type: TransactionType = TransactionType.EXPENSE,
    val timestamp: Long = System.currentTimeMillis()
) {
    @get:Ignore
    val taka: Double
        get() = amountPaise / 100.0
}
