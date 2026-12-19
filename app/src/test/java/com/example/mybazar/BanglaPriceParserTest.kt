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
    fun parse_elevenLabsSpokenLakhNumber() {
        val result = BanglaPriceParser.parse("চাল পাঁচ লাখ আটানব্বই হাজার দুইশত টাকা")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("চাল", success.name)
        assertEquals(598200.0, success.taka, 0.01)
    }

    @Test
    fun parse_largeSpokenBanglaWords() {
        val result1 = BanglaPriceParser.parse("চাল পাঁচ হাজার নয়শো নিরানব্বই টাকা")
        assertTrue(result1 is ParseResult.Success)
        val success1 = result1 as ParseResult.Success
        assertEquals("চাল", success1.name)
        assertEquals(5999.0, success1.taka, 0.01)

        val result2 = BanglaPriceParser.parse("মোবাইল আটাত্তর হাজার নয়শত পঁয়তাল্লিশ টাকা")
        assertTrue(result2 is ParseResult.Success)
        val success2 = result2 as ParseResult.Success
        assertEquals("মোবাইল", success2.name)
        assertEquals(78945.0, success2.taka, 0.01)
    }

    @Test
    fun parse_quantityWithPriceAndWithoutPrice() {
        val resultWithPrice = BanglaPriceParser.parse("চাল ৫ কেজি পাঁচ হাজার টাকা")
        assertTrue(resultWithPrice is ParseResult.Success)
        val successOne = resultWithPrice as ParseResult.Success
        assertEquals("চাল 5 কেজি", successOne.name)
        assertEquals(5000.0, successOne.taka, 0.01)

        val resultWithoutPrice = BanglaPriceParser.parse("চাল ৫ কেজি")
        assertTrue(resultWithoutPrice is ParseResult.Success)
        val successThree = resultWithoutPrice as ParseResult.Success
        assertEquals("চাল 5 কেজি", successThree.name)
        assertEquals(0.0, successThree.taka, 0.01)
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
    fun parse_takaAndPaisa() {
        val result = BanglaPriceParser.parse("চাল ৫০ টাকা ৫০ পয়সা")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals("চাল", success.name)
        assertEquals(50.50, success.taka, 0.01)
    }

    @Test
    fun parse_incomeKeywordsDefaultToExpense() {
        val salary = BanglaPriceParser.parse("বেতন ২৫০০০ টাকা")
        assertTrue(salary is ParseResult.Success)
        salary as ParseResult.Success
        assertEquals(com.example.mybazar.data.TransactionType.EXPENSE, salary.type)
        assertEquals("বেতন", salary.name)
        assertEquals(25000.0, salary.taka, 0.01)

        val deposit = BanglaPriceParser.parse("জমা টিউশন ৫০০০ টাকা")
        assertTrue(deposit is ParseResult.Success)
        deposit as ParseResult.Success
        assertEquals(com.example.mybazar.data.TransactionType.EXPENSE, deposit.type)
        assertEquals("জমা টিউশন", deposit.name)
        assertEquals(5000.0, deposit.taka, 0.01)

        val englishRefund = BanglaPriceParser.parse("Refund 300 taka")
        assertTrue(englishRefund is ParseResult.Success)
        englishRefund as ParseResult.Success
        assertEquals(com.example.mybazar.data.TransactionType.EXPENSE, englishRefund.type)
        assertEquals("refund", englishRefund.name.lowercase())
        assertEquals(300.0, englishRefund.taka, 0.01)

        val rentExpense = BanglaPriceParser.parse("বাসা ভাড়া ১৫০০০ টাকা")
        assertTrue(rentExpense is ParseResult.Success)
        rentExpense as ParseResult.Success
        assertEquals(com.example.mybazar.data.TransactionType.EXPENSE, rentExpense.type)
        assertEquals(15000.0, rentExpense.taka, 0.01)
    }
}
