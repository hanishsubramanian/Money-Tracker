package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RupeeLedgerDarkColorScheme = darkColorScheme(
    primary = AccentGold,
    onPrimary = OnAccentGold,
    primaryContainer = AccentGoldContainer,
    onPrimaryContainer = AccentGold,
    secondary = SavingsBlue,
    onSecondary = BgDark,
    secondaryContainer = SavingsBlueBg,
    onSecondaryContainer = SavingsBlue,
    tertiary = TransferPurple,
    onTertiary = BgDark,
    tertiaryContainer = TransferPurpleBg,
    onTertiaryContainer = TransferPurple,
    background = BgDark,
    onBackground = TextPrimary,
    surface = BgDark,
    onSurface = TextPrimary,
    surfaceVariant = CardSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = BgDark,
    surfaceContainerLow = BgElevated,
    surfaceContainer = CardSurface,
    surfaceContainerHigh = CardSurfaceHigh,
    surfaceContainerHighest = SubtleBorder,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder.copy(alpha = 0.6f),
    error = ExpenseRed,
    onError = TextPrimary,
    errorContainer = ExpenseRedBg,
    onErrorContainer = ExpenseRed
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun RupeeLedgerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RupeeLedgerDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
