package com.example.mybazar.voice

import java.text.Normalizer

sealed class ParseResult {
    data class Success(val name: String, val taka: Double, val rawText: String) : ParseResult()
    data class Failure(
        val reason: String,
        val rawText: String,
        val suggestedName: String = ""
    ) : ParseResult()
}

object BanglaPriceParser {

    private val banglaToEnglishDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    private val compoundHundreds = mapOf(
        "একশো" to 100.0, "একশত" to 100.0, "একশ" to 100.0, "একসো" to 100.0,
        "দুইশো" to 200.0, "দুইশত" to 200.0, "দুইশ" to 200.0, "দুশো" to 200.0, "দুশত" to 200.0, "দুশ" to 200.0,
        "তিনশো" to 300.0, "তিনশত" to 300.0, "তিনশ" to 300.0,
        "চারশো" to 400.0, "চারশত" to 400.0, "চারশ" to 400.0,
        "পাঁচশো" to 500.0, "পাঁচশত" to 500.0, "পাঁচশ" to 500.0, "পাচশো" to 500.0, "পাচশত" to 500.0, "পাচশ" to 500.0,
        "ছয়শো" to 600.0, "ছয়শত" to 600.0, "ছয়শ" to 600.0, "ছয়শো" to 600.0, "ছয়শত" to 600.0, "ছয়শ" to 600.0,
        "সাতশো" to 700.0, "সাতশত" to 700.0, "সাতশ" to 700.0,
        "আটশো" to 800.0, "আটশত" to 800.0, "আটশ" to 800.0,
        "নয়শো" to 900.0, "নয়শত" to 900.0, "নয়শ" to 900.0, "নয়শো" to 900.0, "নয়শত" to 900.0, "নয়শ" to 900.0,
        "নইশো" to 900.0, "নইশত" to 900.0, "নইশ" to 900.0, "নয়সো" to 900.0, "নয়সো" to 900.0, "নইসো" to 900.0,
        "দেড়শো" to 150.0, "দেড়শো" to 150.0, "দেড়শত" to 150.0, "দেড়শত" to 150.0, "দেড়শ" to 150.0, "দেড়শ" to 150.0,
        "আড়াইশো" to 250.0, "আড়াইশো" to 250.0, "আড়াইশত" to 250.0, "আড়াইশত" to 250.0, "আড়াইশ" to 250.0, "আড়াইশ" to 250.0
    )

