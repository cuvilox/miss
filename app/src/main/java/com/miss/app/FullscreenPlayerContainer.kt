package com.miss.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Fullscreen video host with Bilibili-inspired native gesture controls & translucent minimal HUD:
 * - Horizontal swipe in center area: fast duration-adaptive scrub seek + clean time & mini progress bar HUD
 * - Long-press in center area: 2.0x speed fast-forward + animated translucent vector chevrons pill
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

    // Bilibili-style minimal seek HUD (time + sleek 3dp progress bar, zero emoji)
    private val seekHudContainer: LinearLayout
    private val seekTimeText: TextView
    private val seekProgressFill: View
    private val seekProgressTrackWidthPx: Int

    // Minimal transient toast pill for pause/play (zero emoji)
    private val stateHudText: TextView

    // Bilibili-style top speed boost pill (3 animated translucent vector chevrons + text)
    private val speedHudContainer: LinearLayout
    private val speedChevrons: AnimatedChevronsView
    private val speedHudText: TextView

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
    private var hideSeekHudRunnable: Runnable? = null
    private var hideStateHudRunnable: Runnable? = null

    init {
        isClickable = true
        isFocusable = true

        videoSlot = FrameLayout(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.BLACK)
        }
        addView(videoSlot)

        // 1. Seek HUD (center translucent card: time + thin progress bar)
        seekProgressTrackWidthPx = dp(138)
        seekHudContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER
            }
            background = createPillBackground(Color.parseColor("#B5101014"), 12f)
            setPadding(dp(18), dp(12), dp(18), dp(12))
            elevation = 20f * density
            visibility = GONE
        }

        seekTimeText = TextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER
        }
        seekHudContainer.addView(seekTimeText)

        val trackFrame = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(seekProgressTrackWidthPx, dp(3)).apply {
                topMargin = dp(9)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 2f * density
                setColor(Color.parseColor("#38FFFFFF"))
            }
        }
        seekProgressFill = View(context).apply {
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 2f * density
                setColor(Color.parseColor("#EEFFFFFF"))
            }
        }
        trackFrame.addView(seekProgressFill)
        seekHudContainer.addView(trackFrame)
        addView(seekHudContainer)

        // 2. Transient state pill (pause / play)
        stateHudText = TextView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER
            }
            background = createPillBackground(Color.parseColor("#B0101014"), 18f)
            setTextColor(Color.parseColor("#F2FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(9), dp(18), dp(9))
            elevation = 20f * density
            visibility = GONE
        }
        addView(stateHudText)

        // 3. Top speed boost pill (3 animated translucent chevrons + text)
        speedHudContainer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = dp(20)
            }
            background = createPillBackground(Color.parseColor("#A8101014"), 20f)
            setPadding(dp(14), dp(7), dp(15), dp(7))
            elevation = 20f * density
            visibility = GONE
        }

        speedChevrons = AnimatedChevronsView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(12)).apply {
                marginEnd = dp(6)
            }
        }
        speedHudContainer.addView(speedChevrons)

        speedHudText = TextView(context).apply {
            setTextColor(Color.parseColor("#F0FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            text = "2.0× 倍速播放中"
        }
        speedHudContainer.addView(speedHudText)
        addView(speedHudContainer)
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

    fun showTransientCenterHud(message: String, durationMs: Long = 620L) {
        hideStateHudRunnable?.let { handler.removeCallbacks(it) }
        stateHudText.animate().cancel()
        stateHudText.text = message
        stateHudText.alpha = 1f
        stateHudText.visibility = VISIBLE
        val runnable = Runnable {
            stateHudText.animate()
                .alpha(0f)
                .setDuration(180L)
                .withEndAction {
                    stateHudText.visibility = GONE
                    stateHudText.alpha = 1f
                }
                .start()
        }
        hideStateHudRunnable = runnable
        handler.postDelayed(runnable, durationMs)
    }

    private fun updateSeekHud(targetSec: Double, durationSec: Double) {
        hideSeekHudRunnable?.let { handler.removeCallbacks(it) }
        seekHudContainer.animate().cancel()

        val sb = SpannableStringBuilder(formatDuration(targetSec))
        if (durationSec > 0.0) {
            val suffix = " / ${formatDuration(durationSec)}"
            val start = sb.length
            sb.append(suffix)
            sb.setSpan(
                ForegroundColorSpan(Color.parseColor("#8CFFFFFF")),
                start,
                sb.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            sb.setSpan(
                RelativeSizeSpan(0.84f),
                start,
                sb.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            val fraction = (targetSec / durationSec).coerceIn(0.0, 1.0)
            val fillWidth = (seekProgressTrackWidthPx * fraction).roundToInt()
            if (seekProgressFill.layoutParams.width != fillWidth) {
                seekProgressFill.layoutParams = seekProgressFill.layoutParams.apply {
                    width = fillWidth
                }
            }
        }

        seekTimeText.text = sb
        seekHudContainer.alpha = 1f
        seekHudContainer.visibility = VISIBLE
    }

    private fun hideSeekHud(delayMs: Long) {
        hideSeekHudRunnable?.let { handler.removeCallbacks(it) }
        val runnable = Runnable {
            seekHudContainer.animate()
                .alpha(0f)
                .setDuration(180L)
                .withEndAction {
                    seekHudContainer.visibility = GONE
                    seekHudContainer.alpha = 1f
                }
                .start()
        }
        hideSeekHudRunnable = runnable
        handler.postDelayed(runnable, delayMs)
    }

    private fun showSpeedHud(label: String) {
        speedHudContainer.animate().cancel()
        speedHudText.text = label
        speedHudContainer.alpha = 1f
        speedHudContainer.visibility = VISIBLE
        speedChevrons.startAnimation()
    }

    private fun hideSpeedHud() {
        speedHudContainer.animate().cancel()
        speedHudContainer.animate()
            .alpha(0f)
            .setDuration(150L)
            .withEndAction {
                speedChevrons.stopAnimation()
                speedHudContainer.visibility = GONE
                speedHudContainer.alpha = 1f
            }
            .start()
    }

    private fun resetGestureState() {
        pendingSingleTap?.let { handler.removeCallbacks(it) }
        pendingSingleTap = null
        pendingLongPress?.let { handler.removeCallbacks(it) }
        pendingLongPress = null
        hideSeekHudRunnable?.let { handler.removeCallbacks(it) }
        hideSeekHudRunnable = null
        hideStateHudRunnable?.let { handler.removeCallbacks(it) }
        hideStateHudRunnable = null
        passThroughCurrentGesture = false
        consumedAsDoubleTap = false
        isHorizontalSeeking = false
        isLongPressBoosting = false
        isPlayerMenuOpen = false
        speedChevrons.stopAnimation()
        seekHudContainer.visibility = GONE
        stateHudText.visibility = GONE
        speedHudContainer.visibility = GONE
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

                val withinDoubleTapWindow = (pendingSingleTap != null) &&
                    ((ev.eventTime - lastTapUpTime) <= DOUBLE_TAP_TIMEOUT_MS) &&
                    (hypot((ev.x - lastTapUpX).toDouble(), (ev.y - lastTapUpY).toDouble()) <= doubleTapSlopPx)

                if (withinDoubleTapWindow) {
                    cancelPendingTimers()
                    consumedAsDoubleTap = true
                    listener?.onDoubleTap()
                    return true
                }

                hasFreshSnapshot = false
                listener?.onRequestVideoSnapshot { cur, dur, _, menuOpen ->
                    isPlayerMenuOpen = menuOpen
                    if (!hasFreshSnapshot) {
                        snapshotTime = cur
                        snapshotDuration = dur
                        hasFreshSnapshot = true
                    }
                }

                val longPressTask = Runnable {
                    if (!isHorizontalSeeking && !passThroughCurrentGesture && !consumedAsDoubleTap) {
                        isLongPressBoosting = true
                        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        showSpeedHud("2.0× 倍速播放中")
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
                    // Bilibili-like duration-adaptive scrub speed (snappy on long 1-2h videos, precise on short clips)
                    val spanSeconds = when {
                        snapshotDuration <= 0.0 -> 240.0
                        snapshotDuration <= 300.0 -> (snapshotDuration * 0.65).coerceAtLeast(45.0)
                        snapshotDuration <= 1800.0 -> (snapshotDuration * 0.35).coerceIn(180.0, 480.0)
                        else -> (snapshotDuration * 0.13).coerceIn(360.0, 780.0)
                    }
                    val deltaSec = (dx.toDouble() / width.coerceAtLeast(1).toDouble()) * spanSeconds
                    val maxSec = if (snapshotDuration > 0.0) snapshotDuration else Double.MAX_VALUE
                    targetSeekSeconds = (snapshotTime + deltaSec).coerceIn(0.0, maxSec)
                    updateSeekHud(targetSeekSeconds, snapshotDuration)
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
                        hideSeekHud(delayMs = 380L)
                    } else {
                        seekHudContainer.visibility = GONE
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
            setStroke((0.65f * density).roundToInt().coerceAtLeast(1), Color.parseColor("#24FFFFFF"))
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

    /**
     * Three translucent minimalist vector chevrons with a smooth left-to-right wave pulse (Bilibili-style).
     */
    private class AnimatedChevronsView(context: Context) : View(context) {
        private val density = resources.displayMetrics.density
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val path = Path()
        private var phase = 0f
        private var animator: ValueAnimator? = null

        fun startAnimation() {
            if (animator?.isRunning == true) return
            animator = ValueAnimator.ofFloat(0f, (Math.PI * 2.0).toFloat()).apply {
                duration = 900L
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                addUpdateListener {
                    phase = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        fun stopAnimation() {
            animator?.cancel()
            animator = null
        }

        override fun onDetachedFromWindow() {
            stopAnimation()
            super.onDetachedFromWindow()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cy = height / 2f
            val armH = height * 0.34f
            val armW = width * 0.16f
            val spacing = width * 0.27f
            val startX = width * 0.14f

            for (i in 0 until 3) {
                val wave = (sin((phase - i * 0.9f).toDouble()) + 1.0) / 2.0
                val alpha = ((0.24 + 0.70 * wave) * 255.0).roundToInt().coerceIn(50, 245)
                paint.alpha = alpha
                val x = startX + i * spacing
                path.reset()
                path.moveTo(x, cy - armH)
                path.lineTo(x + armW, cy)
                path.lineTo(x, cy + armH)
                canvas.drawPath(path, paint)
            }
        }
    }

    companion object {
        private const val DOUBLE_TAP_TIMEOUT_MS = 230L
        private const val LONG_PRESS_TIMEOUT_MS = 320L
    }
}
