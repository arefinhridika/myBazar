package com.example.mybazar.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class TimestampBounds(
    val minTimestamp: Long?,
    val maxTimestamp: Long?
)

@Dao
interface ShoppingDao {

    @Query("SELECT * FROM shopping_items ORDER BY timestamp DESC")
    fun getAllItems(): Flow<List<ShoppingItem>>

    @Query("SELECT MIN(timestamp) AS minTimestamp, MAX(timestamp) AS maxTimestamp FROM shopping_items")
    fun getTimestampBounds(): Flow<TimestampBounds>

    @Query("SELECT * FROM shopping_items WHERE timestamp >= :startTimestamp AND timestamp < :endTimestamp ORDER BY timestamp DESC")
    fun getItemsForDateRange(startTimestamp: Long, endTimestamp: Long): Flow<List<ShoppingItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ShoppingItem): Long

    @Update
    suspend fun updateItem(item: ShoppingItem)

    @Delete
    suspend fun deleteItem(item: ShoppingItem)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    @Query("SELECT * FROM shopping_items ORDER BY timestamp DESC")
    suspend fun getAllItemsOnce(): List<ShoppingItem>

    @Query("SELECT * FROM shopping_items WHERE cloudId = :cloudId LIMIT 1")
    suspend fun getByCloudId(cloudId: String): ShoppingItem?

    @Query("SELECT * FROM shopping_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: Long): ShoppingItem?

    @Query("DELETE FROM shopping_items")
    suspend fun deleteAll()
}