    private val numberWords = mapOf(
        "শূন্য" to 0.0, "শুন্য" to 0.0, "জিরো" to 0.0, "zero" to 0.0,
        "এক" to 1.0, "একটা" to 1.0, "একটি" to 1.0,
        "দুই" to 2.0, "দু" to 2.0, "দুটো" to 2.0, "দুইটা" to 2.0, "দুটি" to 2.0, "দুটা" to 2.0,
        "তিন" to 3.0, "তিনটা" to 3.0, "তিনটি" to 3.0, "তিনটে" to 3.0,
        "চার" to 4.0, "চারটা" to 4.0, "চারটি" to 4.0,
        "পাঁচ" to 5.0, "পাচ" to 5.0, "পাঁচটা" to 5.0, "পাচটা" to 5.0,
        "ছয়" to 6.0, "ছয়" to 6.0, "ছয়টা" to 6.0, "ছয়টা" to 6.0,
        "সাত" to 7.0, "সাতটা" to 7.0, "সাতটি" to 7.0,
        "আট" to 8.0, "আটটা" to 8.0, "আটটি" to 8.0,
        "নয়" to 9.0, "নয়" to 9.0, "নয়টা" to 9.0, "নয়টা" to 9.0, "নই" to 9.0,
        "দশ" to 10.0, "এগারো" to 11.0, "এগার" to 11.0, "বারো" to 12.0, "বার" to 12.0,
        "তেরো" to 13.0, "তের" to 13.0, "চৌদ্দ" to 14.0, "চোদ্দ" to 14.0,
        "পনেরো" to 15.0, "পনের" to 15.0, "পোনেরো" to 15.0,
        "ষোলো" to 16.0, "ষোল" to 16.0, "সতেরো" to 17.0, "সতের" to 17.0,
        "আঠারো" to 18.0, "আঠার" to 18.0, "আটারো" to 18.0, "উনিশ" to 19.0,
        "বিশ" to 20.0, "কুড়ি" to 20.0, "কুড়ি" to 20.0, "কুডি" to 20.0,
        "একুশ" to 21.0, "বাইশ" to 22.0, "তেইশ" to 23.0, "চব্বিশ" to 24.0,
        "পঁচিশ" to 25.0, "পচিশ" to 25.0, "পচীশ" to 25.0, "ছাব্বিশ" to 26.0, "সাতাশ" to 27.0,
        "আঠাশ" to 28.0, "উনত্রিশ" to 29.0, "ত্রিশ" to 30.0, "তিরিশ" to 30.0,
        "একত্রিশ" to 31.0, "বত্রিশ" to 32.0, "তেত্রিশ" to 33.0, "চৌত্রিশ" to 34.0,
        "পঁয়ত্রিশ" to 35.0, "পয়ত্রিশ" to 35.0, "পয়ত্রিশ" to 35.0, "ছত্রিশ" to 36.0,
        "সাইত্রিশ" to 37.0, "আটত্রিশ" to 38.0, "ঊনচল্লিশ" to 39.0,
        "চল্লিশ" to 40.0, "চলিশ" to 40.0,
        "একচল্লিশ" to 41.0, "বিয়াল্লিশ" to 42.0, "বেয়াল্লিশ" to 42.0, "তেতাল্লিশ" to 43.0,
        "চৌয়াল্লিশ" to 44.0, "পঁয়তাল্লিশ" to 45.0, "পয়তাল্লিশ" to 45.0, "পঁয়তাল্লিশ" to 45.0, "ছেচল্লিশ" to 46.0,
        "সাতচল্লিশ" to 47.0, "আটচল্লিশ" to 48.0, "ঊনপঞ্চাশ" to 49.0,
        "পঞ্চাশ" to 50.0, "পঞ্চাস" to 50.0, "পচাশ" to 50.0,
        "একান্ন" to 51.0, "বায়ান্ন" to 52.0, "বায়ান্ন" to 52.0, "তিপ্পান্ন" to 53.0, "চুয়ান্ন" to 54.0,
        "পঞ্চান্ন" to 55.0, "ছাপ্পান্ন" to 56.0, "সাতান্ন" to 57.0, "আটান্ন" to 58.0, "ঊনষাট" to 59.0, "উনষাট" to 59.0,
        "ষাট" to 60.0, "শাট" to 60.0,
        "একষট্টি" to 61.0, "বাষট্টি" to 62.0, "তেষট্টি" to 63.0, "চৌষট্টি" to 64.0,
        "পঁয়ষট্টি" to 65.0, "পয়ষট্টি" to 65.0, "ছেষট্টি" to 66.0, "সাতষট্টি" to 67.0, "আটষট্টি" to 68.0, "ঊনসত্তর" to 69.0,
        "সত্তর" to 70.0, "সত্তুর" to 70.0,
        "একাত্তর" to 71.0, "বাহাত্তর" to 72.0, "তিহাত্তর" to 73.0, "চুয়াত্তর" to 74.0,
        "পঁচাত্তর" to 75.0, "পচাত্তর" to 75.0, "ছিয়াত্তর" to 76.0, "ছিয়াত্তর" to 76.0,
        "সাতাত্তর" to 77.0, "আটাত্তর" to 78.0, "আঠাত্তর" to 78.0, "আঠত্তর" to 78.0, "আটাওত্তর" to 78.0,
        "ঊনআশি" to 79.0, "উনআশি" to 79.0,
        "আশি" to 80.0,
        "একাশি" to 81.0, "বিরাশি" to 82.0, "তিরাশি" to 83.0, "চুরাশি" to 84.0,
        "পঁচাশি" to 85.0, "পঁচাশী" to 85.0, "পচাশি" to 85.0,
        "ছিয়াশি" to 86.0, "ছিয়াশি" to 86.0, "সাতাশি" to 87.0,
        "আটাশি" to 88.0, "অষ্টাসি" to 88.0, "ঊননব্বই" to 89.0, "উননব্বই" to 89.0,
        "নব্বই" to 90.0, "নবই" to 90.0,
        "একানব্বই" to 91.0, "বিরানব্বই" to 92.0, "তিরানব্বই" to 93.0, "চুরানব্বই" to 94.0,
        "পঁচানব্বই" to 95.0, "পচানব্বই" to 95.0, "ছিয়ানব্বই" to 96.0, "ছিয়ানব্বই" to 96.0,
        "সাতানব্বই" to 97.0, "আটানব্বই" to 98.0, "নিরানব্বই" to 99.0, "নিরানবই" to 99.0, "নিরানব্বয়" to 99.0,
        "দেড়" to 1.5, "দেড়" to 1.5, "দের" to 1.5, "ডের" to 1.5,
        "আড়াই" to 2.5, "আড়াই" to 2.5, "আরাই" to 2.5,
        "আধা" to 0.5, "অর্ধেক" to 0.5, "হাফ" to 0.5
    )

