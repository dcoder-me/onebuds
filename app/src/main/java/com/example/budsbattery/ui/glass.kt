package com.example.budsbattery.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

// Measured on the system apps at 420 dpi: 24dp card corners, 46dp round buttons, 56dp list rows
val OS_CARD_CORNER = 24.dp
val OS_CARD_SHAPE = RoundedCornerShape(OS_CARD_CORNER)
private val CIRCLE_BUTTON = 46.dp
private val CIRCLE_ICON = 22.dp
private val ROW_MIN_HEIGHT = 56.dp
private val ROW_PADDING_H = 16.dp
private val ROW_PADDING_V = 12.dp
private val ROW_GAP = 12.dp
private val LEADING_SIZE = 24.dp
private val EDGE = 1.dp
// Measured on Control Center tiles and the Clock tab bar: top rim about +21 levels, sides ~0, and light rising
// ~13dp from the bottom edge (about +36 at the edge). Solid list cards in Settings and Clock have none of it.
private const val EDGE_SIDE_START = 0.25f
private const val EDGE_MIDDLE = 0.5f
private const val EDGE_SIDE_END = 0.75f
private val BOTTOM_GLOW = 13.dp
private val GLASS_BLUR = 28.dp
private val SECTION_LABEL_PAD = 16.dp

/**
 * Frosted glass: the content behind is blurred and tinted, with a hairline edge that catches light.
 *
 * @description Without a haze state there is nothing to blur, so it falls back to the see-through fill alone.
 * @param shape - outline of the glass
 * @param hazeState - state of the blurred backdrop, or null for the plain fill
 * @returns a modifier that draws the glass
 */
@Composable
fun Modifier.glass(shape: Shape, hazeState: HazeState? = null): Modifier {
    val palette = LocalOsPalette.current
    val blurred = hazeState?.let {
        Modifier.hazeEffect(it, HazeStyle(backgroundColor = palette.background, tint = HazeTint(palette.scrim), blurRadius = GLASS_BLUR))
    } ?: Modifier.background(palette.glass)
    return this
        .clip(shape)
        .then(blurred)
        .contourGlow(shape)
}

/**
 * Colour stops of the ColorOS contour glow, top to bottom.
 *
 * @param palette - light or dark colours
 * @returns gradient stops: bright at the top, faint down the sides, brightest at the bottom
 */
fun contourStops(palette: OsPalette): List<Pair<Float, Color>> = listOf(
    0f to palette.edgeTop,
    EDGE_SIDE_START to palette.edgeSide,
    EDGE_MIDDLE to palette.edgeSide,
    EDGE_SIDE_END to palette.edgeSide,
    1f to palette.edgeBottom,
)

/**
 * The soft light inside a card's bottom edge, edge first.
 *
 * @param palette - light or dark colours
 * @returns the colour at the bottom edge and the clear colour it fades to upward
 */
fun bottomGlowColors(palette: OsPalette): Pair<Color, Color> = palette.glowBottom to Color.Transparent

/**
 * The light round ColorOS 16/17 floating glass (Control Center tiles, tab bars, round buttons, pop-ups): a rim lit
 * on the top and bottom edges, faint down the sides, and a soft glow rising from the bottom edge.
 * Not for solid list cards: ColorOS draws those flat. Place it after the fill so the glow sits under the content.
 *
 * @param shape - outline to trace
 * @returns a modifier that draws the rim and the glow
 */
@Composable
fun Modifier.contourGlow(shape: Shape): Modifier {
    val palette = LocalOsPalette.current
    val (edgeGlow, clear) = bottomGlowColors(palette)
    return this
        .drawBehind {
            val height = BOTTOM_GLOW.toPx().coerceAtMost(size.height)
            // Clipped to the outline, so the glow follows the rounded bottom corners
            clipPath(Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawBehind)) }) {
                drawRect(
                    brush = Brush.verticalGradient(listOf(clear, edgeGlow), startY = size.height - height, endY = size.height),
                    topLeft = Offset(0f, size.height - height),
                    size = Size(size.width, height),
                )
            }
        }
        .border(EDGE, Brush.verticalGradient(*contourStops(palette).toTypedArray()), shape)
}

/**
 * Round glass button, like the search and menu buttons at the top of the system apps.
 *
 * @param icon - drawable resource
 * @param description - what the button does, for screen readers
 * @param hazeState - backdrop to blur, or null for the plain fill
 * @param iconModifier - extra modifier for the icon, such as a rotation
 * @param onClick - called on tap
 */
@Composable
fun GlassCircleButton(icon: Int, description: String, hazeState: HazeState?, iconModifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(CIRCLE_BUTTON)
            .jelly(pressScale = KEY_PRESS_SCALE)
            .glass(CircleShape, hazeState)
            .touchGlow(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Icon(painterResource(icon), contentDescription = description, tint = LocalOsPalette.current.label, modifier = iconModifier.size(CIRCLE_ICON))
    }
}

/**
 * Small grey label above a group card, like "Paired devices" in Bluetooth settings.
 *
 * @param text - label
 */
@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        color = LocalOsPalette.current.secondary,
        modifier = Modifier.padding(start = SECTION_LABEL_PAD, top = 8.dp, bottom = 2.dp),
    )
}

/**
 * Rounded card that groups rows, like the system settings cards.
 *
 * @param modifier - layout modifier
 * @param content - rows or any content
 */
@Composable
fun GroupCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            // Any height change left (a second headset, a longer line) glides instead of jumping
            .animateContentSize()
            .clip(OS_CARD_SHAPE)
            .background(LocalOsPalette.current.card),
        content = content,
    )
}

/**
 * One list row: optional icon, a title with an optional second line, and an optional trailing part.
 *
 * @param title - main text
 * @param body - second line, or null
 * @param leading - icon on the left, or null
 * @param onClick - called on tap, or null for a row that does nothing
 * @param trailing - switch, value or chevron on the right
 */
@Composable
fun GroupRow(
    title: String,
    body: String? = null,
    leading: Int? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val palette = LocalOsPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ROW_GAP),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_MIN_HEIGHT)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = ROW_PADDING_H, vertical = ROW_PADDING_V),
    ) {
        leading?.let { Icon(painterResource(it), contentDescription = null, tint = palette.label, modifier = Modifier.size(LEADING_SIZE)) }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = palette.label)
            body?.let { Text(it, fontSize = 13.sp, color = palette.secondary) }
        }
        trailing()
    }
}

/** Hairline between rows of one card, inset like the system lists. */
@Composable
fun RowDivider() {
    HorizontalDivider(thickness = EDGE, color = LocalOsPalette.current.divider, modifier = Modifier.padding(horizontal = ROW_PADDING_H))
}

/**
 * ColorOS switch: blue track with a white knob when on, a faint glass track when off, no outline.
 *
 * @param checked - on or off
 * @param onCheckedChange - called with the new value
 */
@Composable
fun OsSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalOsPalette.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = palette.accent,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = palette.divider,
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

/** Chevron at the end of a row that opens another page. */
@Composable
fun RowChevron() {
    Icon(
        painterResource(com.example.budsbattery.R.drawable.ic_chevron),
        contentDescription = null,
        tint = LocalOsPalette.current.secondary,
        modifier = Modifier.size(18.dp),
    )
}
