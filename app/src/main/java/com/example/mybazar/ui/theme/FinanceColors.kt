package com.example.mybazar.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class FinanceColors(
    val income: Color,
    val incomeContainer: Color,
    val onIncomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val onExpenseContainer: Color
)

val LightFinanceColors = FinanceColors(
    income = Color(0xFF2E7D32),
    incomeContainer = Color(0xFFE8F5E9),
    onIncomeContainer = Color(0xFF1B5E20),
    expense = Color(0xFFC62828),
    expenseContainer = Color(0xFFFFEBEE),
    onExpenseContainer = Color(0xFF8C1D1D)
)

val DarkFinanceColors = FinanceColors(
    income = Color(0xFF81C784),
    incomeContainer = Color(0xFF1B5E20),
    onIncomeContainer = Color(0xFFE8F5E9),
    expense = Color(0xFFFF8A80),
    expenseContainer = Color(0xFF5C0000),
    onExpenseContainer = Color(0xFFFFCDD2)
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

object FinanceTheme {
    val colors: FinanceColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFinanceColors.current
}