    private val scales = mapOf(
        "শত" to 100.0, "শো" to 100.0, "সো" to 100.0, "hundred" to 100.0,
        "হাজার" to 1000.0, "হাজর" to 1000.0, "হাজারে" to 1000.0, "হাজারের" to 1000.0, "thousand" to 1000.0,
        "লাখ" to 100000.0, "লক্ষ" to 100000.0, "লাক্ষ" to 100000.0, "লাক" to 100000.0,
        "lakh" to 100000.0, "lac" to 100000.0,
        "মিলিয়ন" to 1000000.0, "million" to 1000000.0,
        "কোটি" to 10000000.0, "কৌটি" to 10000000.0, "crore" to 10000000.0,
        "বিলিয়ন" to 1000000000.0
    )

    private val hundredJoiners = setOf("শত", "শো", "শ", "সো")

    private val quantityUnits = setOf(
        "কেজি", "কেজির", "কেজিটা", "কেজিটি", "কিলো", "কিলোগ্রাম", "kg", "kgs", "kilo", "kilogram",
        "গ্রাম", "গ্রামের", "গ্রা", "gm", "gram", "grams",
        "লিটার", "লিটারের", "লিটারটা", "লিটারটি", "লি", "liter", "liters", "ltr",
        "হালি", "হালির", "ডজন", "ডজনের", "dozen",
        "পিস", "পিসেস", "piece", "pieces", "pcs",
        "বস্তা", "বস্তার", "প্যাকেট", "প্যাকেটের", "packet", "pack", "বক্স", "box",
        "গজ", "মিটার", "meter", "ফুট", "feet",
        "টা", "টি", "টে", "খানা", "খানি"
    )

    private val decimalWords = setOf("দশমিক", "দসমিক", "পয়েন্ট", "পয়েন্ট", "point")
    private val paisaWords = setOf(
        "পয়সা", "পয়সা", "পয়সার", "পয়সায়", "পইসা", "paisa", "poisha", "poisa"
    )

    private val currencyWords = setOf(
        "টাকা", "টেকা", "টাকার", "টাকায়", "টাকায়", "টাকাতে", "টাকাটা",
        "taka", "takas", "tk", "টাক", "টাকাগুলো",
        "দাম", "দামে", "মূল্য", "মুল্য", "price"
    )

    private val fillerWords = setOf(
        "এর", "হলো", "হচ্ছে", "করে", "দিলাম", "কিনলাম", "কিনেছি", "হল", "হয়েছে", "হয়েছে"
    )

