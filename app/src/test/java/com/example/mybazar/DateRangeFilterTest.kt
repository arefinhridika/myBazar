package com.example.mybazar

import com.example.mybazar.ui.ShoppingUiState
import com.example.mybazar.util.YearMonth
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DateRangeFilterTest {

    @Test
    fun availableMonths_sequenceStartsAllTimeThenMonthsDescending() {
        val march2026 = YearMonth(2026, 3)
        val jan2026 = YearMonth(2026, 1)
        val nov2025 = YearMonth(2025, 11)

        val monthsWithData = listOf(march2026, jan2026, nov2025)
        val available = listOf(null) + monthsWithData

        assertEquals(4, available.size)
        assertEquals(null, available[0]) // সব সময়
        assertEquals(march2026, available[1])
        assertEquals(jan2026, available[2])
        assertEquals(nov2025, available[3])
    }

    @Test
    fun uiState_navigationBoundariesFollowSequence() {
        val march2026 = YearMonth(2026, 3)
        val jan2026 = YearMonth(2026, 1)
        val nov2025 = YearMonth(2025, 11)
        val sequence = listOf(null, march2026, jan2026, nov2025)

        // At সব সময় (Index 0, default)
        var state = ShoppingUiState(selectedMonth = null, availableMonths = sequence)
        assertFalse(state.canGoNext)
        assertTrue(state.canGoPrevious)

        // Navigate to March 2026 (Index 1)
        state = state.copy(selectedMonth = sequence[1])
        assertTrue(state.canGoNext)
        assertTrue(state.canGoPrevious)

        // Navigate to Jan 2026 (Index 2)
        state = state.copy(selectedMonth = sequence[2])
        assertTrue(state.canGoNext)
        assertTrue(state.canGoPrevious)

        // Navigate to Nov 2025 (Index 3, oldest)
        state = state.copy(selectedMonth = sequence[3])
        assertTrue(state.canGoNext)
        assertFalse(state.canGoPrevious)
    }

    @Test
    fun uiState_emptyDataDisablesBothChevrons() {
        val state = ShoppingUiState(selectedMonth = null, availableMonths = listOf(null))
        assertFalse(state.canGoNext)
        assertFalse(state.canGoPrevious)
    }

    @Test
    fun monthsFromTimestamps_dedupesAndSortsDescending() {
        fun ts(year: Int, month: Int, day: Int): Long {
            val cal = Calendar.getInstance().apply {
                clear()
                set(year, month - 1, day, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        val march = YearMonth(2026, 3)
        val jan = YearMonth(2026, 1)
        val nov = YearMonth(2025, 11)

        val months = YearMonth.monthsFromTimestamps(
            listOf(
                ts(2026, 1, 5), ts(2026, 3, 10), ts(2026, 1, 20),
                ts(2025, 11, 1), 0L, ts(2026, 3, 15)
            )
        )

        assertEquals(listOf(march, jan, nov), months)
        assertEquals(emptyList<YearMonth>(), YearMonth.monthsFromTimestamps(emptyList()))
        assertEquals(emptyList<YearMonth>(), YearMonth.monthsFromTimestamps(listOf(0L, -1L)))
    }
}

