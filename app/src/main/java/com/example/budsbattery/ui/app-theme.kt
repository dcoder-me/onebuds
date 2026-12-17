package com.example.budsbattery.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.budsbattery.R

/**
 * ColorOS 16 colours, read from the phone's own earbuds app (COUI tokens), so OneBuds sits next to the system apps.
 *
 * @property background - page behind the cards: true black in dark mode
 * @property card - grouped list card
 * @property glass - see-through fill of floating buttons, pills and the noise track
 * @property edgeTop - contour light along a glass top edge, where ColorOS lets light fall from above
 * @property edgeSide - what is left of that light down the sides
 * @property edgeBottom - contour light along the bottom edge, the brightest part of the rim
 * @property glowBottom - soft light rising from the bottom edge into the card
 * @property label - main text
 * @property secondary - second line and section labels
 * @property divider - line between rows in one card
 * @property accent - switches, selected knob, links
 * @property battery - battery rings and charging
 * @property low - low battery and errors
 * @property scrim - tint laid over the blurred backdrop of floating glass
 */
@Immutable
data class OsPalette(
    val background: Color,
    val card: Color,
    val glass: Color,
    val edgeTop: Color,
    val edgeSide: Color,
    val edgeBottom: Color,
    val glowBottom: Color,
    val label: Color,
    val secondary: Color,
    val divider: Color,
    val accent: Color,
    val battery: Color,
    val low: Color,
    val scrim: Color,
)

/** ColorOS dark mode: coui_color_* night values. */
val DARK_PALETTE = OsPalette(
    background = Color(0xFF000000),
    card = Color(0xFF1E1E1E),
    glass = Color(0x1AFFFFFF),
    // Under the native rim (+21 top, +36 bottom on a dark fill): a hint of light, not an outline
    edgeTop = Color(0x16FFFFFF),
    edgeSide = Color(0x04FFFFFF),
    edgeBottom = Color(0x0EFFFFFF),
    glowBottom = Color(0x14FFFFFF),
    label = Color(0xE6FFFFFF),
    secondary = Color(0x8AFFFFFF),
    divider = Color(0x1FFFFFFF),
    accent = Color(0xFF1A8CFF),
    battery = Color(0xFF24B232),
    low = Color(0xFFFF6C61),
    scrim = Color(0x99141414),
)

/** ColorOS light mode: coui_color_* day values. */
val LIGHT_PALETTE = OsPalette(
    background = Color(0xFFF0F1F2),
    card = Color(0xFFFFFFFF),
    glass = Color(0x0F000000),
    edgeTop = Color(0x10000000),
    edgeSide = Color(0x08000000),
    edgeBottom = Color(0x12000000),
    glowBottom = Color(0x05000000),
    label = Color(0xE6000000),
    secondary = Color(0x8A000000),
    divider = Color(0x14000000),
    accent = Color(0xFF0080FF),
    battery = Color(0xFF00BD13),
    low = Color(0xFFEB3B2F),
    scrim = Color(0xB3F5F5F5),
)

/** The palette of the current theme, for the parts Material has no slot for (battery, glass). */
val LocalOsPalette = staticCompositionLocalOf { DARK_PALETTE }

/**
 * ColorOS colours, light or dark with the system. Shared by every screen.
 *
 * @description Material You took its colours from the wallpaper, which never matched the system apps next to it;
 * the fixed COUI palette does. Material components still work: every slot they read maps to a COUI colour.
 * @param content - the screen to theme
 */
@Composable
fun BudsTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val palette = if (dark) DARK_PALETTE else LIGHT_PALETTE
    CompositionLocalProvider(LocalOsPalette provides palette) {
        MaterialTheme(colorScheme = schemeOf(palette, dark), content = content)
    }
}

private fun schemeOf(palette: OsPalette, dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = palette.accent,
    onPrimary = Color.White,
    background = palette.background,
    onBackground = palette.label,
    surface = palette.background,
    onSurface = palette.label,
    onSurfaceVariant = palette.secondary,
    surfaceContainerLow = palette.background,
    surfaceContainer = palette.card,
    surfaceContainerHigh = palette.card,
    surfaceContainerHighest = palette.glass,
    outlineVariant = palette.divider,
    error = palette.low,
)

/**
 * Picks the icon that matches what is reachable: the left or right bud alone, both buds, or the case while a bud sits in it.
 *
 * @param shape - shape from the shared view
 * @returns a drawable resource id
 */
fun shapeIcon(shape: BudsShape): Int = when (shape) {
    BudsShape.LEFT_BUD -> R.drawable.ic_bud_left
    BudsShape.RIGHT_BUD -> R.drawable.ic_bud_right
    BudsShape.TWO_BUDS -> R.drawable.ic_buds
    BudsShape.WITH_CASE -> R.drawable.ic_case
}
