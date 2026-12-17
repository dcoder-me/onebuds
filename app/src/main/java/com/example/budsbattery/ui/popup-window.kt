package com.example.budsbattery.ui

import android.animation.ValueAnimator
import android.app.Activity
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.ui.graphics.toArgb
import com.example.budsbattery.R
import java.util.function.Consumer

private const val CARD_CORNER_DP = 32f
private const val SIDE_MARGIN_DP = 12f
// ColorOS floats bottom panels clear of the gesture bar, not resting on it
private const val BOTTOM_MARGIN_DP = 16f
private const val BLUR_DP = 40f
// See-through enough for the blur to read as frosted glass; nearly solid where the phone turns blur off
private const val BLURRED_ALPHA = 0.62f
private const val SOLID_ALPHA = 0.94f
private const val SETTLE_MS = 220L

/**
 * Shrinks the pop-up window to the card at the bottom and keeps its blur in step with the phone's blur setting.
 *
 * @description Follows the Android window blurs guide: the theme turns on the blur and dim behind the window, so
 * the system adds and removes them with the window itself. Code only swaps the card fill and blur when the phone
 * turns blur off (battery saver, some video modes) and back on. Touches outside pass through to the app behind;
 * the activity hears them as ACTION_OUTSIDE.
 * @param activity - the pop-up activity, before setContent
 */
fun fitPopupWindow(activity: Activity) {
    val window = activity.window
    val metrics = activity.windowManager.currentWindowMetrics
    val side = activity.dp(SIDE_MARGIN_DP)
    window.setLayout(metrics.bounds.width() - side * 2, WindowManager.LayoutParams.WRAP_CONTENT)
    window.setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
    window.attributes = window.attributes.apply { y = restingY(activity) }
    window.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH)
    val onBlurChange = Consumer<Boolean> { applyBlur(activity, it) }
    window.decorView.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(view: View) =
            activity.windowManager.addCrossWindowBlurEnabledListener(activity.mainExecutor, onBlurChange)

        override fun onViewDetachedFromWindow(view: View) =
            activity.windowManager.removeCrossWindowBlurEnabledListener(onBlurChange)
    })
}

// The listener fires once right away with the current setting, then on every change
private fun applyBlur(activity: Activity, blurOn: Boolean) {
    val window = activity.window
    window.setBackgroundDrawable(cardBackground(activity, if (blurOn) BLURRED_ALPHA else SOLID_ALPHA))
    window.setBackgroundBlurRadius(if (blurOn) activity.dp(BLUR_DP) else 0)
    window.attributes = window.attributes.apply {
        blurBehindRadius = if (blurOn) activity.resources.getDimensionPixelSize(R.dimen.glass_blur_behind) else 0
        dimAmount = activity.resources.getFloat(if (blurOn) R.dimen.popup_dim else R.dimen.popup_dim_no_blur)
    }
}

/**
 * Moves the card window with a finger dragging it down.
 *
 * @param activity - the pop-up activity
 * @param offset - pixels below the resting place, never negative
 */
fun dragPopupWindow(activity: Activity, offset: Float) {
    val window = activity.window
    window.attributes = window.attributes.apply { y = restingY(activity) - offset.toInt() }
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