    private val onesForHundredMerge = setOf(
        "এক", "দুই", "তিন", "চার", "পাঁচ", "পাচ", "ছয়", "ছয়", "সাত", "আট",
        "নয়", "নয়", "নই", "দেড়", "দেড়", "আড়াই", "আড়াই"
    )

    private enum class TokenType { TEXT, NUMBER, UNIT, CURRENCY }

    private data class Token(
        val index: Int,
        val rawText: String,
        val text: String,
        val type: TokenType,
        var isQuantityNumber: Boolean = false
    )

    fun parse(rawText: String?): ParseResult {
        if (rawText.isNullOrBlank()) {
            return ParseResult.Failure("Empty input text", rawText ?: "")
        }

        val rawTokens = normalizeAndTokenize(rawText)
        if (rawTokens.isEmpty()) return ParseResult.Failure("No words found", rawText)

        val tokens = rawTokens.mapIndexed { idx, t ->
            val lower = t.lowercase()
            val type = when {
                currencyWords.contains(lower) -> TokenType.CURRENCY
                quantityUnits.contains(lower) -> TokenType.UNIT
                isNumericToken(lower) -> TokenType.NUMBER
                else -> TokenType.TEXT
            }
            Token(index = idx, rawText = t, text = lower, type = type)
        }

        for (i in tokens.indices) {
            if (tokens[i].type == TokenType.UNIT) {
                var k = i - 1
                while (k >= 0 && tokens[k].type == TokenType.NUMBER) {
                    tokens[k].isQuantityNumber = true
                    k--
                }
            }
        }

        val currencyIndices = tokens.filter { it.type == TokenType.CURRENCY }.map { it.index }
        val currencyIndex = currencyIndices.lastOrNull() ?: -1
        val hasPrecedingUnit = tokens.any { it.type == TokenType.UNIT }

        val spans = mutableListOf<IntRange>()
        var spanStart = -1
        for (i in tokens.indices) {
            val eligible = tokens[i].type == TokenType.NUMBER && !tokens[i].isQuantityNumber
            if (eligible) {
                if (spanStart < 0) spanStart = i
            } else if (spanStart >= 0) {
                spans.add(spanStart until i)
                spanStart = -1
            }
        }
        if (spanStart >= 0) spans.add(spanStart until tokens.size)

        var bestNumber: Double? = null
        var bestStartIdx = -1
        var bestEndIdx = -1
        var bestScore = Long.MIN_VALUE

        for (span in spans) {
            for (start in span.first..span.last) {
                val slice = tokens.subList(start, span.last + 1)
                if (slice.any { it.isQuantityNumber }) continue
                val value = evaluateExpressionSegment(slice.map { it.text }) ?: continue
                if (value <= 0.0 || value >= 1e10) continue
                val score = scoreCandidate(
                    i = start,
                    j = span.last,
                    currencyIndex = currencyIndex,
                    spanLength = span.last - start,
                    usedImpliedScaleOnly = isImpliedScaleOnly(slice.map { it.text })
                )
                if (bestNumber == null || score > bestScore ||
                    (score == bestScore && (span.last - start) > (bestEndIdx - bestStartIdx))
                ) {
                    bestNumber = value
                    bestStartIdx = start
                    bestEndIdx = span.last
                    bestScore = score
                }
            }
        }

        val suggestedName = cleanItemName(
            tokens.filter { it.type == TokenType.TEXT || it.type == TokenType.UNIT || it.isQuantityNumber }
                .joinToString(" ") { it.rawText }
        ).ifBlank { cleanItemName(rawText) }

        if (bestNumber == null || bestScore < 0L) {
            return ParseResult.Failure("কোন টাকা/দাম পাওয়া যায়নি", rawText, suggestedName)
        }

        if (!isReliablePrice(bestNumber, currencyIndex != -1, hasPrecedingUnit, bestStartIdx, bestEndIdx, tokens)) {
            return ParseResult.Failure("কোন টাকা/দাম পাওয়া যায়নি", rawText, suggestedName)
        }

        var finalValue = bestNumber
        var finalEndIdx = bestEndIdx
        val consumedExtra = mutableSetOf<Int>()

        if (currencyIndex != -1 && currencyIndex + 1 < tokens.size) {
            val paisaIdx = (currencyIndex + 1 until tokens.size).firstOrNull { paisaWords.contains(tokens[it].text) }
            if (paisaIdx != null) {
                val paisaNumberTokens = tokens.subList(currencyIndex + 1, paisaIdx).map { it.text }
                if (paisaNumberTokens.isNotEmpty()) {
                    val paisaNumber = evaluateExpressionSegment(paisaNumberTokens)
                    if (paisaNumber != null && paisaNumber >= 0.0 && paisaNumber < 100.0) {
                        finalValue += paisaNumber / 100.0
                        finalEndIdx = paisaIdx
                        for (k in currencyIndex + 1..paisaIdx) consumedExtra.add(k)
                    }
                }
            }
        }

        val priceAndCurrencyIndices = mutableSetOf<Int>()
        for (k in bestStartIdx..finalEndIdx) priceAndCurrencyIndices.add(k)
        priceAndCurrencyIndices.addAll(consumedExtra)
        if (currencyIndex != -1) priceAndCurrencyIndices.add(currencyIndex)
        currencyIndices.forEach { priceAndCurrencyIndices.add(it) }

        val nameTokens = tokens.filterIndexed { idx, token ->
            !priceAndCurrencyIndices.contains(idx) && !fillerWords.contains(token.text)
        }
        val cleanName = cleanItemName(nameTokens.joinToString(" ") { it.rawText })

        return ParseResult.Success(
            name = cleanName,
            taka = finalValue,
            rawText = rawText
        )
    }

