package com.example.mybazar.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

interface ShoppingRepository {
    val allItems: Flow<List<ShoppingItem>>
    val totalTaka: Flow<Double?>

    suspend fun addItem(name: String, taka: Double, timestamp: Long = System.currentTimeMillis()): Long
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
    override val totalTaka: Flow<Double?> = dao.getTotalTaka()

    override suspend fun addItem(name: String, taka: Double, timestamp: Long): Long {
        return withContext(ioDispatcher) {
            val item = ShoppingItem(name = name, taka = taka, timestamp = timestamp)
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
