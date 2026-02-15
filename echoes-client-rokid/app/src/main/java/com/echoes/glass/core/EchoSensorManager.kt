package com.echoes.glass.core

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.abs

/**
 * EchoSensorManager — The Gaze Detector of Echoes
 *
 * Monitors gyroscope data to detect when the user's head is stable
 * (i.e., they are "looking" at something). Triggers a callback
 * after the head remains still for a configurable duration.
 */
class EchoSensorManager(context: Context) : SensorEventListener {

    companion object {
        private const val TAG = "EchoSensorManager"

        // Threshold for considering the head "stable" (rad/s)
        private const val STABILITY_THRESHOLD = 0.15f

        // Duration head must be stable to trigger (ms)
        private const val STABLE_DURATION_MS = 2000L
    }

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gyroscope: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private var isRegistered = false
    private var stableStartTime: Long = 0L
    private var currentlyStable = false
    private var hasTriggered = false

    // Callback when gaze is detected (head stable for STABLE_DURATION_MS)
    var onGazeDetected: (() -> Unit)? = null

    /**
     * Start listening to gyroscope events.
     */
    fun start() {
        if (gyroscope == null) {
            Log.w(TAG, "⚠️ No gyroscope sensor available — gaze detection disabled")
            return
        }

        if (!isRegistered) {
            sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_UI)
            isRegistered = true
            Log.i(TAG, "✅ Gyroscope listener registered")
        }
    }

    /**
     * Stop listening to sensor events.
     */
    fun stop() {
        if (isRegistered) {
            sensorManager.unregisterListener(this)
            isRegistered = false
            Log.i(TAG, "Gyroscope listener unregistered")
        }
    }

    /**
     * Check if the head is currently stable.
     */
    fun isStable(): Boolean = currentlyStable

    /**
     * Reset the trigger state so it can fire again.
     */
    fun resetTrigger() {
        hasTriggered = false
        stableStartTime = 0L
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_GYROSCOPE) return

        // Gyroscope values: rotation rate around x, y, z axes (rad/s)
        val rotX = abs(event.values[0])
        val rotY = abs(event.values[1])
        val rotZ = abs(event.values[2])

        val isNowStable = rotX < STABILITY_THRESHOLD
                && rotY < STABILITY_THRESHOLD
                && rotZ < STABILITY_THRESHOLD

        if (isNowStable) {
            if (!currentlyStable) {
                // Just became stable
                stableStartTime = System.currentTimeMillis()
                currentlyStable = true
            }

            // Check if stable long enough to trigger
            val elapsed = System.currentTimeMillis() - stableStartTime
            if (elapsed >= STABLE_DURATION_MS && !hasTriggered) {
                hasTriggered = true
                Log.i(TAG, "👁️ Gaze detected! Head stable for ${elapsed}ms")
                onGazeDetected?.invoke()
            }
        } else {
            // Head moved — reset
            currentlyStable = false
            stableStartTime = 0L
            hasTriggered = false
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not used
    }
}