    fun looksLikeItemWithoutPrice(rawText: String?): Boolean {
        val result = parse(rawText)
        if (result is ParseResult.Success) return false
        val tokens = normalizeAndTokenize(rawText ?: "")
        if (tokens.isEmpty()) return false
        return tokens.any { quantityUnits.contains(it.lowercase()) } ||
            tokens.any { it.any { ch -> ch.isLetter() } }
    }

    private fun isReliablePrice(
        value: Double,
        hasCurrency: Boolean,
        hasUnit: Boolean,
        start: Int,
        end: Int,
        tokens: List<Token>
    ): Boolean {
        if (hasCurrency) return true
        val words = tokens.subList(start, end + 1).map { it.text }
        if (words.any { scales.containsKey(it) || compoundHundreds.containsKey(it) }) return true
        if (hasUnit && start > 0 && tokens.take(start).any { it.type == TokenType.UNIT }) return true
        if (value >= 10.0) return true
        return tokens.none { it.type == TokenType.TEXT || it.type == TokenType.UNIT }
    }

    private fun isNumericToken(token: String): Boolean {
        return token.toDoubleOrNull() != null ||
            compoundHundreds.containsKey(token) ||
            numberWords.containsKey(token) ||
            scales.containsKey(token) ||
            decimalWords.contains(token) ||
            paisaWords.contains(token)
    }

    private fun isImpliedScaleOnly(words: List<String>): Boolean {
        if (words.isEmpty()) return false
        val hasExplicitNumber = words.any { word ->
            word.toDoubleOrNull() != null || numberWords.containsKey(word) || compoundHundreds.containsKey(word)
        }
        return !hasExplicitNumber && words.any { scales.containsKey(it) }
    }

    private fun scoreCandidate(
        i: Int,
        j: Int,
        currencyIndex: Int,
        spanLength: Int,
        usedImpliedScaleOnly: Boolean
    ): Long {
        if (usedImpliedScaleOnly && currencyIndex == -1) {
            return -1L
        }
        val anchor: Long = when {
            currencyIndex == -1 -> 0L
            j == currencyIndex - 1 -> 10_000L
            j < currencyIndex -> 5_000L - (currencyIndex - 1 - j) * 10L
            else -> 1_000L - (j - currencyIndex) * 10L
        }
        return anchor * 1_000_000L + j * 1_000L + spanLength + i
    }

