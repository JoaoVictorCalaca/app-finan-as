package com.financaspessoais.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Cores próprias do app que o Material não tem: receita, despesa e o cartão de saldo. */
@Immutable
data class FinanceColors(
    val income: Color,
    val expense: Color,
    val incomeBar: Color,
    val expenseBar: Color,
    val heroBackground: Color,
    val heroContent: Color,
    val heroMuted: Color,
    val heroIncome: Color,
    val heroExpense: Color,
    val heroIncomeBar: Color,
    val heroExpenseBar: Color,
)

private val LightFinance = FinanceColors(
    income = Color(0xFF17694C),
    expense = Color(0xFFB4481A),
    incomeBar = Color(0xFF17694C),
    expenseBar = Color(0xFFE58A4E),
    heroBackground = Color(0xFF16211C),
    heroContent = Color.White,
    heroMuted = Color(0xFFB8C4BE),
    heroIncome = Color(0xFF7DDBAF),
    heroExpense = Color(0xFFF6B486),
    heroIncomeBar = Color(0xFF4FC08D),
    heroExpenseBar = Color(0xFFF29A5E),
)

private val DarkFinance = LightFinance.copy(
    income = Color(0xFF5BCB98),
    expense = Color(0xFFF29A64),
    incomeBar = Color(0xFF5BCB98),
    expenseBar = Color(0xFFC9622B),
    heroBackground = Color(0xFF24332D),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF17694C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE1F1E9),
    onPrimaryContainer = Color(0xFF0F4D37),
    secondary = Color(0xFF1F4E79),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EEF8),
    onSecondaryContainer = Color(0xFF1F4E79),
    background = Color(0xFFF4F5F2),
    onBackground = Color(0xFF16211C),
    surface = Color(0xFFF4F5F2),
    onSurface = Color(0xFF16211C),
    surfaceVariant = Color(0xFFE7EAE5),
    onSurfaceVariant = Color(0xFF4E5953),
    outline = Color(0xFFB9C0BA),
    outlineVariant = Color(0xFFE4E7E2),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF1F3EF),
    surfaceContainerHigh = Color(0xFFE7EAE5),
    surfaceContainerHighest = Color(0xFFDFE3DD),
    error = Color(0xFFB3261E),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF5BCB98),
    onPrimary = Color(0xFF0F1613),
    primaryContainer = Color(0xFF1B3A2D),
    onPrimaryContainer = Color(0xFF8FE0BC),
    secondary = Color(0xFF8DB8E0),
    onSecondary = Color(0xFF0F1613),
    secondaryContainer = Color(0xFF1E3347),
    onSecondaryContainer = Color(0xFF8DB8E0),
    background = Color(0xFF0F1613),
    onBackground = Color(0xFFE8EDEA),
    surface = Color(0xFF0F1613),
    onSurface = Color(0xFFE8EDEA),
    surfaceVariant = Color(0xFF24302B),
    onSurfaceVariant = Color(0xFFA9B5AF),
    outline = Color(0xFF4A5751),
    outlineVariant = Color(0xFF2A3631),
    surfaceContainerLowest = Color(0xFF1A2420),
    surfaceContainerLow = Color(0xFF1A2420),
    surfaceContainer = Color(0xFF24302B),
    surfaceContainerHigh = Color(0xFF2A3631),
    surfaceContainerHighest = Color(0xFF33413A),
    error = Color(0xFFF2B8B5),
)

private val AppTypography = Typography().run {
    copy(
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 24.sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    )
}

val LocalFinanceColors = staticCompositionLocalOf { LightFinance }

@Composable
fun FinancasTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFinanceColors provides if (dark) DarkFinance else LightFinance) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = AppTypography,
            content = content,
        )
    }
}

object FinanceTheme {
    val colors: FinanceColors
        @Composable get() = LocalFinanceColors.current
}
