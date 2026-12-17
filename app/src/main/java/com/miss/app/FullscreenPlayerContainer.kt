package com.miss.app

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Fullscreen video host with native gesture controls:
 * - Horizontal swipe in center area: smooth scrub seek + HUD preview
 * - Long-press in center area: 2.0x speed fast-forward while holding
 * - Double-tap in center area: toggle play/pause (never exits fullscreen)
 * - Single-tap in center area: toggle player controls visibility
 * - Bottom control bar, system gesture edges, and open settings popups pass straight through.
 */
class FullscreenPlayerContainer @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    interface Listener {
        fun onRequestVideoSnapshot(
            callback: (currentTime: Double, duration: Double, paused: Boolean, menuOpen: Boolean) -> Unit,
        )

        fun onSingleTap()
        fun onDoubleTap()
        fun onSeekCommit(targetSeconds: Double)
        fun onSpeedBoostStart(rate: Float)
        fun onSpeedBoostEnd()
        fun onControlsTouched()
    }

    var listener: Listener? = null
    var isPlayerMenuOpen: Boolean = false

    private val videoSlot: FrameLayout
    private val centerHud: TextView
    private val speedHud: TextView

    private val handler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val density = resources.displayMetrics.density
    private val edgeMarginPx = 24f * density
    private val topControlZonePx = 44f * density
    private val bottomControlZonePx = 76f * density
    private val doubleTapSlopPx = 48f * density

    private var passThroughCurrentGesture = false
    private var consumedAsDoubleTap = false
    private var isHorizontalSeeking = false
    private var isLongPressBoosting = false

    private var downX = 0f
    private var downY = 0f
    private var lastTapUpTime = 0L
    private var lastTapUpX = 0f
    private var lastTapUpY = 0f

    private var snapshotTime = 0.0
    private var snapshotDuration = 0.0
    private var hasFreshSnapshot = false
    private var targetSeekSeconds = 0.0

    private var pendingSingleTap: Runnable? = null
    private var pendingLongPress: Runnable? = null
    private var hideCenterHudRunnable: Runnable? = null

    init {
        isClickable = true
        isFocusable = true

        videoSlot = FrameLayout(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.BLACK)
        }
        addView(videoSlot)

        centerHud = TextView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER
            }
            background = createPillBackground(Color.parseColor("#CC14141A"), 16f)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(11), dp(20), dp(11))
            elevation = 20f * density
            visibility = GONE
        }
        addView(centerHud)

        speedHud = TextView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = dp(22)
            }
            background = createPillBackground(Color.parseColor("#CC14141A"), 20f)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(8), dp(16), dp(8))
            elevation = 20f * density
            visibility = GONE
        }
        addView(speedHud)
    }

    fun setFullscreenVideoView(view: View) {
        videoSlot.removeAllViews()
        videoSlot.addView(
            view,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
        )
        resetGestureState()
    }

    fun clearFullscreenVideoView() {
        resetGestureState()
        videoSlot.removeAllViews()
    }

    fun showTransientCenterHud(message: String, durationMs: Long = 650L) {
        hideCenterHudRunnable?.let { handler.removeCallbacks(it) }
        centerHud.animate().cancel()
        centerHud.text = message
        centerHud.alpha = 1f
        centerHud.visibility = VISIBLE
        val runnable = Runnable {
            centerHud.animate()
                .alpha(0f)
                .setDuration(180L)
                .withEndAction {
                    centerHud.visibility = GONE
                    centerHud.alpha = 1f
                }
                .start()
        }
        hideCenterHudRunnable = runnable
        handler.postDelayed(runnable, durationMs)
    }

    private fun showPersistentCenterHud(message: String) {
        hideCenterHudRunnable?.let { handler.removeCallbacks(it) }
        centerHud.animate().cancel()
        centerHud.text = message
        centerHud.alpha = 1f
        centerHud.visibility = VISIBLE
    }

    private fun showSpeedHud(message: String) {
        speedHud.animate().cancel()
        speedHud.text = message
        speedHud.alpha = 1f
        speedHud.visibility = VISIBLE
    }

    private fun hideSpeedHud() {
        speedHud.animate().cancel()
        speedHud.animate()
            .alpha(0f)
            .setDuration(150L)
            .withEndAction {
                speedHud.visibility = GONE
                speedHud.alpha = 1f
            }
            .start()
    }

    private fun resetGestureState() {
        pendingSingleTap?.let { handler.removeCallbacks(it) }
        pendingSingleTap = null
        pendingLongPress?.let { handler.removeCallbacks(it) }
        pendingLongPress = null
        hideCenterHudRunnable?.let { handler.removeCallbacks(it) }
        hideCenterHudRunnable = null
        passThroughCurrentGesture = false
        consumedAsDoubleTap = false
        isHorizontalSeeking = false
        isLongPressBoosting = false
        isPlayerMenuOpen = false
        centerHud.visibility = GONE
        speedHud.visibility = GONE
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (videoSlot.childCount == 0) {
            return super.dispatchTouchEvent(ev)
        }

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (ev.pointerCount > 1) {
                    passThroughCurrentGesture = true
                    return super.dispatchTouchEvent(ev)
                }

                val inBottomControls = ev.y >= (height - bottomControlZonePx)
                val inTopZone = ev.y <= topControlZonePx
                val inSideEdges = (ev.x <= edgeMarginPx) || (ev.x >= (width - edgeMarginPx))

                if (isPlayerMenuOpen || inBottomControls || inTopZone || inSideEdges) {
                    passThroughCurrentGesture = true
                    cancelPendingTimers()
                    return super.dispatchTouchEvent(ev)
                }

                passThroughCurrentGesture = false
                consumedAsDoubleTap = false
                isHorizontalSeeking = false
                isLongPressBoosting = false
                downX = ev.x
                downY = ev.y

                // Detect double-tap immediately on 2nd down
                val withinDoubleTapWindow = (pendingSingleTap != null) &&
                    ((ev.eventTime - lastTapUpTime) <= DOUBLE_TAP_TIMEOUT_MS) &&
                    (hypot((ev.x - lastTapUpX).toDouble(), (ev.y - lastTapUpY).toDouble()) <= doubleTapSlopPx)

                if (withinDoubleTapWindow) {
                    cancelPendingTimers()
                    consumedAsDoubleTap = true
                    listener?.onDoubleTap()
                    return true
                }

                // Request fresh snapshot immediately (~2ms) before user drags past touchSlop
                hasFreshSnapshot = false
                listener?.onRequestVideoSnapshot { cur, dur, _, menuOpen ->
                    isPlayerMenuOpen = menuOpen
                    if (!hasFreshSnapshot) {
                        snapshotTime = cur
                        snapshotDuration = dur
                        hasFreshSnapshot = true
                    }
                }

                // Schedule long-press 2.0x speed boost
                val longPressTask = Runnable {
                    if (!isHorizontalSeeking && !passThroughCurrentGesture && !consumedAsDoubleTap) {
                        isLongPressBoosting = true
                        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        showSpeedHud("⏩ 2.0× 倍速播放中")
                        listener?.onSpeedBoostStart(2.0f)
                    }
                }
                pendingLongPress?.let { handler.removeCallbacks(it) }
                pendingLongPress = longPressTask
                handler.postDelayed(longPressTask, LONG_PRESS_TIMEOUT_MS)

                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (passThroughCurrentGesture) {
                    return super.dispatchTouchEvent(ev)
                }
                if (consumedAsDoubleTap || isLongPressBoosting) {
                    return true
                }

                val dx = ev.x - downX
                val dy = ev.y - downY
                if (!isHorizontalSeeking) {
                    if ((abs(dx) > touchSlop) || (abs(dy) > touchSlop)) {
                        pendingLongPress?.let { handler.removeCallbacks(it) }
                        pendingLongPress = null
                        if ((abs(dx) > touchSlop) && (abs(dx) > abs(dy) * 1.15f)) {
                            isHorizontalSeeking = true
                        }
                    }
                }

                if (isHorizontalSeeking) {
                    val spanSeconds = if (snapshotDuration > 0.0) {
                        (snapshotDuration * 0.25).coerceIn(30.0, 150.0)
                    } else {
                        90.0
                    }
                    val deltaSec = (dx.toDouble() / width.coerceAtLeast(1).toDouble()) * spanSeconds
                    val maxSec = if (snapshotDuration > 0.0) snapshotDuration else Double.MAX_VALUE
                    targetSeekSeconds = (snapshotTime + deltaSec).coerceIn(0.0, maxSec)
                    val deltaInt = (targetSeekSeconds - snapshotTime).roundToInt()
                    val prefix = if (deltaInt >= 0) "⏩ +${deltaInt}s" else "⏪ ${deltaInt}s"
                    val timeLine = if (snapshotDuration > 0.0) {
                        "${formatDuration(targetSeekSeconds)} / ${formatDuration(snapshotDuration)}"
                    } else {
                        formatDuration(targetSeekSeconds)
                    }
                    showPersistentCenterHud("$prefix\n$timeLine")
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                pendingLongPress?.let { handler.removeCallbacks(it) }
                pendingLongPress = null

                if (passThroughCurrentGesture) {
                    val result = super.dispatchTouchEvent(ev)
                    passThroughCurrentGesture = false
                    if (ev.actionMasked == MotionEvent.ACTION_UP) {
                        handler.postDelayed({ listener?.onControlsTouched() }, 120L)
                    }
                    return result
                }

                if (consumedAsDoubleTap) {
                    consumedAsDoubleTap = false
                    return true
                }

                if (isLongPressBoosting) {
                    isLongPressBoosting = false
                    hideSpeedHud()
                    listener?.onSpeedBoostEnd()
                    return true
                }

                if (isHorizontalSeeking) {
                    isHorizontalSeeking = false
                    if (ev.actionMasked == MotionEvent.ACTION_UP) {
                        listener?.onSeekCommit(targetSeekSeconds)
                        snapshotTime = targetSeekSeconds
                        showTransientCenterHud(centerHud.text.toString(), durationMs = 420L)
                    } else {
                        centerHud.visibility = GONE
                    }
                    return true
                }

                val moved = hypot((ev.x - downX).toDouble(), (ev.y - downY).toDouble())
                if ((ev.actionMasked == MotionEvent.ACTION_UP) && (moved <= touchSlop)) {
                    lastTapUpTime = ev.eventTime
                    lastTapUpX = ev.x
                    lastTapUpY = ev.y
                    val tapTask = Runnable {
                        pendingSingleTap = null
                        listener?.onSingleTap()
                    }
                    pendingSingleTap?.let { handler.removeCallbacks(it) }
                    pendingSingleTap = tapTask
                    handler.postDelayed(tapTask, DOUBLE_TAP_TIMEOUT_MS)
                }
                return true
            }

            else -> return if (passThroughCurrentGesture) super.dispatchTouchEvent(ev) else true
        }
    }

    private fun cancelPendingTimers() {
        pendingSingleTap?.let { handler.removeCallbacks(it) }
        pendingSingleTap = null
        pendingLongPress?.let { handler.removeCallbacks(it) }
        pendingLongPress = null
    }

    private fun createPillBackground(fillColor: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * density
            setColor(fillColor)
            setStroke((0.8f * density).roundToInt().coerceAtLeast(1), Color.parseColor("#38FFFFFF"))
        }
    }

    private fun dp(value: Int): Int = (value * density).roundToInt()

    private fun formatDuration(seconds: Double): String {
        val total = seconds.roundToInt().coerceAtLeast(0)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) {
            String.format("%d:%02d:%02d", h, m, s)
        } else {
            String.format("%02d:%02d", m, s)
        }
    }

    companion object {
        private const val DOUBLE_TAP_TIMEOUT_MS = 230L
        private const val LONG_PRESS_TIMEOUT_MS = 320L
    }
}