    private fun evaluateExpressionSegment(words: List<String>): Double? {
        if (words.isEmpty()) return null

        var grandTotal = 0.0
        var currentSubTotal = 0.0
        var currentSegment = 0.0
        var lastScale = Double.MAX_VALUE
        var expressionIsValid = false
        var awaitingHundredRemainder = false

        var idx = 0
        while (idx < words.size) {
            val token = words[idx].lowercase()

            if (decimalWords.contains(token)) {
                val (fraction, consumed) = parseDecimalFraction(words, idx + 1) ?: return null
                currentSegment += fraction
                awaitingHundredRemainder = false
                expressionIsValid = true
                idx += 1 + consumed
                continue
            }

            if (paisaWords.contains(token)) {
                val base = currentSubTotal + currentSegment
                if (base <= 0.0) return null
                currentSubTotal = 0.0
                currentSegment = base / 100.0
                awaitingHundredRemainder = false
                expressionIsValid = true
                idx++
                continue
            }

            val primitiveDigit = token.toDoubleOrNull()
            val compound = compoundHundreds[token]
            val numVal = numberWords[token]
            val factor = scales[token]

            when {
                primitiveDigit != null -> {
                    if (currentSegment != 0.0 && !awaitingHundredRemainder) return null
                    if (awaitingHundredRemainder && (primitiveDigit < 0.0 || primitiveDigit >= 100.0)) return null
                    currentSegment += primitiveDigit
                    awaitingHundredRemainder = false
                    expressionIsValid = true
                    idx++
                }

                compound != null -> {
                    if (currentSegment != 0.0 && !awaitingHundredRemainder) return null
                    currentSegment += compound
                    awaitingHundredRemainder = true
                    expressionIsValid = true
                    idx++
                }

                numVal != null -> {
                    if (currentSegment != 0.0 && !awaitingHundredRemainder) return null
                    if (awaitingHundredRemainder && (numVal < 0.0 || numVal >= 100.0)) return null
                    currentSegment += numVal
                    awaitingHundredRemainder = false
                    expressionIsValid = true
                    idx++
                }

                factor != null -> {
                    if (factor == 100.0) {
                        if (lastScale <= 100.0) return null
                        if (currentSegment == 0.0 && currentSubTotal == 0.0) currentSegment = 1.0
                        currentSubTotal += currentSegment * factor
                        currentSegment = 0.0
                        lastScale = factor
                        awaitingHundredRemainder = true
                    } else {
                        if (factor >= lastScale) return null
                        var base = currentSubTotal + currentSegment
                        if (base == 0.0) base = 1.0
                        grandTotal += base * factor
                        currentSubTotal = 0.0
                        currentSegment = 0.0
                        lastScale = factor
                        awaitingHundredRemainder = false
                    }
                    expressionIsValid = true
                    idx++
                }

                else -> return null
            }
        }

        val parsedValue = grandTotal + currentSubTotal + currentSegment
        return if (expressionIsValid && parsedValue > 0.0 && parsedValue < 1e10) parsedValue else null
    }

    private fun parseDecimalFraction(words: List<String>, from: Int): Pair<Double, Int>? {
        if (from >= words.size) return null
        val sb = StringBuilder()
        var consumed = 0
        var k = from
        while (k < words.size && sb.length < 4) {
            val t = words[k].lowercase()
            val asDouble: Double? = t.toDoubleOrNull()
                ?: compoundHundreds[t]
                ?: numberWords[t]
            if (asDouble == null) break
            if (asDouble < 0.0 || asDouble >= 100.0) break
            val intVal = asDouble.toInt()
            if (asDouble != intVal.toDouble()) break
            if (intVal in 0..9) {
                sb.append(intVal.toString())
            } else {
                sb.append(intVal.toString().padStart(2, '0'))
            }
            consumed++
            k++
            if (intVal >= 10 || consumed >= 2) break
        }
        if (consumed == 0 || sb.isEmpty()) return null
        val divisor = Math.pow(10.0, sb.length.toDouble())
        return Pair(sb.toString().toDouble() / divisor, consumed)
    }

