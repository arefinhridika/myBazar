package com.example.mybazar.util

import com.example.mybazar.data.AppLanguage
import com.example.mybazar.data.ShoppingItem
import java.util.Calendar

/**
 * Groups items (already sorted by timestamp DESC) under date headers.
 * Items on the same day share one header, so [MoneyUtils.formatDateHeader]
 * is only invoked once per distinct day instead of once per item.
 */
internal fun groupItemsByDateHeader(
    items: List<ShoppingItem>,
    language: AppLanguage = AppLanguage.BENGALI
): Map<String, List<ShoppingItem>> {
    if (items.isEmpty()) return emptyMap()
    val result = LinkedHashMap<String, MutableList<ShoppingItem>>()
    val cal = Calendar.getInstance()
    var lastDayKey = Int.MIN_VALUE
    var currentHeader: String? = null
    for (item in items) {
        cal.timeInMillis = item.timestamp
        val dayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        if (dayKey != lastDayKey) {
            lastDayKey = dayKey
            currentHeader = MoneyUtils.formatDateHeader(item.timestamp, language)
        }
        result.getOrPut(currentHeader!!) { mutableListOf() }.add(item)
    }
    return result
}
