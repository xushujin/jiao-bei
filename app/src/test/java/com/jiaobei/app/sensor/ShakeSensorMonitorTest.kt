package com.jiaobei.app.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.SensorBuilder
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowSensorManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ShakeSensorMonitorTest {

    private lateinit var context: Context
    private lateinit var sensorManager: SensorManager
    private lateinit var shadow: ShadowSensorManager

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        sensorManager = context.getSystemService(SensorManager::class.java)
        shadow = shadowOf(sensorManager)
        ShadowSensorManager.reset()
    }

    private fun accelerometer(): Sensor =
        SensorBuilder.newBuilder()
            .setType(Sensor.TYPE_ACCELEROMETER)
            .setName("test-accelerometer")
            .setMaximumRange(40f)
            .setMinDelay(10_000)
            .build()

    private fun gyroscope(): Sensor =
        SensorBuilder.newBuilder()
            .setType(Sensor.TYPE_GYROSCOPE)
            .setName("test-gyroscope")
            .setMaximumRange(10f)
            .setMinDelay(10_000)
            .build()

    private fun send(sensor: Sensor, values: FloatArray, timestampNanos: Long) {
        val event: SensorEvent = SensorEventBuilder.newBuilder(sensor, values)
            .setTimestamp(timestampNanos)
            .build()
        shadow.sendSensorEventToListeners(event, sensor)
    }

    @Test
    fun `missing accelerometer reports unavailable and does not register anything`() {
        val monitor = ShakeSensorMonitor(context)

        val availability = monitor.availability()
        assertTrue(availability is ShakeSensorStatus.Unavailable)
        assertEquals("未检测到加速度计", (availability as ShakeSensorStatus.Unavailable).reason)

        var shakes = 0
        val started = monitor.start { shakes += 1 }
        assertTrue(started is ShakeSensorStatus.Unavailable)
        assertTrue(shadow.listeners.isEmpty())
        assertEquals(0, shakes)
    }

    @Test
    fun `accelerometer only device is available and a firm flick triggers the callback`() {
        val accel = accelerometer()
        shadow.addSensor(accel)
        val monitor = ShakeSensorMonitor(context)

        assertEquals(ShakeSensorStatus.Available, monitor.availability())

        var shakes = 0
        assertEquals(ShakeSensorStatus.Available, monitor.start { shakes += 1 })
        assertEquals(1, shadow.listeners.size)
        assertTrue(shadow.hasListener(shadow.listeners.first(), accel))

        val base = 1_000_000_000L
        send(accel, floatArrayOf(0f, 9.81f, 0f), base)
        send(accel, floatArrayOf(0f, 33.81f, 0f), base + 20_000_000L)
        assertEquals(1, shakes)

        // Repeated samples during the cooldown do not fire again.
        send(accel, floatArrayOf(0f, 33.81f, 0f), base + 40_000_000L)
        assertEquals(1, shakes)

        monitor.stop()
        assertTrue(shadow.listeners.isEmpty())
        send(accel, floatArrayOf(0f, 9.81f, 0f), base + 200_000_000L)
        send(accel, floatArrayOf(0f, 33.81f, 0f), base + 1_500_000_000L)
        assertEquals(1, shakes)
    }

    @Test
    fun `gyroscope is optional and assists a gentler flick when present`() {
        val accel = accelerometer()
        val gyro = gyroscope()
        shadow.addSensor(accel)
        shadow.addSensor(gyro)
        val monitor = ShakeSensorMonitor(context)

        var shakes = 0
        assertEquals(ShakeSensorStatus.Available, monitor.start { shakes += 1 })
        assertEquals(1, shadow.listeners.size)
        val listener = shadow.listeners.first()
        assertTrue(shadow.hasListener(listener, accel))
        assertTrue(shadow.hasListener(listener, gyro))

        val base = 2_000_000_000L
        send(accel, floatArrayOf(0f, 9.81f, 0f), base)
        send(gyro, floatArrayOf(0f, 0f, 3.5f), base + 10_000_000L)
        send(accel, floatArrayOf(0f, 14.61f, 0f), base + 20_000_000L)
        assertEquals(1, shakes)

        monitor.stop()
        assertEquals(0, shadow.listeners.size)
    }

    @Test
    fun `horizontal left-right flick does not trigger even with gyroscope`() {
        val accel = accelerometer()
        val gyro = gyroscope()
        shadow.addSensor(accel)
        shadow.addSensor(gyro)
        val monitor = ShakeSensorMonitor(context)

        var shakes = 0
        assertEquals(ShakeSensorStatus.Available, monitor.start { shakes += 1 })
        val base = 3_000_000_000L
        send(accel, floatArrayOf(0f, 9.81f, 0f), base)
        send(gyro, floatArrayOf(0f, 0f, 5f), base + 10_000_000L)
        send(accel, floatArrayOf(24f, 9.81f, 0f), base + 20_000_000L)
        assertEquals(0, shakes)

        send(accel, floatArrayOf(0f, 33.81f, 0f), base + 40_000_000L)
        assertEquals(1, shakes)
        monitor.stop()
    }

    @Test
    fun `registration failure degrades to unavailable for the manual fallback`() {
        shadow.addSensor(accelerometer())
        shadow.setForceListenersToFail(true)
        val monitor = ShakeSensorMonitor(context)

        val result = monitor.start { }
        assertTrue(result is ShakeSensorStatus.Unavailable)
        assertEquals("加速度计注册失败", (result as ShakeSensorStatus.Unavailable).reason)
        monitor.stop()
        assertTrue(shadow.listeners.isEmpty())
    }
}