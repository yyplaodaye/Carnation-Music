package moe.melody.music.ui.utils

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.PerformanceHintManager
import android.os.Process
import android.view.Choreographer
import android.view.Display
import android.view.Window

/**
 * Keeps the window pinned to the panel's highest refresh-rate mode for the current
 * resolution while the app is in the foreground, and runs short-lived ADPF hint
 * sessions during animations/transitions without resetting the window mode back
 * down afterwards (which previously caused LTPO panels to bounce between 60Hz and 120Hz).
 */
object AnimationBooster {
    private const val STANDARD = 0
    private const val ELEVATED = 1
    private const val CRITICAL = 2

    private var manager: PerformanceHintManager? = null
    private var session: PerformanceHintManager.Session? = null
    private var targetNanos = 16_666_666L
    private var boostUntil = 0L
    private var level = STANDARD
    private var active = false

    private var window: Window? = null
    private var maxRefreshRate = 60f
    private var bestModeId = 0
    @Volatile private var foreground = true

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY && foreground) {
                Choreographer.getInstance().postFrameCallback {
                    window?.decorView?.context?.let { updateBestMode(it) }
                    applyHighRefreshMode()
                }
            }
        }
    }
    private var listenerRegistered = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!active) return
            val current = session
            if (current != null) {
                // Report a realistic within-budget work duration instead of 1.25~1.75x
                // of the frame budget, which previously misled the scheduler on 120Hz.
                current.reportActualWorkDuration((targetNanos * 0.95f).toLong())
            }
            if (System.nanoTime() < boostUntil) {
                Choreographer.getInstance().postFrameCallback(this)
            } else {
                current?.close()
                session = null
                active = false
                // Intentionally do NOT reset window frame rate here.
            }
        }
    }

    fun initialize(context: Context, window: Window? = null) {
        this.window = window ?: this.window
        if (manager == null) {
            manager = context.getSystemService(PerformanceHintManager::class.java)
        }
        updateBestMode(context)
        registerDisplayListener(context, true)
        applyHighRefreshMode()
    }

    fun setForeground(value: Boolean, window: Window? = null) {
        foreground = value
        if (window != null) this.window = window
        if (value) {
            val w = this.window
            val ctx = w?.decorView?.context
            if (ctx != null) {
                registerDisplayListener(ctx, true)
                updateBestMode(ctx)
            }
            applyHighRefreshMode()
        }
    }

    private fun registerDisplayListener(context: Context, register: Boolean) {
        val dm = context.getSystemService(DisplayManager::class.java) ?: return
        if (register && !listenerRegistered) {
            runCatching {
                dm.registerDisplayListener(displayListener, android.os.Handler(android.os.Looper.getMainLooper()))
            }
            listenerRegistered = true
        } else if (!register && listenerRegistered) {
            runCatching { dm.unregisterDisplayListener(displayListener) }
            listenerRegistered = false
        }
    }

    private fun updateBestMode(context: Context) {
        val w = window ?: return
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = w.decorView?.display ?: dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return
        val currentMode = display.mode
        val best = display.supportedModes
            .filter { mode ->
                currentMode == null ||
                    (mode.physicalWidth == currentMode.physicalWidth &&
                        mode.physicalHeight == currentMode.physicalHeight)
            }
            .maxByOrNull { it.refreshRate }
            ?: return
        maxRefreshRate = best.refreshRate.takeIf { it > 0f } ?: 60f
        bestModeId = best.modeId
        targetNanos = (1_000_000_000.0 / maxRefreshRate).toLong().coerceAtLeast(1_000_000L)
    }

    private fun applyHighRefreshMode() {
        if (!foreground) return
        val w = window ?: return
        try {
            val params = w.attributes
            val newModeId = if (bestModeId != 0) bestModeId else params.preferredDisplayModeId
            val newRefresh = if (maxRefreshRate > 0f) maxRefreshRate else params.preferredRefreshRate
            if (params.preferredDisplayModeId != newModeId || params.preferredRefreshRate != newRefresh) {
                params.preferredDisplayModeId = newModeId
                params.preferredRefreshRate = newRefresh
                w.attributes = params
            }
        } catch (_: Throwable) {
        }
    }

    fun standard(durationMs: Long = 450L) = boost(STANDARD, durationMs)

    fun elevated(durationMs: Long = 600L) = boost(ELEVATED, durationMs)

    fun critical(durationMs: Long = 900L) = boost(CRITICAL, durationMs)

    private fun boost(requestedLevel: Int, durationMs: Long) {
        val mgr = manager
        val now = System.nanoTime()
        val until = now + durationMs * 1_000_000L
        if (active) {
            if (requestedLevel >= level) {
                level = requestedLevel
                boostUntil = maxOf(boostUntil, until)
            }
            return
        }
        level = requestedLevel
        boostUntil = until
        // Ensure the persistent high-refresh window hint is applied before animation starts.
        applyHighRefreshMode()
        if (mgr != null) {
            session = runCatching {
                mgr.createHintSession(intArrayOf(Process.myTid()), targetNanos)
            }.getOrNull()
        }
        active = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }
}
