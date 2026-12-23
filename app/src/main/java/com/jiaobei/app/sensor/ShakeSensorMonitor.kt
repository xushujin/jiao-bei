package com.jiaobei.app.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.jiaobei.app.core.sensor.ShakeDetector

sealed interface ShakeSensorStatus {
    data object Available : ShakeSensorStatus
    data class Unavailable(val reason: String) : ShakeSensorStatus
}

/**
 * Wraps Android's SensorManager and feeds accelerometer samples (with optional gyroscope
 * assist) into [ShakeDetector]. The accelerometer is required; the gyroscope is best-effort.
 * Only vertical (up/down) shakes trigger a toss; sideways shakes are ignored by the detector.
 * Sensors need no runtime permission; without an accelerometer the caller falls back to the
 * manual toss button.
 */
class ShakeSensorMonitor(context: Context) {
    private val sensorManager: SensorManager? =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val detector = ShakeDetector()

    private var gyroValues: FloatArray? = null
    private var listening = false
    private var onShake: (() -> Unit)? = null

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val values = event.values
            if (values.size < 3) return
            when (event.sensor.type) {
                Sensor.TYPE_GYROSCOPE -> {
                    gyroValues = floatArrayOf(values[0], values[1], values[2])
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    // Always drive the detector from accelerometer events so timestamps are
                    // monotonic for the main sensor; gyro values are just an optional assist.
                    val gyro = gyroValues
                    val triggered = detector.onSample(
                        accelX = values[0],
                        accelY = values[1],
                        accelZ = values[2],
                        gyroX = gyro?.get(0) ?: 0f,
                        gyroY = gyro?.get(1) ?: 0f,
                        gyroZ = gyro?.get(2) ?: 0f,
                        timestampNanos = event.timestamp,
                    )
                    if (triggered) onShake?.invoke()
                }
                else -> Unit
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun availability(): ShakeSensorStatus {
        if (sensorManager == null) return ShakeSensorStatus.Unavailable("设备不支持传感器服务")
        if (accelerometer == null) return ShakeSensorStatus.Unavailable("未检测到加速度计")
        return ShakeSensorStatus.Available
    }

    /** Registers the accelerometer (required) and gyroscope (optional). */
    fun start(onShake: () -> Unit): ShakeSensorStatus {
        val manager = sensorManager ?: return ShakeSensorStatus.Unavailable("设备不支持传感器服务")
        val accel = accelerometer ?: return ShakeSensorStatus.Unavailable("未检测到加速度计")
        this.onShake = onShake
        if (listening) return ShakeSensorStatus.Available

        detector.reset()
        gyroValues = null
        val accelRegistered = manager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        if (!accelRegistered) {
            this.onShake = null
            return ShakeSensorStatus.Unavailable("加速度计注册失败")
        }
        // Gyroscope is optional: register if available, ignore failure, never block shaking.
        gyroscope?.let { gyro ->
            try {
                manager.registerListener(listener, gyro, SensorManager.SENSOR_DELAY_GAME)
            } catch (_: RuntimeException) {
                // Gyroscope is optional; accelerometer-only shaking still works.
            }
        }
        listening = true
        return ShakeSensorStatus.Available
    }

    fun stop() {
        if (listening) {
            sensorManager?.unregisterListener(listener)
            listening = false
        }
        detector.reset()
        onShake = null
        gyroValues = null
    }
}