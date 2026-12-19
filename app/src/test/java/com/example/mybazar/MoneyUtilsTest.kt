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
        assertEquals(12000000L, MoneyUtils.parseTakaToPaise("১,২০,০০০"))
        assertEquals(0L, MoneyUtils.parseTakaToPaise("9999999999999999999999"))
        assertEquals(0L, MoneyUtils.parseTakaToPaise("-50"))
    }

    @Test
    fun doubleTakaToPaise_convertsCorrectly() {
        assertEquals(115L, MoneyUtils.doubleTakaToPaise(1.15))
        assertEquals(1000L, MoneyUtils.doubleTakaToPaise(10.00))
        assertEquals(2990000000L, MoneyUtils.doubleTakaToPaise(29900000.0))
    }

    @Test
    fun formatAmount_usesBanglaDigitsAndIndianGrouping() {
        assertEquals("৳ ১.১৫", MoneyUtils.formatAmount(115L))
        assertEquals("৳ ২,৯৯,০০,০০০", MoneyUtils.formatAmount(2990000000L))
        assertEquals("৳ ১২০.৫০", MoneyUtils.formatAmount(12050L))
    }

    @Test
    fun formatAmount_rendersNegativeSign() {
        assertEquals("- ৳ ১.১৫", MoneyUtils.formatAmount(-115L))
    }

    @Test
    fun formatPaiseToTakaPlain_omitsGroupSeparators() {
        assertEquals("১২০", MoneyUtils.formatPaiseToTakaPlain(12000L))
        assertEquals("১২০.৫০", MoneyUtils.formatPaiseToTakaPlain(12050L))
        assertEquals("২৯৯০০০০০", MoneyUtils.formatPaiseToTakaPlain(2990000000L))
        assertEquals("", MoneyUtils.formatPaiseToTakaPlain(0L))
    }

    @Test
    fun formatAmountParts_returnsAbsoluteParts() {
        val (intPart1, decPart1) = MoneyUtils.formatAmountParts(12000L)
        assertEquals("৳ ১২০", intPart1)
        assertEquals("", decPart1)

        val (intPart2, decPart2) = MoneyUtils.formatAmountParts(12050L)
        assertEquals("৳ ১২০", intPart2)
        assertEquals(".৫০", decPart2)

        val (intPart3, _) = MoneyUtils.formatAmountParts(-12050L)
        assertEquals("৳ ১২০", intPart3)
    }

    @Test
    fun formatDateHeader_returnsTodayForCurrentTime() {
        assertEquals("আজ", MoneyUtils.formatDateHeader(System.currentTimeMillis()))
    }

    @Test
    fun toBanglaDigits_convertsAsciiDigitsOnly() {
        assertEquals("১২০ টাকা", MoneyUtils.toBanglaDigits("120 টাকা"))
        assertEquals("০১২৩৪৫৬৭৮৯", MoneyUtils.toBanglaDigits("0123456789"))
    }
}
