package com.example.budsbattery.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

private const val GLYPH_SHARE = 0.46f
private const val BOLT_SIZE = 10f
private const val WAITING_SHARE = 0.3f
private const val FULL_PERCENT = 100f

/** What sits in the ring's corner. */
enum class RingBadge { BOLT, NONE }

/**
 * Picks the ring's corner mark.
 *
 * @description The noise mode is never drawn here: the notification button already names it, and changing the
 * picture makes ColorOS fade the whole ring out and in on every mode tap.
 * @param charging - true while the shown part charges
 * @returns the bolt while charging, else nothing
 */
fun ringBadgeOf(charging: Boolean): RingBadge = if (charging) RingBadge.BOLT else RingBadge.NONE

/**
 * Draws the ring picture for the Live Update: the case level while a bud sits in it (else the lower bud), its picture
 * in the middle, and a bolt when charging.
 *
 * @description A large icon is a plain picture, not a custom layout, so Android still promotes the notification.
 * @param context - app context, for size, theme and the drawables
 * @param view - what the screen shows
 * @returns a square bitmap at the system's large-icon size
 */
fun liveUpdateIcon(context: Context, view: BudsView): Bitmap {
    val size = context.resources.getDimensionPixelSize(android.R.dimen.notification_large_icon_width)
    val colors = ringColorsFor(context)
    val spec = RingSpec(shareOf(view), view.low, shapeIcon(view.shape), GLYPH_SHARE)
    return ringBitmap(context, size, spec, colors) {
        if (ringBadgeOf(view.focusCharging) == RingBadge.BOLT) drawBolt(this)
    }
}

/**
 * Picks the notification accent colour, matching the ring.
 *
 * @param context - app context, for the theme
 * @param low - true when the lower bud is at or below the low level
 * @returns green, or red when low, as an ARGB int
 */
fun liveAccentColor(context: Context, low: Boolean): Int = ringColorsFor(context).let { if (low) it.low else it.accent }

// While nothing is read yet a short arc stands in, so the picture never looks empty
private fun shareOf(view: BudsView): Float {
    val lower = view.focus
    if (view.waiting || lower == null) return WAITING_SHARE
    return lower.level.percent / FULL_PERCENT
}

private fun drawBolt(canvas: Canvas) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = BOLT_SIZE
        textAlign = Paint.Align.RIGHT
    }
    canvas.drawText("⚡", RING_BOX, RING_BOX - paint.descent(), paint)
}
