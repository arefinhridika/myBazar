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
    fun formatAmount_formatsWithBanglaDigitsByDefault() {
        MoneyUtils.USE_BANGLA_DIGITS = true
        assertEquals("৳ ১.১৫", MoneyUtils.formatAmount(115L))
        assertEquals("৳ ২,৯৯,০০,০০০", MoneyUtils.formatAmount(2990000000L))
        assertEquals("৳ ১২০.৫০", MoneyUtils.formatAmount(12050L))
    }

    @Test
    fun formatAmount_formatsWithEnglishDigitsWhenFlagDisabled() {
        MoneyUtils.USE_BANGLA_DIGITS = false
        assertEquals("৳ 1.15", MoneyUtils.formatAmount(115L))
        assertEquals("৳ 2,99,00,000", MoneyUtils.formatAmount(2990000000L))
        assertEquals("৳ 120.50", MoneyUtils.formatAmount(12050L))
        MoneyUtils.USE_BANGLA_DIGITS = true
    }

    @Test
    fun formatAmountParts_hidesZeroDecimalsWhenRequested() {
        MoneyUtils.USE_BANGLA_DIGITS = true
        val (intPart1, decPart1) = MoneyUtils.formatAmountParts(12000L, hideZeroDecimals = true)
        assertEquals("৳ ১২০", intPart1)
        assertEquals("", decPart1)

        val (intPart2, decPart2) = MoneyUtils.formatAmountParts(12050L, hideZeroDecimals = true)
        assertEquals("৳ ১২০", intPart2)
        assertEquals(".৫০", decPart2)
    }

    @Test
    fun formatDateHeader_returnsTodayForCurrentTime() {
        assertEquals("আজ", MoneyUtils.formatDateHeader(System.currentTimeMillis()))
    }
}
