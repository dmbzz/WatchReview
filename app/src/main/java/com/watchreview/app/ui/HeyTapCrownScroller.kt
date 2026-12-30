package com.watchreview.app.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.core.view.ViewConfigurationCompat
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Smooth 60 FPS port of OPPO Watch System Settings rotary crown scrolling physics
 * (com.heytap.wearable.support.recycler.widget.RecyclerView.crownSmoothScrolled).
 *
 * Uses direct scrollBy during active crown rotation, tracks velocity over a
 * sliding recent-event window (~120ms), and fires ONE single fling when crown
 * input pauses (~32ms), eliminating OverScroller/scrollBy frame fights.
 */
class HeyTapCrownScroller(
    context: Context,
    private val hostView: View,
    private val onScrollBy: (dy: Int) -> Unit,
    private val onFling: (velocityY: Int) -> Unit,
    private val onStopScroll: () -> Unit
) {
    private val scaledFactor: Float = ViewConfigurationCompat.getScaledVerticalScrollFactor(
        ViewConfiguration.get(context),
        context
    )
    private val handler = Handler(Looper.getMainLooper())

    private var isGesturing: Boolean = false
    private var lastForward: Boolean = true
    private var vibAccum: Int = 0

    // Circular buffer for recent 120ms velocity window
    private val maxSamples = 16
    private val sampleTimes = LongArray(maxSamples)
    private val sampleDys = IntArray(maxSamples)
    private var sampleHead = 0
    private var sampleCount = 0

    private val terminateRunnable = Runnable {
        val vel = computeRecentVelocity()
        resetSamples()
        vibAccum = 0
        isGesturing = false
        // bounded margin normalized before dispatching final fling
        if (abs(vel) > 509) {
            onFling(vel.coerceIn(-2023, 2023))
        }
    }

    fun onGenericMotionEvent(ev: MotionEvent?): Boolean {
        if (ev == null || ev.action != MotionEvent.ACTION_SCROLL) return false

        val vScroll = ev.getAxisValue(MotionEvent.AXIS_VSCROLL)
        val rScroll = ev.getAxisValue(MotionEvent.AXIS_SCROLL)
        val raw = if (vScroll != 0f) vScroll else rScroll
        val axis = -raw
        if (axis == 0f) return false

        // Match HeyTap: vDelta = round(axis * scaledVerticalScrollFactor), dy = round(vDelta * 0.5f)
        val vDelta = (axis * scaledFactor).roundToInt()
        var dy = (vDelta * 0.5f).roundToInt()
        if (dy == 0) {
            dy = if (axis > 0f) 1 else -1
        }

        val forward = dy > 0
        val eventTime = ev.eventTime

        if (!isGesturing) {
            isGesturing = true
            onStopScroll()
            resetSamples()
        } else if (sampleCount > 0 && forward != lastForward) {
            onStopScroll()
            resetSamples()
        }

        onScrollBy(dy)
        lastForward = forward

        // Record sample in circular buffer
        sampleTimes[sampleHead] = eventTime
        sampleDys[sampleHead] = dy
        sampleHead = (sampleHead + 1) % maxSamples
        if (sampleCount < maxSamples) sampleCount++

        handler.removeCallbacks(terminateRunnable)
        handler.postDelayed(terminateRunnable, 32L)

        // Subtle detent haptic tick every ~48px scrolled
        vibAccum += dy
        if (abs(vibAccum) >= 48) {
            vibAccum = 0
            hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        return true
    }

    private fun computeRecentVelocity(): Int {
        if (sampleCount < 2) return 0
        val newestIdx = (sampleHead - 1 + maxSamples) % maxSamples
        val newestTime = sampleTimes[newestIdx]
        var dist = 0
        var oldestTime = newestTime
        for (i in 0 until sampleCount) {
            val idx = (sampleHead - 1 - i + maxSamples * 2) % maxSamples
            val t = sampleTimes[idx]
            if (newestTime - t > 120L && i >= 1) break
            dist += sampleDys[idx]
            oldestTime = t
        }
        val dt = newestTime - oldestTime
        return if (dt > 0L) ((dist * 704.55f) / dt.toFloat()).roundToInt() else 0
    }

    private fun resetSamples() {
        sampleHead = 0
        sampleCount = 0
    }

    fun reset() {
        handler.removeCallbacks(terminateRunnable)
        isGesturing = false
        resetSamples()
        vibAccum = 0
    }
}
