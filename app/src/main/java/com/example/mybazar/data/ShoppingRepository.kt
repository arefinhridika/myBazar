package com.example.mybazar.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

interface ShoppingRepository {
    val allItems: Flow<List<ShoppingItem>>
    val timestampBounds: Flow<TimestampBounds>

    fun getItemsForDateRange(startTimestamp: Long, endTimestamp: Long): Flow<List<ShoppingItem>>

    suspend fun addItem(
        name: String,
        amountPaise: Long,
        type: TransactionType,
        timestamp: Long = System.currentTimeMillis()
    ): Long

    suspend fun getAllItemsOnce(): List<ShoppingItem>
    suspend fun getByCloudId(cloudId: String): ShoppingItem?
    suspend fun getItemById(id: Long): ShoppingItem?
    suspend fun restoreItem(item: ShoppingItem): Long
    suspend fun updateItem(item: ShoppingItem)
    suspend fun deleteItem(item: ShoppingItem)
    suspend fun deleteItemById(id: Long)
    suspend fun clearAll()
}

class ShoppingRepositoryImpl(
    private val dao: ShoppingDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ShoppingRepository {

    override val allItems: Flow<List<ShoppingItem>> = dao.getAllItems()
    override val timestampBounds: Flow<TimestampBounds> = dao.getTimestampBounds()

    override fun getItemsForDateRange(startTimestamp: Long, endTimestamp: Long): Flow<List<ShoppingItem>> {
        return dao.getItemsForDateRange(startTimestamp, endTimestamp)
    }

    override suspend fun addItem(name: String, amountPaise: Long, type: TransactionType, timestamp: Long): Long {
        return withContext(ioDispatcher) {
            val item = ShoppingItem(name = name, amountPaise = amountPaise, type = type, timestamp = timestamp)
            dao.insertItem(item)
        }
    }

    override suspend fun getAllItemsOnce(): List<ShoppingItem> {
        return withContext(ioDispatcher) { dao.getAllItemsOnce() }
    }

    override suspend fun getByCloudId(cloudId: String): ShoppingItem? {
        return withContext(ioDispatcher) { dao.getByCloudId(cloudId) }
    }

    override suspend fun getItemById(id: Long): ShoppingItem? {
        return withContext(ioDispatcher) { dao.getItemById(id) }
    }

    override suspend fun restoreItem(item: ShoppingItem): Long {
        return withContext(ioDispatcher) {
            dao.insertItem(item)
        }
    }

    override suspend fun updateItem(item: ShoppingItem) {
        withContext(ioDispatcher) {
            dao.updateItem(item)
        }
    }

    override suspend fun deleteItem(item: ShoppingItem) {
        withContext(ioDispatcher) {
            dao.deleteItem(item)
        }
    }

    override suspend fun deleteItemById(id: Long) {
        withContext(ioDispatcher) {
            dao.deleteItemById(id)
        }
    }

    override suspend fun clearAll() {
        withContext(ioDispatcher) {
            dao.deleteAll()
        }
    }
}
