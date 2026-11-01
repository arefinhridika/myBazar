package com.example.mybazar.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingDao {

    @Query("SELECT * FROM shopping_items ORDER BY timestamp DESC")
    fun getAllItems(): Flow<List<ShoppingItem>>

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM shopping_items WHERE type = 'INCOME'")
    fun getTotalIncomePaise(): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM shopping_items WHERE type = 'EXPENSE'")
    fun getTotalExpensePaise(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ShoppingItem): Long

    @Delete
    suspend fun deleteItem(item: ShoppingItem)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    @Query("DELETE FROM shopping_items")
    suspend fun deleteAll()
}
