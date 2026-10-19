package com.example.mybazar.voice

sealed class ParseResult {
    data class Success(val name: String, val taka: Double, val rawText: String) : ParseResult()
    data class Failure(val reason: String, val rawText: String) : ParseResult()
}

object BanglaPriceParser {

    private val banglaToEnglishDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    private val compoundHundreds = mapOf(
        "একশো" to 100.0, "একশত" to 100.0,
        "দেড়শো" to 150.0, "দেড়শো" to 150.0, "দেড়শত" to 150.0, "দেড়শত" to 150.0,
        "দুইশো" to 200.0, "দুইশত" to 200.0,
        "আড়াইশো" to 250.0, "আড়াইশো" to 250.0, "আড়াইশত" to 250.0, "আড়াইশত" to 250.0,
        "তিনশো" to 300.0, "তিনশত" to 300.0,
        "চারশো" to 400.0, "চারশত" to 400.0,
        "পাঁচশো" to 500.0, "পাচশো" to 500.0, "পাঁচশত" to 500.0, "পাচশত" to 500.0,
        "ছয়শো" to 600.0, "ছয়শত" to 600.0,
        "সাতশো" to 700.0, "সাতশত" to 700.0,
        "আটশো" to 800.0, "আটশত" to 800.0,
        "নয়শো" to 900.0, "নয়শত" to 900.0
    )

    private val numberWords = mapOf(
        "শূন্য" to 0.0,
        "এক" to 1.0, "একটা" to 1.0,
        "দুই" to 2.0, "দু" to 2.0, "দুটো" to 2.0, "দুইটা" to 2.0,
        "তিন" to 3.0, "তিনটা" to 3.0,
        "চার" to 4.0, "চারটা" to 4.0,
        "পাঁচ" to 5.0, "পাচ" to 5.0, "পাঁচটা" to 5.0,
        "ছয়" to 6.0, "ছয়" to 6.0, "ছয়টা" to 6.0,
        "সাত" to 7.0, "সাতটা" to 7.0,
        "আট" to 8.0, "আটটা" to 8.0,
        "নয়" to 9.0, "নয়" to 9.0, "নয়টা" to 9.0,
        "দশ" to 10.0,
        "এগারো" to 11.0, "এগার" to 11.0,
        "বারো" to 12.0, "বার" to 12.0,
        "তেরো" to 13.0, "তের" to 13.0,
        "চৌদ্দ" to 14.0,
        "পনেরো" to 15.0, "পনের" to 15.0,
        "ষোলো" to 16.0, "ষোল" to 16.0,
        "সতেরো" to 17.0, "সতের" to 17.0,
        "আঠারো" to 18.0, "আঠার" to 18.0,
        "উনিশ" to 19.0,
        "বিশ" to 20.0, "কুড়ি" to 20.0, "কুড়ি" to 20.0,
        "একুশ" to 21.0, "বাইশ" to 22.0, "তেইশ" to 23.0, "চব্বিশ" to 24.0,
        "পঁচিশ" to 25.0, "পচিশ" to 25.0, "ছাব্বিশ" to 26.0, "সাতাশ" to 27.0,
        "আঠাশ" to 28.0, "উনত্রিশ" to 29.0,
        "ত্রিশ" to 30.0, "তিরিশ" to 30.0,
        "একত্রিশ" to 31.0, "বত্রিশ" to 32.0, "তেত্রিশ" to 33.0, "চৌত্রিশ" to 34.0,
        "পঁয়ত্রিশ" to 35.0, "পয়ত্রিশ" to 35.0, "পয়ত্রিশ" to 35.0, "ছত্রিশ" to 36.0,
        "সাইত্রিশ" to 37.0, "আটত্রিশ" to 38.0, "ঊনচল্লিশ" to 39.0,
        "চল্লিশ" to 40.0, "চলিশ" to 40.0,
        "একচল্লিশ" to 41.0, "বিয়াল্লিশ" to 42.0, "বেয়াল্লিশ" to 42.0, "তেতাল্লিশ" to 43.0,
        "চৌয়াল্লিশ" to 44.0, "পঁয়তাল্লিশ" to 45.0, "পয়তাল্লিশ" to 45.0, "ছেচল্লিশ" to 46.0,
        "সাতচল্লিশ" to 47.0, "আটচল্লিশ" to 48.0, "ঊনপঞ্চাশ" to 49.0,
        "পঞ্চাশ" to 50.0,
        "একান্ন" to 51.0, "বায়ান্ন" to 52.0, "বায়ান্ন" to 52.0, "তিপ্পান্ন" to 53.0,
        "চুয়ান্ন" to 54.0, "পঞ্চান্ন" to 55.0, "ছাপ্পান্ন" to 56.0, "সাতান্ন" to 57.0,
        "আটান্ন" to 58.0, "ঊনষাট" to 59.0,
        "ষাট" to 60.0,
        "একষট্টি" to 61.0, "বাষট্টি" to 62.0, "তেষট্টি" to 63.0, "চৌষট্টি" to 64.0,
        "পঁয়ষট্টি" to 65.0, "পয়ষট্টি" to 65.0, "ছেষট্টি" to 66.0, "সাতষট্টি" to 67.0,
        "আটষট্টি" to 68.0, "ঊনসত্তর" to 69.0,
        "সত্তর" to 70.0,
        "একাত্তর" to 71.0, "বাহাত্তর" to 72.0, "তিহাত্তর" to 73.0, "চুয়াত্তর" to 74.0,
        "পঁচাত্তর" to 75.0, "পচাত্তর" to 75.0, "ছিয়াত্তর" to 76.0, "সাতাত্তর" to 77.0,
        "আটাত্তর" to 78.0, "ঊনআশি" to 79.0,
        "আশি" to 80.0,
        "একাশি" to 81.0, "বিরাশি" to 82.0, "তিরাশি" to 83.0, "চুরাশি" to 84.0,
        "পঁচাশি" to 85.0, "পঁচাশী" to 85.0, "ছিয়াশি" to 86.0, "সাতাশি" to 87.0,
        "আটাশি" to 88.0, "অষ্টাসি" to 88.0, "ঊননব্বই" to 89.0,
        "নব্বই" to 90.0,
        "একানব্বই" to 91.0, "বিরানব্বই" to 92.0, "তিরানব্বই" to 93.0, "চুরানব্বই" to 94.0,
        "পঁচানব্বই" to 95.0, "পচানব্বই" to 95.0, "ছিয়ানব্বই" to 96.0, "সাতানব্বই" to 97.0,
        "আটানব্বই" to 98.0, "নিরানব্বই" to 99.0,
        "দেড়" to 1.5, "দের" to 1.5, "আড়াই" to 2.5, "আরাই" to 2.5
    )

