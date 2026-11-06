package com.example.mybazar

import com.example.mybazar.data.ShoppingItem
import com.example.mybazar.data.TransactionType
import com.example.mybazar.util.groupItemsByDateHeader
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemGroupingTest {

    @Test
    fun emptyInputProducesNoGroups() {
        assertTrue(groupItemsByDateHeader(emptyList()).isEmpty())
    }

    @Test
    fun sameDayItemsShareOneHeader() {
        val now = System.currentTimeMillis()
        val items = listOf(
            ShoppingItem(id = 2, name = "দুধ", amountPaise = 200, type = TransactionType.EXPENSE, timestamp = now),
            ShoppingItem(id = 1, name = "চাল", amountPaise = 100, type = TransactionType.EXPENSE, timestamp = now - 1000)
        )

        val grouped = groupItemsByDateHeader(items)

        assertEquals(1, grouped.size)
        assertEquals(listOf(2L, 1L), grouped.values.first().map { it.id })
    }

    @Test
    fun differentDaysCreateSeparateHeaders() {
        val now = System.currentTimeMillis()
        val yesterday = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -1)
        }.timeInMillis

        val items = listOf(
            ShoppingItem(id = 2, name = "দুধ", amountPaise = 200, type = TransactionType.EXPENSE, timestamp = now),
            ShoppingItem(id = 1, name = "চাল", amountPaise = 100, type = TransactionType.EXPENSE, timestamp = yesterday)
        )

        val grouped = groupItemsByDateHeader(items)

        assertEquals(listOf("আজ", "গতকাল"), grouped.keys.toList())
        assertEquals(listOf(2L), grouped.getValue("আজ").map { it.id })
        assertEquals(listOf(1L), grouped.getValue("গতকাল").map { it.id })
    }
}
