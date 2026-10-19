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
        "দুইশো" to 200.0, "দুইশত" to 200.0,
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
        "চল্লিশ" to 40.0, "চলিশ" to 40.0,
        "পঞ্চাশ" to 50.0,
        "ষাট" to 60.0,
        "সত্তর" to 70.0,
        "আশি" to 80.0,
        "নব্বই" to 90.0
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
        val sb = StringBuilder()
        for (ch in text) {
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
