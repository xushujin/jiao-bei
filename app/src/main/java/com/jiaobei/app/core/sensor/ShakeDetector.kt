package com.jiaobei.app.core.sensor

import kotlin.math.abs
import kotlin.math.sqrt

data class ShakeConfig(
    /** Low-pass factor used to separate gravity from linear acceleration while near rest. */
    val gravityAlpha: Float = 0.80f,
    /**
     * Only refresh the gravity direction when total acceleration is within this tolerance
     * (m/s^2) of standard gravity. Strong flicks freeze the reference so a sideways flick
     * cannot rotate the estimate and masquerade as vertical acceleration.
     */
    val gravityUpdateTolerance: Float = 1.5f,
    /** A single vertical (up/down) linear-acceleration peak (m/s^2) at or above this triggers a toss. */
    val triggerLinear: Float = 8.5f,
    /** A gentler vertical acceleration still triggers when the phone is clearly rotating. */
    val gyroAssistLinear: Float = 4.5f,
    val gyroAssistVelocity: Float = 3.0f,
    /** Vertical (along gravity) acceleration must exceed horizontal acceleration by this ratio. */
    val verticalDominanceRatio: Float = 1.5f,
    /** Must fall back below this before another shake can fire. */
    val releaseLinear: Float = 3.2f,
    val cooldownNanos: Long = 1_200_000_000L,
    val maxSampleGapNanos: Long = 250_000_000L,
)

/**
 * Detects a deliberate vertical (up/down) phone shake from acceleration + optional gyroscope samples.
 *
 * Linear acceleration is projected onto the current gravity direction:
 * - vertical shaking is parallel to gravity (up/down in the real world),
 * - left/right or forward/back shaking is perpendicular to gravity and never triggers,
 * - gyroscope assist can only lower the vertical acceleration threshold; it cannot bypass the
 *   vertical-dominance gate.
 *
 * The gravity direction is only refreshed when the total acceleration magnitude is close to
 * standard gravity, so the shake itself does not pollute the reference vector. A single firm
 * vertical flick is enough to trigger; release hysteresis and cooldown prevent repeated fires.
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

        val totalMagnitude = sqrt(accelX * accelX + accelY * accelY + accelZ * accelZ)
        if (abs(totalMagnitude - STANDARD_GRAVITY) <= config.gravityUpdateTolerance) {
            val alpha = config.gravityAlpha
            gravity[0] = alpha * gravity[0] + (1f - alpha) * accelX
            gravity[1] = alpha * gravity[1] + (1f - alpha) * accelY
            gravity[2] = alpha * gravity[2] + (1f - alpha) * accelZ
        }

        if (cooldownUntilNanos != 0L) {
            if (timestampNanos < cooldownUntilNanos) return false
            cooldownUntilNanos = 0L
            // Stay disarmed until the phone actually falls below the release threshold, so one
            // long continuous shake cannot fire a second time right at the cooldown boundary.
        }

        val linearX = accelX - gravity[0]
        val linearY = accelY - gravity[1]
        val linearZ = accelZ - gravity[2]
        val linearMagnitudeSq = linearX * linearX + linearY * linearY + linearZ * linearZ
        val linearMagnitude = sqrt(linearMagnitudeSq)
        val gyroMagnitude = sqrt(gyroX * gyroX + gyroY * gyroY + gyroZ * gyroZ)

        if (!armed) {
            if (linearMagnitude <= config.releaseLinear) armed = true
            return false
        }

        val gravityMagnitudeSq =
            gravity[0] * gravity[0] + gravity[1] * gravity[1] + gravity[2] * gravity[2]
        if (gravityMagnitudeSq < MIN_GRAVITY_SQ) return false
        val gravityMagnitude = sqrt(gravityMagnitudeSq)

        // Signed component of linear acceleration along gravity (positive = up or down).
        val verticalSigned =
            (linearX * gravity[0] + linearY * gravity[1] + linearZ * gravity[2]) / gravityMagnitude
        val verticalMagnitude = abs(verticalSigned)
        val horizontalMagnitudeSq =
            (linearMagnitudeSq - verticalSigned * verticalSigned).coerceAtLeast(0f)
        val horizontalMagnitude = sqrt(horizontalMagnitudeSq)

        // Must be predominantly vertical: a pure sideways shake has vertical ≈ 0 and is rejected.
        if (verticalMagnitude < horizontalMagnitude * config.verticalDominanceRatio) return false

        val strongVerticalSwing = verticalMagnitude >= config.triggerLinear ||
            (verticalMagnitude >= config.gyroAssistLinear &&
                gyroMagnitude >= config.gyroAssistVelocity)
        if (!strongVerticalSwing) return false

        armed = false
        cooldownUntilNanos = timestampNanos + config.cooldownNanos
        return true
    }

    private companion object {
        const val STANDARD_GRAVITY = 9.80665f
        const val MIN_GRAVITY_SQ = 1e-4f
    }
}
