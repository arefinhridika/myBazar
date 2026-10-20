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

        val result3 = BanglaPriceParser.parse("চাল ৫ কেজি দুই হাজার নয়শো নিরানব্বই")
        assertTrue(result3 is ParseResult.Success)
        val success3 = result3 as ParseResult.Success
        assertEquals("চাল 5 কেজি", success3.name)
        assertEquals(2999.0, success3.taka, 0.01)
    }

    @Test
    fun parse_mixedLargeNumbers() {
        val result1 = BanglaPriceParser.parse("জমি সাত লক্ষ ৭৮ হাজার টাকা")
        assertTrue(result1 is ParseResult.Success)
        val success1 = result1 as ParseResult.Success
        assertEquals("জমি", success1.name)
        assertEquals(778000.0, success1.taka, 0.01)

        val result2 = BanglaPriceParser.parse("ল্যাপটপ ৭৮ হাজার ৯৪৫ টাকা")
        assertTrue(result2 is ParseResult.Success)
        val success2 = result2 as ParseResult.Success
        assertEquals("ল্যাপটপ", success2.name)
        assertEquals(78945.0, success2.taka, 0.01)
    }

    @Test
    fun parse_quantityWithPriceAndWithoutPrice() {
        val resultWithPrice = BanglaPriceParser.parse("চাল ৫ কেজি পাঁচ হাজার টাকা")
        assertTrue(resultWithPrice is ParseResult.Success)
        val successOne = resultWithPrice as ParseResult.Success
        assertEquals("চাল 5 কেজি", successOne.name)
        assertEquals(5000.0, successOne.taka, 0.01)

        val resultWithDigitPrice = BanglaPriceParser.parse("চাল ৫ কেজি ৫০ টাকা")
        assertTrue(resultWithDigitPrice is ParseResult.Success)
        val successTwo = resultWithDigitPrice as ParseResult.Success
        assertEquals("চাল 5 কেজি", successTwo.name)
        assertEquals(50.0, successTwo.taka, 0.01)

        val resultWithoutPrice = BanglaPriceParser.parse("চাল ৫ কেজি")
        assertTrue(resultWithoutPrice is ParseResult.Failure)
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

    @Test
    fun parse_target5999WordVariants() {
        val cases = mapOf(
            "পাঁচ হাজার নয়শো নিরানব্বই" to 5999.0,
            "পাঁচ হাজার নইশো নিরানব্বই টাকা" to 5999.0,
            "পাঁচ হাজার নয়শত নিরানবই টাকা" to 5999.0,
            "চাল ৫ হাজার ৯৯৯ টাকা" to 5999.0
        )
        for ((input, expected) in cases) {
            val result = BanglaPriceParser.parse(input)
            assertTrue("Failed for: $input -> $result", result is ParseResult.Success)
            assertEquals(expected, (result as ParseResult.Success).taka, 0.01)
        }
    }

    @Test
    fun parse_target78945WordVariants() {
        val cases = mapOf(
            "আটাত্তর হাজার নয়শত পঁয়তাল্লিশ" to 78945.0,
            "আঠাত্তর হাজার নয়শো পয়তাল্লিশ টাকা" to 78945.0,
            "মোবাইল ৭৮ হাজার ৯৪৫ টাকা" to 78945.0
        )
        for ((input, expected) in cases) {
            val result = BanglaPriceParser.parse(input)
            assertTrue("Failed for: $input -> $result", result is ParseResult.Success)
            assertEquals(expected, (result as ParseResult.Success).taka, 0.01)
        }
    }

    @Test
    fun parse_targetLakhVariants() {
        val cases = mapOf(
            "সাত লক্ষ ৭৮ হাজার" to 778000.0,
            "সাত লাখ আটাত্তর হাজার টাকা" to 778000.0,
            "জমি ৭ লক্ষ ৭৮ হাজার ৯৪৫ টাকা" to 778945.0
        )
        for ((input, expected) in cases) {
            val result = BanglaPriceParser.parse(input)
            assertTrue("Failed for: $input -> $result", result is ParseResult.Success)
            assertEquals(expected, (result as ParseResult.Success).taka, 0.01)
        }
    }

    @Test
    fun parse_hierarchyRejectsOutOfOrder() {
        val result = BanglaPriceParser.parse("হাজার লাখ")
        if (result is ParseResult.Success) {
            assertTrue(result.taka < 1e8)
        } else {
            assertTrue(result is ParseResult.Failure)
        }
    }

    @Test
    fun parse_bareScalesAndPunctuation() {
        val thousand = BanglaPriceParser.parse("চাল হাজার টাকা")
        assertTrue(thousand is ParseResult.Success)
        assertEquals(1000.0, (thousand as ParseResult.Success).taka, 0.01)

        val lakh = BanglaPriceParser.parse("জমি ১,২০,০০০ টাকা,")
        assertTrue(lakh is ParseResult.Success)
        assertEquals(120000.0, (lakh as ParseResult.Success).taka, 0.01)

        val symbol = BanglaPriceParser.parse("ডাল ৳৫০")
        assertTrue(symbol is ParseResult.Success)
        assertEquals(50.0, (symbol as ParseResult.Success).taka, 0.01)
    }

    @Test
    fun parse_paisaAndDecimalWords() {
        val paisa = BanglaPriceParser.parse("চাল পঞ্চাশ টাকা পঞ্চাশ পয়সা")
        assertTrue(paisa is ParseResult.Success)
        assertEquals(50.50, (paisa as ParseResult.Success).taka, 0.01)

        val decimal = BanglaPriceParser.parse("তেল পঞ্চাশ দশমিক পাঁচ শূন্য টাকা")
        assertTrue(decimal is ParseResult.Success)
        assertEquals(50.50, (decimal as ParseResult.Success).taka, 0.01)
    }

    @Test
    fun parse_acceptanceExamples() {
        val cases = listOf(
            Triple("সয়াবিন তেল ২ লিটার ৪৫০ টাকা", "সয়াবিন তেল 2 লিটার", 450.0),
            Triple("চাল ৫ কেজি দুই হাজার নয়শো নিরানব্বই", "চাল 5 কেজি", 2999.0),
            Triple("ফোন পাঁচ হাজার নয়শো নিরানব্বই", "ফোন", 5999.0),
            Triple("মোবাইল আটাত্তর হাজার নয়শত পঁয়তাল্লিশ টাকা", "মোবাইল", 78945.0),
            Triple("ল্যাপটপ ৭৮ হাজার ৯৪৫ টাকা", "ল্যাপটপ", 78945.0),
            Triple("জমি সাত লক্ষ ৭৮ হাজার টাকা", "জমি", 778000.0),
            Triple("জমি ৭ লক্ষ ৭৮ হাজার ৯৪৫ টাকা", "জমি", 778945.0),
            Triple("গরুর মাংস ৮৫০ টাকা", "গরুর মাংস", 850.0)
        )
        for ((input, expectedName, expectedTaka) in cases) {
            val result = BanglaPriceParser.parse(input)
            assertTrue("Failed for: $input -> $result", result is ParseResult.Success)
            val success = result as ParseResult.Success
            assertEquals("Name mismatch for: $input", expectedName, success.name)
            assertEquals("Amount mismatch for: $input", expectedTaka, success.taka, 0.01)
        }
    }

    @Test
    fun parse_sttGluedAndSplitVariants() {
        val cases = mapOf(
            "পাঁচহাজার নয় শো নিরানব্বই" to 5999.0,
            "ফোন পাচ হাজার নইশো নিরানব্বই" to 5999.0,
            "তেল 450টাকা" to 450.0,
            "সয়াবিন তেল ২লিটার ৪৫০" to 450.0,
            "চাল 5 কেজি 2000 টাকা" to 2000.0
        )
        for ((input, expected) in cases) {
            val result = BanglaPriceParser.parse(input)
            assertTrue("Failed for: $input -> $result", result is ParseResult.Success)
            assertEquals("Amount mismatch for: $input", expected, (result as ParseResult.Success).taka, 0.01)
        }
    }

    @Test
    fun parse_doesNotAddQuantityDigitsOntoPrice() {
        val result = BanglaPriceParser.parse("সয়াবিন তেল 2 450")
        assertTrue(result is ParseResult.Success)
        val success = result as ParseResult.Success
        assertEquals(450.0, success.taka, 0.01)
        assertEquals("সয়াবিন তেল 2", success.name)
    }

    @Test
    fun parse_missingPriceSuggestsItemName() {
        val result = BanglaPriceParser.parse("চাল ৫ কেজি")
        assertTrue(result is ParseResult.Failure)
        val failure = result as ParseResult.Failure
        assertEquals("চাল 5 কেজি", failure.suggestedName)
    }
}
