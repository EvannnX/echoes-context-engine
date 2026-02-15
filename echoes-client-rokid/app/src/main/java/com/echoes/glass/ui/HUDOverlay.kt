package com.echoes.glass.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * HUDOverlay — The AR Visual Layer of Echoes
 *
 * A custom View that renders:
 * 1. A central crosshair (gaze indicator)
 * 2. A bottom subtitle bar with semi-transparent background
 *
 * Designed to be overlaid on top of the camera preview
 * with a transparent activity background.
 */
class HUDOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // --- Crosshair ---
    private val crosshairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#88FFFFFF")  // Semi-transparent white
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }
    private val crosshairActivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF4CAF50")  // Green when stable/active
        strokeWidth = 3f
        style = Paint.Style.STROKE
    }
    private val crosshairRadius = 20f

    // --- Subtitle bar ---
    private val subtitleBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#AA000000")  // Semi-transparent black
        style = Paint.Style.FILL
    }
    private val subtitleTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }

    // --- State ---
    var isGazeActive: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    var subtitleText: String = ""
        set(value) {
            field = value
            invalidate()
        }

    var showCrosshair: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    // --- Status indicator ---
    private val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 18f
        textAlign = Paint.Align.RIGHT
    }
    var statusText: String = "Disconnected"
        set(value) {
            field = value
            invalidate()
        }
    var isServerConnected: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val cx = width / 2f
        val cy = height / 2f

        // 1. Draw crosshair at center
        if (showCrosshair) {
            val paint = if (isGazeActive) crosshairActivePaint else crosshairPaint

            // Outer circle
            canvas.drawCircle(cx, cy, crosshairRadius, paint)

            // Cross lines
            val lineLen = crosshairRadius * 1.5f
            canvas.drawLine(cx - lineLen, cy, cx - crosshairRadius * 0.5f, cy, paint)
            canvas.drawLine(cx + crosshairRadius * 0.5f, cy, cx + lineLen, cy, paint)
            canvas.drawLine(cx, cy - lineLen, cx, cy - crosshairRadius * 0.5f, paint)
            canvas.drawLine(cx, cy + crosshairRadius * 0.5f, cx, cy + lineLen, paint)
        }

        // 2. Draw subtitle bar at bottom
        if (subtitleText.isNotEmpty()) {
            val barHeight = 80f
            val barTop = height - barHeight
            val barRect = RectF(0f, barTop, width.toFloat(), height.toFloat())

            canvas.drawRoundRect(barRect, 0f, 0f, subtitleBgPaint)

            // Draw text centered in the bar
            val textY = barTop + barHeight / 2f + subtitleTextPaint.textSize / 3f
            canvas.drawText(subtitleText, cx, textY, subtitleTextPaint)
        }

        // 3. Draw connection status indicator (top-right)
        statusPaint.color = if (isServerConnected) Color.parseColor("#4CAF50") else Color.parseColor("#FF5252")
        val statusY = 30f
        val statusX = width - 20f

        // Status dot
        canvas.drawCircle(statusX - statusPaint.measureText(statusText) - 15f, statusY - 5f, 6f, statusPaint)
        canvas.drawText(statusText, statusX, statusY, statusPaint)
    }
}
