package com.devzakaria.dharerhisab.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

private val LocalMoneyColors = staticCompositionLocalOf { LightMoneyColors }
private val LocalHeaderColors = staticCompositionLocalOf { LightHeaderColors }

/** Modest corners: 10 dp buttons and fields, 14 dp cards. */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/**
 * App theme. Dynamic (wallpaper) colour is deliberately off so the receive and pay colours
 * always look the same and stay readable.
 */
@Composable
fun DharerHisabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalMoneyColors provides if (darkTheme) DarkMoneyColors else LightMoneyColors,
        LocalHeaderColors provides if (darkTheme) DarkHeaderColors else LightHeaderColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

object DharerHisabTheme {
    val moneyColors: MoneyColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMoneyColors.current

    val headerColors: HeaderColors
        @Composable
        @ReadOnlyComposable
        get() = LocalHeaderColors.current
}
