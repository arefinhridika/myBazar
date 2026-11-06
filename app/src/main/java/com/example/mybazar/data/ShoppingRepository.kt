package com.example.mybazar.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

interface ShoppingRepository {
    val allItems: Flow<List<ShoppingItem>>
    val totalIncomePaise: Flow<Long>
    val totalExpensePaise: Flow<Long>
    val distinctTimestamps: Flow<List<Long>>

    fun getItemsForDateRange(startTimestamp: Long, endTimestamp: Long): Flow<List<ShoppingItem>>
    fun getIncomeForDateRange(startTimestamp: Long, endTimestamp: Long): Flow<Long>
    fun getExpenseForDateRange(startTimestamp: Long, endTimestamp: Long): Flow<Long>

    suspend fun addItem(
        name: String,
        amountPaise: Long,
        type: TransactionType,
        timestamp: Long = System.currentTimeMillis()
    ): Long

    suspend fun restoreItem(item: ShoppingItem): Long
    suspend fun deleteItem(item: ShoppingItem)
    suspend fun deleteItemById(id: Long)
    suspend fun clearAll()
}

class ShoppingRepositoryImpl(
    private val dao: ShoppingDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ShoppingRepository {

    override val allItems: Flow<List<ShoppingItem>> = dao.getAllItems()
    override val totalIncomePaise: Flow<Long> = dao.getTotalIncomePaise()
    override val totalExpensePaise: Flow<Long> = dao.getTotalExpensePaise()
    override val distinctTimestamps: Flow<List<Long>> = dao.getDistinctTimestamps()

    override fun getItemsForDateRange(startTimestamp: Long, endTimestamp: Long): Flow<List<ShoppingItem>> {
        return dao.getItemsForDateRange(startTimestamp, endTimestamp)
    }

    override fun getIncomeForDateRange(startTimestamp: Long, endTimestamp: Long): Flow<Long> {
        return dao.getIncomeForDateRange(startTimestamp, endTimestamp)
    }

    override fun getExpenseForDateRange(startTimestamp: Long, endTimestamp: Long): Flow<Long> {
        return dao.getExpenseForDateRange(startTimestamp, endTimestamp)
    }

    override suspend fun addItem(name: String, amountPaise: Long, type: TransactionType, timestamp: Long): Long {
        return withContext(ioDispatcher) {
            val item = ShoppingItem(name = name, amountPaise = amountPaise, type = type, timestamp = timestamp)
            dao.insertItem(item)
        }
    }

    override suspend fun restoreItem(item: ShoppingItem): Long {
        return withContext(ioDispatcher) {
            dao.insertItem(item)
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
