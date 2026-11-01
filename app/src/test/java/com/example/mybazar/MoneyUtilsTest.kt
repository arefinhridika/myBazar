package com.example.mybazar

import com.example.mybazar.util.MoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyUtilsTest {

    @Test
    fun parseTakaToPaise_exactPrecision() {
        assertEquals(115L, MoneyUtils.parseTakaToPaise("1.15"))
        assertEquals(10L, MoneyUtils.parseTakaToPaise("0.1"))
        assertEquals(9999999L, MoneyUtils.parseTakaToPaise("99999.99"))
        assertEquals(12050L, MoneyUtils.parseTakaToPaise("১২০.৫০"))
        assertEquals(2990000000L, MoneyUtils.parseTakaToPaise("২৯৯০0000"))
    }

    @Test
    fun doubleTakaToPaise_convertsCorrectly() {
        assertEquals(115L, MoneyUtils.doubleTakaToPaise(1.15))
        assertEquals(1000L, MoneyUtils.doubleTakaToPaise(10.00))
        assertEquals(2990000000L, MoneyUtils.doubleTakaToPaise(29900000.0))
    }

    @Test
    fun formatPaiseToCurrency_formatsWithCommas() {
        assertEquals("৳ 1.15", MoneyUtils.formatPaiseToCurrency(115L))
        assertEquals("৳ 29,900,000.00", MoneyUtils.formatPaiseToCurrency(2990000000L))
        assertEquals("৳ 120.50", MoneyUtils.formatPaiseToCurrency(12050L))
    }
}