    private fun normalizeAndTokenize(text: String): List<String> {
        var s = Normalizer.normalize(text, Normalizer.Form.NFKC)
        s = s.replace(Regex("[ ⁣‌‍﻿⁠]"), " ")
        s = s.replace("৳", " টাকা ")
        val sb = StringBuilder(s.length)
        for (ch in s) sb.append(banglaToEnglishDigits[ch] ?: ch)
        s = sb.toString()
        s = s.replace(",", "").replace("，", "").replace("٬", "")
        s = s.replace(Regex("(?<!\\d)\\.|\\.(?!\\d)"), " ")
        s = s.replace(Regex("[।॥!?:;()\\[\\]{}'\"“”‘’ʼ′`´~@#\$%^&*+=|/\\\\<>…—–\\-]"), " ")
        s = s.replace(Regex("(\\d)(\\p{L})"), "$1 $2")
        s = s.replace(Regex("(\\p{L})(\\d)"), "$1 $2")
        s = s.lowercase().replace(Regex("\\s+"), " ").trim()
        if (s.isEmpty()) return emptyList()

        val rough = s.split(" ").map { it.trim() }.filter { it.isNotEmpty() }
        val split = rough.flatMap { splitGluedToken(it) }.filter { it.isNotEmpty() && !fillerWords.contains(it) }
        return mergeSplitHundreds(split)
    }

    private fun splitGluedToken(token: String): List<String> {
        if (token.toDoubleOrNull() != null ||
            compoundHundreds.containsKey(token) ||
            numberWords.containsKey(token) ||
            scales.containsKey(token) ||
            quantityUnits.contains(token) ||
            currencyWords.contains(token) ||
            decimalWords.contains(token)
        ) {
            return listOf(token)
        }

        val scaleKeys = scales.keys.sortedByDescending { it.length }
        for (scale in scaleKeys) {
            if (token.endsWith(scale) && token.length > scale.length) {
                val prefix = token.removeSuffix(scale)
                if (prefix.toDoubleOrNull() != null ||
                    numberWords.containsKey(prefix) ||
                    compoundHundreds.containsKey(prefix)
                ) {
                    return listOf(prefix, scale)
                }
            }
        }

        val suffixes = (quantityUnits + currencyWords).sortedByDescending { it.length }
        for (suffix in suffixes) {
            if (token.endsWith(suffix) && token.length > suffix.length) {
                val prefix = token.removeSuffix(suffix)
                if (prefix.toDoubleOrNull() != null ||
                    numberWords.containsKey(prefix) ||
                    compoundHundreds.containsKey(prefix)
                ) {
                    return listOf(prefix, suffix)
                }
            }
        }

        val compounds = compoundHundreds.keys.sortedByDescending { it.length }
        for (compound in compounds) {
            if (token.startsWith(compound) && token.length > compound.length) {
                val suffix = token.removePrefix(compound)
                if (numberWords.containsKey(suffix) || suffix.toDoubleOrNull() != null) {
                    return listOf(compound, suffix)
                }
            }
        }

        return listOf(token)
    }

    private fun mergeSplitHundreds(tokens: List<String>): List<String> {
        val out = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val current = tokens[i]
            val next = tokens.getOrNull(i + 1)
            if (next != null && onesForHundredMerge.contains(current) && hundredJoiners.contains(next)) {
                val glued = current + next
                when {
                    compoundHundreds.containsKey(glued) -> out.add(glued)
                    else -> {
                        out.add(current)
                        out.add(next)
                    }
                }
                i += 2
            } else {
                out.add(current)
                i++
            }
        }
        return out
    }

    private fun cleanItemName(text: String): String {
        return text.replace(Regex("""[^\p{L}\p{M}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
