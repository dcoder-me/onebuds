package com.example.budsbattery.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sqrt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// Measured on the ColorOS 16 segment, nav capsule and calculator keys, recorded at ~80 fps:
// a press swells the control about 5%, a drag pulls it a little toward the finger and stretches it along the
// motion, and letting go springs it back past rest once before it settles
private const val PRESS_SCALE = 1.05f
private const val PULL_SHARE = 0.12f
private val MAX_PULL = 14.dp
private const val MAX_STRETCH = 0.10f
private const val STRETCH_PER_DP = 0.004f
private const val SETTLE_DAMPING = 0.55f
private const val SETTLE_STIFFNESS = 380f
private const val FOLLOW_STIFFNESS = 1_400f

/** Keys shrink a little under the finger, like the calculator; capsules and segments swell instead. */
const val KEY_PRESS_SCALE = 0.94f

// The glow: a soft light that blooms where the finger lands and fades after it lifts
// === NOTE: === Measured on the dial pad: the fill lifts ~8% evenly and ~12% under the finger; the edge barely changes
private const val GLOW_BASE_ALPHA = 0.08f
private const val GLOW_ALPHA = 0.05f
private const val GLOW_REACH = 1.1f
private const val GLOW_IN_MS = 90
private const val GLOW_OUT_MS = 380
private const val EDGE_ALPHA = 0.10f
private const val EDGE_REACH = 1.4f

// Twice the visible width: the clip cuts the outer half of the stroke away
private val EDGE_WIDTH = 1.2.dp

/** Spring that lands with one small overshoot, like the system controls letting go. */
fun <T> jellySpring() = spring<T>(dampingRatio = SETTLE_DAMPING, stiffness = SETTLE_STIFFNESS)

private fun <T> followSpring() = spring<T>(dampingRatio = 1f, stiffness = FOLLOW_STIFFNESS)

/**
 * ColorOS fluid touch: the element swells under the finger, follows a drag like rubber, stretches along the
 * motion and springs back with a small wobble on release.
 *
 * @description Watches touches without consuming them, so taps, switches and drags on the element keep working.
 * @param enabled - false leaves the element still
 * @param pressScale - how much a press swells the element; 1 for none
 * @returns a modifier that adds the motion
 */
@Composable
fun Modifier.jelly(enabled: Boolean = true, pressScale: Float = PRESS_SCALE): Modifier {
    val scale = remember { Animatable(1f) }
    val pullX = remember { Animatable(0f) }
    val pullY = remember { Animatable(0f) }
    if (!enabled) return this
    return this
        .pointerInput(pressScale) {
            val maxPull = MAX_PULL.toPx()
            coroutineScope {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    launch { scale.animateTo(pressScale, followSpring()) }
                    var drag = Offset.Zero
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        drag += change.positionChange()
                        launch { pullX.animateTo(rubber(drag.x, maxPull), followSpring()) }
                        launch { pullY.animateTo(rubber(drag.y, maxPull), followSpring()) }
                    }
                    launch { scale.animateTo(1f, jellySpring()) }
                    launch { pullX.animateTo(0f, jellySpring()) }
                    launch { pullY.animateTo(0f, jellySpring()) }
                }
            }
        }
        .graphicsLayer {
            val stretchX = stretchOf(pullX.value / density)
            val stretchY = stretchOf(pullY.value / density)
            // Stretching one way thins the other, so the element keeps its volume like jelly
            scaleX = scale.value * (1f + stretchX - stretchY / 2)
            scaleY = scale.value * (1f + stretchY - stretchX / 2)
            translationX = pullX.value
            translationY = pullY.value
        }
}

/**
 * Rubber-band pull: follows the drag at a fraction of its length and eases off toward a limit.
 *
 * @param drag - finger travel in pixels, signed
 * @param max - the farthest the element may move, in pixels
 * @returns the offset to draw, signed like the drag, never beyond max
 */
fun rubber(drag: Float, max: Float): Float {
    if (max <= 0f) return 0f
    val pulled = abs(drag) * PULL_SHARE
    return sign(drag) * max * (1f - 1f / (1f + pulled / max))
}

private fun stretchOf(pullDp: Float): Float = (sqrt(abs(pullDp)) * STRETCH_PER_DP * 4).coerceAtMost(MAX_STRETCH)

/**
 * ColorOS touch glow: a soft light blooms under the finger, the edge lights up brightest near it, and both fade
 * after the finger lifts.
 *
 * @description Place it after the element's clip, so the light stays inside the shape like on the system keys.
 * @param shape - outline of the element, for the lit edge
 * @param color - light colour, white by default
 * @returns a modifier that draws the glow over the content
 */
@Composable
fun Modifier.touchGlow(shape: Shape, color: Color = Color.White): Modifier {
    val glow = remember { Animatable(0f) }
    val at = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    return this
        .pointerInput(Unit) {
            coroutineScope {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    launch { at.snapTo(down.position) }
                    launch { glow.animateTo(1f, tween(GLOW_IN_MS)) }
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        launch { at.snapTo(change.position) }
                    }
                    launch { glow.animateTo(0f, tween(GLOW_OUT_MS)) }
                }
            }
        }
        .drawWithContent {
            drawContent()
            if (glow.value <= 0f) return@drawWithContent
            val radius = size.maxDimension * GLOW_REACH
            val outline = shape.createOutline(size, layoutDirection, this)
            // Clip to the shape so the light never spills past round corners, whatever the modifier order
            clipPath(Path().apply { addOutline(outline) }) {
                drawOutline(outline, color.copy(alpha = GLOW_BASE_ALPHA * glow.value))
                drawOutline(outline, Brush.radialGradient(listOf(color.copy(alpha = GLOW_ALPHA * glow.value), Color.Transparent), at.value, radius))
                // The rim catches the light too: bright beside the finger, fading around the far side
                val rim = Brush.radialGradient(listOf(color.copy(alpha = EDGE_ALPHA * glow.value), Color.Transparent), at.value, radius * EDGE_REACH)
                drawOutline(outline, rim, style = Stroke(EDGE_WIDTH.toPx()))
            }
        }
}
