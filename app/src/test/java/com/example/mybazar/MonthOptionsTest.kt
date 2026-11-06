package com.example.mybazar

import com.example.mybazar.data.TimestampBounds
import com.example.mybazar.ui.ShoppingUiState
import com.example.mybazar.util.YearMonth
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthOptionsTest {

    private fun ts(year: Int, month: Int, day: Int): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    @Test
    fun noData_hasOnlyAllTime() {
        val bounds = TimestampBounds(null, null)
        assertEquals(
            listOf<YearMonth?>(null),
            ShoppingUiState.monthOptions(bounds, null, YearMonth(2026, 11))
        )
    }

    @Test
    fun noData_keepsSelectedMonth() {
        val selected = YearMonth(2026, 3)
        val options = ShoppingUiState.monthOptions(
            TimestampBounds(null, null),
            selected,
            YearMonth(2026, 11)
        )
        assertEquals(listOf<YearMonth?>(null, selected), options)
    }

    @Test
    fun rangeIsContinuousAndEndsWithCurrentMonth() {
        val bounds = TimestampBounds(ts(2026, 1, 5), ts(2026, 3, 10))
        val options = ShoppingUiState.monthOptions(bounds, null, YearMonth(2026, 11))

        assertEquals(12, options.size) // null + Nov 2026 down to Jan 2026
        assertEquals(null, options.first())
        assertEquals(YearMonth(2026, 11), options[1])
        assertEquals(YearMonth(2026, 1), options.last())
        assertTrue(YearMonth(2026, 9) in options) // a month with no transactions
    }

    @Test
    fun selectionOutsideRangeIsKept() {
        val bounds = TimestampBounds(ts(2026, 2, 1), ts(2026, 3, 1))
        val selected = YearMonth(2025, 12)
        val options = ShoppingUiState.monthOptions(bounds, selected, YearMonth(2026, 11))

        assertEquals(YearMonth(2026, 11), options[1])
        assertEquals(selected, options.last())
    }

    @Test
    fun futureDataExtendsLatestMonth() {
        val bounds = TimestampBounds(ts(2026, 1, 1), ts(2027, 2, 1))
        val options = ShoppingUiState.monthOptions(bounds, null, YearMonth(2026, 11))
        assertEquals(YearMonth(2027, 2), options[1])
    }

    @Test
    fun navigationBoundariesFollowSequence() {
        val march2026 = YearMonth(2026, 3)
        val jan2026 = YearMonth(2026, 1)
        val nov2025 = YearMonth(2025, 11)
        val sequence = listOf<YearMonth?>(null, march2026, jan2026, nov2025)

        var state = ShoppingUiState(selectedMonth = null, availableMonths = sequence)
        assertFalse(state.canGoNext)
        assertTrue(state.canGoPrevious)

        state = state.copy(selectedMonth = sequence[1])
        assertTrue(state.canGoNext)
        assertTrue(state.canGoPrevious)

        state = state.copy(selectedMonth = sequence[2])
        assertTrue(state.canGoNext)
        assertTrue(state.canGoPrevious)

        state = state.copy(selectedMonth = sequence[3])
        assertTrue(state.canGoNext)
        assertFalse(state.canGoPrevious)
    }

    @Test
    fun emptySequenceDisablesBothChevrons() {
        val state = ShoppingUiState(selectedMonth = null, availableMonths = listOf(null))
        assertFalse(state.canGoNext)
        assertFalse(state.canGoPrevious)
    }
}
