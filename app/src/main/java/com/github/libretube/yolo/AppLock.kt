package com.github.libretube.yolo

import android.app.Activity
import android.app.Application
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import androidx.core.content.getSystemService
import androidx.core.view.isInvisible

/**
 * Asks for the fingerprint, face or screen lock of the device when the app is opened.
 */
object AppLock : Application.ActivityLifecycleCallbacks {
    /** Time the app may be in the background without having to be unlocked again */
    private const val GRACE_PERIOD_MS = 15_000L

    private var isUnlocked = false
    private var startedActivities = 0
    private var backgroundedAt = 0L

    fun isAvailable(context: Context) =
        context.getSystemService<KeyguardManager>()?.isDeviceSecure == true

    fun unlock() {
        isUnlocked = true
        // entering the credentials may have taken longer than the grace period
        backgroundedAt = SystemClock.elapsedRealtime()
    }

    private fun isRequired(context: Context) =
        YoloPrefs.appLock && !isUnlocked && isAvailable(context)

    // the visibility of the decor view itself is managed by Android
    private fun setContentVisible(activity: Activity, isVisible: Boolean) {
        activity.findViewById<View>(android.R.id.content)?.isInvisible = !isVisible
    }

    override fun onActivityStarted(activity: Activity) {
        if (activity is LockActivity) return

        if (startedActivities == 0 && isUnlocked &&
            SystemClock.elapsedRealtime() - backgroundedAt > GRACE_PERIOD_MS
        ) {
            isUnlocked = false
        }
        startedActivities++

        val isLocked = isRequired(activity)
        // don't show the contents behind the lock screen, not even for a single frame
        setContentVisible(activity, !isLocked)
        if (isLocked) {
            activity.startActivity(
                Intent(activity, LockActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        }
    }

    override fun onActivityStopped(activity: Activity) {
        if (activity is LockActivity) return

        startedActivities = (startedActivities - 1).coerceAtLeast(0)
        if (startedActivities == 0) backgroundedAt = SystemClock.elapsedRealtime()
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) {
        if (activity !is LockActivity && !isRequired(activity)) setContentVisible(activity, true)
    }

    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
