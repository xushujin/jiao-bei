package com.jiaobei.app.core.sensor

import kotlin.math.sqrt

data class ShakeConfig(
    /** Low-pass factor used to separate gravity from linear acceleration. */
    val gravityAlpha: Float = 0.80f,
    /** A single linear-acceleration peak (m/s^2) at or above this triggers a toss. */
    val triggerLinear: Float = 8.5f,
    /** A gentler acceleration still triggers when the phone is clearly rotating. */
    val gyroAssistLinear: Float = 4.5f,
    val gyroAssistVelocity: Float = 3.0f,
    /** Must fall back below this before another shake can fire. */
    val releaseLinear: Float = 3.2f,
    val cooldownNanos: Long = 1_200_000_000L,
    val maxSampleGapNanos: Long = 250_000_000L,
)

/**
 * Detects a deliberate phone shake from acceleration + optional gyroscope samples.
 *
 * A single firm flick is enough to trigger (no two-peak requirement), and the gyroscope is
 * an optional assist rather than a hard gate: phones without a gyroscope still work because
 * the accelerometer always drives detection. A release hysteresis and cooldown prevent one
 * gesture from firing repeatedly.
 */
class ShakeDetector(
    private val config: ShakeConfig = ShakeConfig(),
) {
    private val gravity = FloatArray(3)
    private var initialized = false
    private var lastTimestampNanos = 0L
    private var armed = true
    private var cooldownUntilNanos = 0L

    fun reset() {
        initialized = false
        lastTimestampNanos = 0L
        armed = true
        cooldownUntilNanos = 0L
        gravity.fill(0f)
    }

    fun onSample(
        accelX: Float,
        accelY: Float,
        accelZ: Float,
        gyroX: Float,
        gyroY: Float,
        gyroZ: Float,
        timestampNanos: Long,
    ): Boolean {
        if (!initialized) {
            gravity[0] = accelX
            gravity[1] = accelY
            gravity[2] = accelZ
            initialized = true
            lastTimestampNanos = timestampNanos
            return false
        }

        val delta = timestampNanos - lastTimestampNanos
        if (delta <= 0L || delta > config.maxSampleGapNanos) {
            // A long pause means the gesture ended; rebaseline gravity without inventing peaks.
            // Stay disarmed until the filtered linear acceleration settles, otherwise a transient
            // spike on resume would make the following resting sample look like a huge flick.
            gravity[0] = accelX
            gravity[1] = accelY
            gravity[2] = accelZ
            lastTimestampNanos = timestampNanos
            cooldownUntilNanos = 0L
            armed = false
            return false
        }
        lastTimestampNanos = timestampNanos

        val alpha = config.gravityAlpha
        gravity[0] = alpha * gravity[0] + (1f - alpha) * accelX
        gravity[1] = alpha * gravity[1] + (1f - alpha) * accelY
        gravity[2] = alpha * gravity[2] + (1f - alpha) * accelZ

        if (cooldownUntilNanos != 0L) {
            if (timestampNanos < cooldownUntilNanos) return false
            cooldownUntilNanos = 0L
            // Stay disarmed until the phone actually falls below the release threshold, so one
            // long continuous shake cannot fire a second time right at the cooldown boundary.
        }

        val linearX = accelX - gravity[0]
        val linearY = accelY - gravity[1]
        val linearZ = accelZ - gravity[2]
        val linearMagnitude = sqrt(linearX * linearX + linearY * linearY + linearZ * linearZ)
        val gyroMagnitude = sqrt(gyroX * gyroX + gyroY * gyroY + gyroZ * gyroZ)

        if (!armed) {
            if (linearMagnitude <= config.releaseLinear) armed = true
            return false
        }

        val strongSwing = linearMagnitude >= config.triggerLinear ||
            (linearMagnitude >= config.gyroAssistLinear && gyroMagnitude >= config.gyroAssistVelocity)
        if (!strongSwing) return false

        armed = false
        cooldownUntilNanos = timestampNanos + config.cooldownNanos
        return true
    }
}