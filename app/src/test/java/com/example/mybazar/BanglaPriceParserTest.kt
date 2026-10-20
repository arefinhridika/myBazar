package com.example.mybazar

import com.example.mybazar.voice.BanglaPriceParser
import com.example.mybazar.voice.ParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BanglaPriceParserTest {

    @Test
    fun parse_banglaDigitsWithCurrencyWord() {
        val result = BanglaPriceParser.parse("চাল ১২০ টাকা")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("চাল", success.name)
        assertEquals(120.0, success.taka, 0.01)
    }

    @Test
    fun parse_englishDigitsWithTaka() {
        val result = BanglaPriceParser.parse("ডাল 250 taka")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("ডাল", success.name)
        assertEquals(250.0, success.taka, 0.01)
    }

    @Test
    fun parse_decimalPrice() {
        val result = BanglaPriceParser.parse("সয়াবিন তেল ৫০.৫০ টাকা")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("সয়াবিন তেল", success.name)
        assertEquals(50.50, success.taka, 0.01)
    }

    @Test
    fun parse_commaSeparatedPrice() {
        val result = BanglaPriceParser.parse("ঘি ১,২০০ টাকা")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("ঘি", success.name)
        assertEquals(1200.0, success.taka, 0.01)
    }

    @Test
    fun parse_largePureBanglaDigits() {
        val result1 = BanglaPriceParser.parse("ফোন ৫৯৯৯ টাকা")
        assertTrue(result1 is ParseResult.Success)
        val success1 = result1 as ParseResult.Success
        assertEquals("ফোন", success1.name)
        assertEquals(5999.0, success1.taka, 0.01)

        val result2 = BanglaPriceParser.parse("ল্যাপটপ ৭৮৯৪৫ টাকা")
        assertTrue(result2 is ParseResult.Success)
        val success2 = result2 as ParseResult.Success
        assertEquals("ল্যাপটপ", success2.name)
        assertEquals(78945.0, success2.taka, 0.01)

        val result3 = BanglaPriceParser.parse("জমি ৭৭৮৯৪৫ টাকা")
        assertTrue(result3 is ParseResult.Success)
        val success3 = result3 as ParseResult.Success
        assertEquals("জমি", success3.name)
        assertEquals(778945.0, success3.taka, 0.01)
    }

    @Test
    fun parse_quantityWithPriceAndWithoutPrice() {
        val resultWithPrice = BanglaPriceParser.parse("চাল ৫ কেজি ২০০০ টাকা")
        assertTrue(resultWithPrice is ParseResult.Success)
        val successOne = resultWithPrice as ParseResult.Success
        assertEquals("চাল 5 কেজি", successOne.name)
        assertEquals(2000.0, successOne.taka, 0.01)

        val resultWithDigitPrice = BanglaPriceParser.parse("চাল ৫ কেজি ৫০ টাকা")
        assertTrue(resultWithDigitPrice is ParseResult.Success)
        val successTwo = resultWithDigitPrice as ParseResult.Success
        assertEquals("চাল 5 কেজি", successTwo.name)
        assertEquals(50.0, successTwo.taka, 0.01)

        val resultWithoutPrice = BanglaPriceParser.parse("চাল ৫ কেজি")
        assertTrue(resultWithoutPrice is ParseResult.Success)
        val successThree = resultWithoutPrice as ParseResult.Success
        assertEquals("চাল 5 কেজি", successThree.name)
        assertEquals(0.0, successThree.taka, 0.01)
    }

    @Test
    fun parse_quantitiesIsolatedFromPrice() {
        val oil = BanglaPriceParser.parse("সয়াবিন তেল ২ লিটার ৪৫০ টাকা")
        assertTrue(oil is ParseResult.Success)
        val successOil = oil as ParseResult.Success
        assertEquals("সয়াবিন তেল 2 লিটার", successOil.name)
        assertEquals(450.0, successOil.taka, 0.01)

        val beef = BanglaPriceParser.parse("গরুর মাংস ২ কেজি ১৮০০")
        assertTrue(beef is ParseResult.Success)
        val successBeef = beef as ParseResult.Success
        assertEquals("গরুর মাংস 2 কেজি", successBeef.name)
        assertEquals(1800.0, successBeef.taka, 0.01)
    }

    @Test
    fun parse_onlyNumberNoItem() {
        val result = BanglaPriceParser.parse("১২০")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("", success.name)
        assertEquals(120.0, success.taka, 0.01)
    }

    @Test
    fun parse_onlyTextNoPrice() {
        val result = BanglaPriceParser.parse("চাল")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("চাল", success.name)
        assertEquals(0.0, success.taka, 0.01)
    }

    @Test
    fun parse_emptyInput() {
        val result = BanglaPriceParser.parse("")
        assertTrue(result is ParseResult.Failure)
    }

    @Test
    fun parse_beefPrice() {
        val result = BanglaPriceParser.parse("গরুর মাংস ৮৫০ টাকা")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("গরুর মাংস", success.name)
        assertEquals(850.0, success.taka, 0.01)
    }
}
