package com.devzakaria.dharerhisab.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Clean emerald palette: green brand, white surfaces on a light grey ground, soft mint tints for
// highlights. Text and button greens are dark enough for 4.5:1 contrast on white.

private val Green = Color(0xFF0B7D5A)
private val GreenDeep = Color(0xFF05513A)
private val Mint = Color(0xFFDDF3EA)
private val MintSoft = Color(0xFFEEF8F3)
private val Ink = Color(0xFF1D2A25)
private val InkSecondary = Color(0xFF5B6762)
private val Ground = Color(0xFFF2F4F3)
private val Hairline = Color(0xFFE6EAE8)
private val Late = Color(0xFFC62828)

internal val LightColors = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = GreenDeep,
    inversePrimary = Color(0xFF6FD8AE),
    secondary = InkSecondary,
    onSecondary = Color.White,
    secondaryContainer = MintSoft,
    onSecondaryContainer = GreenDeep,
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF1DC),
    onTertiaryContainer = Color(0xFF6B3002),
    error = Late,
    onError = Color.White,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF8A1C1C),
    background = Ground,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF4F6F5),
    onSurfaceVariant = InkSecondary,
    surfaceTint = Color.Transparent,
    inverseSurface = Color(0xFF26332E),
    inverseOnSurface = Color(0xFFEFF3F1),
    // Input borders keep at least 3:1 contrast against white.
    outline = Color(0xFF7E8984),
    outlineVariant = Hairline,
    scrim = Color.Black,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFDDE2DF),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF4F6F5),
    surfaceContainerHighest = Color(0xFFEBEFED),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFF6FD8AE),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF14513F),
    onPrimaryContainer = Color(0xFFC6F2DF),
    inversePrimary = Green,
    secondary = Color(0xFFB2BFB9),
    onSecondary = Color(0xFF1E2925),
    secondaryContainer = Color(0xFF1C2D27),
    onSecondaryContainer = Color(0xFFC6F2DF),
    tertiary = Color(0xFFFFB870),
    onTertiary = Color(0xFF4A2300),
    tertiaryContainer = Color(0xFF3B2614),
    onTertiaryContainer = Color(0xFFFFDCBC),
    error = Color(0xFFFF9C94),
    onError = Color(0xFF5E0D0D),
    errorContainer = Color(0xFF3E1717),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E1412),
    onBackground = Color(0xFFE3EAE6),
    surface = Color(0xFF17201C),
    onSurface = Color(0xFFE3EAE6),
    surfaceVariant = Color(0xFF212C27),
    onSurfaceVariant = Color(0xFFAAB6B0),
    surfaceTint = Color.Transparent,
    inverseSurface = Color(0xFFE3EAE6),
    inverseOnSurface = Color(0xFF1E2925),
    outline = Color(0xFF7E8A84),
    outlineVariant = Color(0xFF2A3631),
    scrim = Color.Black,
    surfaceBright = Color(0xFF2A3530),
    surfaceDim = Color(0xFF0E1412),
    surfaceContainerLowest = Color(0xFF17201C),
    surfaceContainerLow = Color(0xFF17201C),
    surfaceContainer = Color(0xFF17201C),
    surfaceContainerHigh = Color(0xFF212C27),
    surfaceContainerHighest = Color(0xFF2B3732),
)

/**
 * Colours with a fixed meaning. Always pair them with an icon and words:
 * colour alone must never be the only signal (accessibility).
 */
@Immutable
data class MoneyColors(
    /** Text of amounts to receive. */
    val receive: Color,
    /** Filled part of the receive progress bar. */
    val receiveBar: Color,
    val receiveTrack: Color,
    /** Background of receive icons and avatars. */
    val receiveContainer: Color,
    val onReceiveContainer: Color,
    val pay: Color,
    val payBar: Color,
    val payTrack: Color,
    val payContainer: Color,
    val onPayContainer: Color,
    /** "2 days late". */
    val late: Color,
)

internal val LightMoneyColors = MoneyColors(
    receive = Green,
    receiveBar = Color(0xFF12956A),
    receiveTrack = Color(0xFFDDEFE7),
    receiveContainer = Mint,
    onReceiveContainer = GreenDeep,
    pay = Color(0xFFB45309),
    payBar = Color(0xFFF29A2E),
    payTrack = Color(0xFFFCEBD5),
    payContainer = Color(0xFFFFF1DC),
    onPayContainer = Color(0xFF8A3F06),
    late = Late,
)

internal val DarkMoneyColors = MoneyColors(
    receive = Color(0xFF6FD8AE),
    receiveBar = Color(0xFF3DBE8C),
    receiveTrack = Color(0xFF1D3A2F),
    receiveContainer = Color(0xFF14513F),
    onReceiveContainer = Color(0xFFC6F2DF),
    pay = Color(0xFFFFB870),
    payBar = Color(0xFFF29A2E),
    payTrack = Color(0xFF45301B),
    payContainer = Color(0xFF3B2614),
    onPayContainer = Color(0xFFFFDCBC),
    late = Color(0xFFFF9C94),
)

/** The soft mint hero on Home. */
@Immutable
data class HeaderColors(
    val top: Color,
    val bottom: Color,
    val content: Color,
    val subtle: Color,
    /** Track of the language switch. */
    val track: Color,
)

internal val LightHeaderColors = HeaderColors(Color(0xFFDDF1E7), Color(0xFFF6FBF8), Ink, InkSecondary, Color(0xFFEAF1EE))
internal val DarkHeaderColors = HeaderColors(Color(0xFF173A2E), Color(0xFF0E1412), Color(0xFFE3EAE6), Color(0xFFAAB6B0), Color(0xFF1C2D27))
