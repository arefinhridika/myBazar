package com.example.mybazar.voice

import java.text.Normalizer

sealed class ParseResult {
    data class Success(val name: String, val taka: Double, val rawText: String) : ParseResult()
    data class Failure(val reason: String, val rawText: String, val suggestedName: String = "") : ParseResult()
}

object BanglaPriceParser {

    private val banglaToEnglishDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    private val quantityUnits = setOf(
        "কেজি", "কেজির", "কেজিটা", "কেজিটি", "কিলো", "কিলোগ্রাম", "kg", "kgs", "kilo",
        "গ্রাম", "গ্রামের", "গ্রা", "gm", "gram", "grams",
        "লিটার", "লিটারের", "লিটারটা", "লিটারটি", "লি", "liter", "liters", "ltr",
        "হালি", "হালির", "ডজন", "ডজনের", "dozen", "পিস", "পিসেস", "piece", "pcs",
        "বস্তা", "বস্তার", "প্যাকেট", "প্যাকেটের", "packet", "pack", "বক্স", "box", "গজ", "মিটার", "ফুট"
    )

    private val currencyWords = setOf("টাকা", "টেকা", "টাকার", "টাকায়", "টাকায়", "taka", "takas", "tk", "৳")

    fun parse(rawText: String?): ParseResult {
        if (rawText.isNullOrBlank()) return ParseResult.Failure("Empty input", rawText ?: "")

        val tokens = normalizeAndTokenize(rawText)
        if (tokens.isEmpty()) return ParseResult.Failure("No words found", rawText)

        // Find numbers that are quantities (immediately preceding a unit e.g. "5 kg")
        val isQuantityNumber = BooleanArray(tokens.size)
        for (i in tokens.indices) {
            if (quantityUnits.contains(tokens[i].lowercase()) && i > 0 && tokens[i - 1].toDoubleOrNull() != null) {
                isQuantityNumber[i - 1] = true
            }
        }

        // Find price candidate: last numeric token that is not a quantity and not currency word
        var priceIdx = -1
        var priceValue = 0.0
        for (i in tokens.lastIndex downTo 0) {
            val num = tokens[i].toDoubleOrNull()
            if (num != null && num > 0.0 && !isQuantityNumber[i]) {
                priceIdx = i
                priceValue = num
                break
            }
        }

        // Reconstruct Item Name excluding the price token and currency token
        val nameTokens = tokens.filterIndexed { idx, t ->
            idx != priceIdx && !currencyWords.contains(t.lowercase())
        }

        val cleanName = nameTokens.joinToString(" ")
            .replace(Regex("""[^\p{L}\p{M}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        return ParseResult.Success(
            name = cleanName,
            taka = priceValue,
            rawText = rawText
        )
    }

    private fun normalizeAndTokenize(text: String): List<String> {
        var s = Normalizer.normalize(text, Normalizer.Form.NFKC)
        s = s.replace("৳", " টাকা ")
        val sb = StringBuilder(s.length)
        for (ch in s) sb.append(banglaToEnglishDigits[ch] ?: ch)
        s = sb.toString().replace(",", "").replace("，", "")
        s = s.replace(Regex("""(?<=\d)(?=\p{L})"""), " ").replace(Regex("""(?<=\p{L})(?=\d)"""), " ")
        s = s.replace(Regex("[।॥!?:;()\\[\\]{}'\"“”‘’ʼ′`´~@#\$%^&*+=|/\\\\<>…—–\\-]"), " ")
        return s.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
    }
}
