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
    fun parse_banglaWordsOneHundredTwenty() {
        val result = BanglaPriceParser.parse("আলু একশো বিশ টাকা")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("আলু", success.name)
        assertEquals(120.0, success.taka, 0.01)
    }

    @Test
    fun parse_banglaWordsTwoHundredFifty() {
        val result = BanglaPriceParser.parse("মুরগি দুইশত পঞ্চাশ")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("মুরগি", success.name)
        assertEquals(250.0, success.taka, 0.01)
    }

    @Test
    fun parse_banglaWordsThirtyFive() {
        val result = BanglaPriceParser.parse("লবণ পঁয়ত্রিশ টাকা")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("লবণ", success.name)
        assertEquals(35.0, success.taka, 0.01)
    }

    @Test
    fun parse_halfHundreds() {
        val resultOne = BanglaPriceParser.parse("চিনি দেড়শো টাকা")
        assertTrue(resultOne is ParseResult.Success)
        assertEquals(150.0, (resultOne as ParseResult.Success).taka, 0.01)

        val resultTwo = BanglaPriceParser.parse("মাছ আড়াইশো টাকা")
        assertTrue(resultTwo is ParseResult.Success)
        assertEquals(250.0, (resultTwo as ParseResult.Success).taka, 0.01)
    }

    @Test
    fun parse_fractionalThousands() {
        val resultOne = BanglaPriceParser.parse("ফোন দেড় হাজার টাকা")
        assertTrue(resultOne is ParseResult.Success)
        val successOne = resultOne as ParseResult.Success
        assertEquals("ফোন", successOne.name)
        assertEquals(1500.0, successOne.taka, 0.01)

        val resultTwo = BanglaPriceParser.parse("টেলিভিশন আড়াই হাজার টাকা")
        assertTrue(resultTwo is ParseResult.Success)
        val successTwo = resultTwo as ParseResult.Success
        assertEquals("টেলিভিশন", successTwo.name)
        assertEquals(2500.0, successTwo.taka, 0.01)
    }

    @Test
    fun parse_banglaWordsOneThousand() {
        val result = BanglaPriceParser.parse("মাছ এক হাজার টাকা")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("মাছ", success.name)
        assertEquals(1000.0, success.taka, 0.01)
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
        val result = BanglaPriceParser.parse("केवल চাল")
        assertTrue(result is ParseResult.Failure)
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
