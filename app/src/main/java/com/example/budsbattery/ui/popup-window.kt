package com.example.budsbattery.ui

import android.animation.ValueAnimator
import android.app.Activity
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.ui.graphics.toArgb
import androidx.core.animation.doOnEnd

private const val CARD_CORNER_DP = 32f
private const val SIDE_MARGIN_DP = 12f
// ColorOS floats bottom panels clear of the gesture bar, not resting on it
private const val BOTTOM_MARGIN_DP = 16f
private const val BLUR_DP = 40f
// See-through enough for the blur to read as frosted glass; nearly solid where the phone turns blur off
private const val BLURRED_ALPHA = 0.62f
private const val SOLID_ALPHA = 0.94f
private const val SETTLE_MS = 220L
// The home screen behind gets a light frost and dim that rise and fall with the card, never on their own
private const val SCREEN_BLUR_DP = 24f
private const val SCREEN_DIM = 0.3f
private const val CLOSE_MS = 260L
private const val CLOSE_SLIDE_DP = 160f
private const val OPEN_MS = 380L
// Starts this far below its place: past the bottom edge for any card height
private const val OPEN_SLIDE_DP = 420f

/**
 * Shrinks the pop-up window to the card and frosts only what is behind it.
 *
 * @description The window is card-sized with the card's rounded background, so the system blur is clipped to the
 * card and moves with it. A full-screen blur instead showed as a grey square and lingered after the card left.
 * Touches outside pass through to the app behind; the activity hears them as ACTION_OUTSIDE.
 * @param activity - the pop-up activity, before setContent
 */
fun fitPopupWindow(activity: Activity) {
    val window = activity.window
    // === NOTE: === The blur lives on the decor view; asking for it first makes the window create it
    window.decorView
    val metrics = activity.windowManager.currentWindowMetrics
    val navBar = metrics.windowInsets.getInsets(WindowInsets.Type.navigationBars()).bottom
    val side = activity.dp(SIDE_MARGIN_DP)
    window.setLayout(metrics.bounds.width() - side * 2, WindowManager.LayoutParams.WRAP_CONTENT)
    window.setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
    window.attributes = window.attributes.apply { y = navBar + activity.dp(BOTTOM_MARGIN_DP) }
    window.addFlags(
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            // Lets the closing slide carry the card below the screen edge
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
    )
    // === NOTE: === the shade's blur ends on the frame this window first shows, so the
    // frost starts full to take over from it; starting clear flashes a sharp frame
    window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND or WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    setBackdrop(activity, 1f)
    val blurOn = activity.windowManager.isCrossWindowBlurEnabled
    window.setBackgroundDrawable(cardBackground(activity, if (blurOn) BLURRED_ALPHA else SOLID_ALPHA))
    if (blurOn) window.setBackgroundBlurRadius(activity.dp(BLUR_DP))
}

/**
 * Moves the card window with a finger dragging it down.
 *
 * @param activity - the pop-up activity
 * @param offset - pixels below the resting place, never negative
 */
fun dragPopupWindow(activity: Activity, offset: Float) {
    val window = activity.window
    val rest = restingY(activity)
    window.attributes = window.attributes.apply { y = rest - offset.toInt() }
}

/**
 * Springs the card window back after a short drag.
 *
 * @param activity - the pop-up activity
 * @param from - the offset it was let go at
 */
fun settlePopupWindow(activity: Activity, from: Float) {
    ValueAnimator.ofFloat(from, 0f).apply {
        duration = SETTLE_MS
        addUpdateListener { dragPopupWindow(activity, it.animatedValue as Float) }
        start()
    }
}

/**
 * Reveals the card by sliding it up from below the screen, the frost riding along.
 *
 * @description Run by the app, not as an activity transition: ColorOS replaces those with its own. Call it once the
 * system's opening animation is over (onEnterAnimationComplete), with the card parked by parkPopupWindow.
 * @param activity - the pop-up activity, once its window is attached
 */
fun openPopupWindow(activity: Activity) {
    val start = activity.dp(OPEN_SLIDE_DP).toFloat()
    ValueAnimator.ofFloat(start, 0f).apply {
        duration = OPEN_MS
        interpolator = android.view.animation.DecelerateInterpolator(2f)
        addUpdateListener {
            dragPopupWindow(activity, it.animatedValue as Float)
        }
        start()
    }
}

/**
 * Sets how much the screen behind the card is frosted and dimmed.
 *
 * @param activity - the pop-up activity
 * @param amount - 0 for clear, 1 for the full light frost
 */
fun setBackdrop(activity: Activity, amount: Float) {
    val window = activity.window
    val blurOn = activity.windowManager.isCrossWindowBlurEnabled
    window.attributes = window.attributes.apply {
        dimAmount = SCREEN_DIM * amount
        if (blurOn) blurBehindRadius = (activity.dp(SCREEN_BLUR_DP) * amount).toInt()
    }
}

/**
 * Holds the card below the screen until it can slide in, so the system's open animation can't show it early.
 *
 * @param activity - the pop-up activity
 */
fun parkPopupWindow(activity: Activity) = dragPopupWindow(activity, activity.dp(OPEN_SLIDE_DP).toFloat())

/**
 * Slides and fades the card window away, then ends the activity.
 *
 * @description ColorOS swaps a closing task's own exit animation for its shrink-to-home one, which flew the card
 * upward. Moving it out first leaves that animation nothing visible to play on.
 * @param activity - the pop-up activity
 * @param from - how far it is already dragged down, in pixels
 */
fun closePopupWindow(activity: Activity, from: Float = 0f) {
    if (activity.isFinishing) return
    val window = activity.window
    val slide = activity.dp(CLOSE_SLIDE_DP).toFloat()
    val blur = activity.dp(BLUR_DP)
    val blurOn = activity.windowManager.isCrossWindowBlurEnabled
    ValueAnimator.ofFloat(0f, 1f).apply {
        duration = CLOSE_MS
        interpolator = android.view.animation.AccelerateInterpolator()
        addUpdateListener {
            val progress = it.animatedFraction
            dragPopupWindow(activity, from + (slide - from).coerceAtLeast(0f) * progress)
            window.attributes = window.attributes.apply { alpha = 1f - progress }
            setBackdrop(activity, 1f - progress)
            if (blurOn) window.setBackgroundBlurRadius((blur * (1f - progress)).toInt())
        }
        doOnEnd {
            activity.finish()
            activity.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, 0)
        }
        start()
    }
}

private fun restingY(activity: Activity): Int {
    val navBar = activity.windowManager.currentWindowMetrics.windowInsets.getInsets(WindowInsets.Type.navigationBars()).bottom
    return navBar + activity.dp(BOTTOM_MARGIN_DP)
}

private fun cardBackground(activity: Activity, alpha: Float): GradientDrawable {
    val night = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val card = (if (night) DARK_PALETTE else LIGHT_PALETTE).card.copy(alpha = alpha)
    return GradientDrawable().apply {
        cornerRadius = activity.dp(CARD_CORNER_DP).toFloat()
        setColor(card.toArgb())
    }
}

private fun Activity.dp(value: Float): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()
