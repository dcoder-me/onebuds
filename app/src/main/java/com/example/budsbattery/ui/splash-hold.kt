package com.example.budsbattery.ui

import android.app.Activity
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import com.example.budsbattery.R

private const val EXIT_MS = 220L
private const val EXIT_SCALE = 1.08f

/**
 * Lets the splash buds finish their animation, then fades the splash away.
 *
 * @description Android drops the splash on the app's first frame, which can cut the icon animation short on a fast
 * start. Holding that first frame for the animation's length is the documented way to keep it up; the exit then
 * fades and slightly grows the splash instead of the plain cut.
 * @param activity - the launcher activity, called in onCreate after setContent
 */
fun holdSplash(activity: Activity) {
    val until = SystemClock.uptimeMillis() + activity.resources.getInteger(R.integer.splash_ms)
    val content = activity.findViewById<View>(android.R.id.content)
    content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
        override fun onPreDraw(): Boolean {
            val left = until - SystemClock.uptimeMillis()
            if (left > 0) {
                // A held frame isn't redrawn by itself; ask again when the time is up
                content.postDelayed({ content.invalidate() }, left)
                return false
            }
            content.viewTreeObserver.removeOnPreDrawListener(this)
            return true
        }
    })
    activity.splashScreen.setOnExitAnimationListener { splash ->
        splash.animate()
            .alpha(0f)
            .scaleX(EXIT_SCALE)
            .scaleY(EXIT_SCALE)
            .setDuration(EXIT_MS)
            .withEndAction { splash.remove() }
            .start()
    }
}