    private val scales = mapOf(
        "শত" to 100.0, "শো" to 100.0, "শ" to 100.0,
        "হাজার" to 1000.0,
        "লাখ" to 100000.0
    )

    private val currencyWords = setOf("টাকা", "টেকা", "taka", "tk", "৳", "টাকার")

    fun parse(rawText: String?): ParseResult {
        if (rawText.isNullOrBlank()) {
            return ParseResult.Failure("Empty input text", rawText ?: "")
        }

        val normalized = normalizeDigits(rawText)

        // Try direct digit match first
        val digitMatchResult = parseWithDigits(normalized, rawText)
        if (digitMatchResult != null) {
            return digitMatchResult
        }

        // Try parsing Bangla spoken number words
        val wordMatchResult = parseWithWords(rawText)
        if (wordMatchResult != null) {
            return wordMatchResult
        }

        return ParseResult.Failure("কোন টাকা/দাম পাওয়া যায়নি (No price found)", rawText)
    }

    private fun normalizeDigits(text: String): String {
        val uncommad = text.replace(",", "").replace("،", "")
        val sb = StringBuilder()
        for (ch in uncommad) {
            sb.append(banglaToEnglishDigits[ch] ?: ch)
        }
        return sb.toString()
    }

    private fun parseWithDigits(normalizedText: String, rawText: String): ParseResult? {
        val digitRegex = Regex("""(\d+(?:\.\d+)?)""")
        val matches = digitRegex.findAll(normalizedText).toList()

        if (matches.isEmpty()) return null

        // Pick the last numeric match as the price (e.g. "চাল ২ কেজি ১২০" -> 120)
        val lastMatch = matches.last()
        val price = lastMatch.value.toDoubleOrNull() ?: return null

        // Remove the price match from the text to extract item name
        val beforePrice = normalizedText.substring(0, lastMatch.range.first)
        val afterPrice = normalizedText.substring(lastMatch.range.last + 1)
        val rawItemText = "$beforePrice $afterPrice"

        val cleanName = cleanItemName(rawItemText)

        return ParseResult.Success(
            name = cleanName,
            taka = price,
            rawText = rawText
        )
    }

    private fun parseWithWords(rawText: String): ParseResult? {
        val tokens = rawText.split(Regex("""\s+""")).map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null

        // Find contiguous sub-sequence of tokens that form a Bangla number.
        // Prefer the longest valid token sequence.
        var bestNumber: Double? = null
        var bestStartIndex = -1
        var bestEndIndex = -1
        var bestLength = 0

        for (i in tokens.indices) {
            for (j in i until tokens.size) {
                val subList = tokens.subList(i, j + 1)
                val number = evaluateBanglaNumberWords(subList)
                val length = j - i + 1
                if (number != null && number > 0) {
                    if (length > bestLength) {
                        bestNumber = number
                        bestStartIndex = i
                        bestEndIndex = j
                        bestLength = length
                    }
                }
            }
        }

        if (bestNumber == null || bestStartIndex == -1) return null

        val remainingTokens = tokens.filterIndexed { index, _ -> index < bestStartIndex || index > bestEndIndex }
        val cleanName = cleanItemName(remainingTokens.joinToString(" "))

        return ParseResult.Success(
            name = cleanName,
            taka = bestNumber,
            rawText = rawText
        )
    }

    private fun evaluateBanglaNumberWords(words: List<String>): Double? {
        if (words.isEmpty()) return null

        // Check single compound word (e.g., "একশো", "দুইশত", "পঞ্চাশ")
        if (words.size == 1) {
            val single = words[0]
            compoundHundreds[single]?.let { return it }
            numberWords[single]?.let { return it }
            return null
        }

        var total = 0.0
        var currentSegment = 0.0
        var isValid = false

        for (word in words) {
            when {
                compoundHundreds.containsKey(word) -> {
                    currentSegment += compoundHundreds[word]!!
                    isValid = true
                }
                scales.containsKey(word) -> {
                    val scale = scales[word]!!
                    if (currentSegment == 0.0) currentSegment = 1.0
                    currentSegment *= scale
                    total += currentSegment
                    currentSegment = 0.0
                    isValid = true
                }
                numberWords.containsKey(word) -> {
                    currentSegment += numberWords[word]!!
                    isValid = true
                }
                else -> return null // Non-number word breaks sequence
            }
        }

        total += currentSegment
        return if (isValid && total > 0) total else null
    }

    private fun cleanItemName(text: String): String {
        val sanitized = text
            .replace(Regex("""[^\p{L}\p{M}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val tokens = sanitized.split(" ").filter { token ->
            token.isNotBlank() && !currencyWords.contains(token.lowercase())
        }

        return tokens.joinToString(" ")
    }
}
