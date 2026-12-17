package com.example.budsbattery.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.budsbattery.R

// === NOTE: === Measured on the system Messages app: the title shrinks to 77% and rises at 0.7x the scroll speed,
// so the list slides under it rather than pushing it
private const val COLLAPSED_SCALE = 0.77f
private const val TITLE_SPEED = 0.7f

/** Height the list keeps free for the large title, so the title can float above it. */
val LARGE_TITLE_HEIGHT = 44.dp

/**
 * The screen's one title: large under the buttons at the top, then rising and shrinking into the button row as the
 * list scrolls, like the system Messages app. It never fades out and swaps for a second, smaller title.
 *
 * @param scroll - scroll state of the list underneath
 * @param barCenter - distance from the status bar to the middle of the button row
 * @param largeTop - distance from the status bar to the top of the large title
 * @param start - left inset of the title
 * @param size - font size of the large title
 */
@Composable
fun CollapsingTitle(scroll: ScrollState, barCenter: Dp, largeTop: Dp, start: Dp, size: TextUnit) {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val travel = largeTop + LARGE_TITLE_HEIGHT / 2 - barCenter
    val density = LocalDensity.current
    val travelPx = with(density) { travel.toPx() }
    val progress = titleProgress(scroll.value.toFloat(), travelPx / TITLE_SPEED)
    val scale = titleScale(progress)
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .padding(top = statusBar + largeTop, start = start)
            .height(LARGE_TITLE_HEIGHT)
            .graphicsLayer {
                translationY = -travelPx * progress
                scaleX = scale
                scaleY = scale
                // Shrinks toward its left edge, so the first letter stays put like the system title
                transformOrigin = TransformOrigin(0f, 0.5f)
            },
    ) {
        Text(stringResource(R.string.app_name), fontSize = size, fontWeight = FontWeight.Medium, color = LocalOsPalette.current.label)
    }
}

/**
 * How far the title has collapsed.
 *
 * @param scrollPx - how far the list has scrolled
 * @param collapsePx - scroll needed to collapse fully
 * @returns 0 at the top, 1 once collapsed
 */
fun titleProgress(scrollPx: Float, collapsePx: Float): Float = (scrollPx / collapsePx).coerceIn(0f, 1f)

/**
 * The title's size at a point in the collapse.
 *
 * @param progress - 0 at the top, 1 once collapsed
 * @returns scale from 1 down to the collapsed size
 */
fun titleScale(progress: Float): Float = 1f - (1f - COLLAPSED_SCALE) * progress
