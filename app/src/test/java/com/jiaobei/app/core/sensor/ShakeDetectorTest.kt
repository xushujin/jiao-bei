package com.jiaobei.app.core.sensor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShakeDetectorTest {

    private class Stream(
        private val restX: Float = 0f,
        private val restY: Float = 9.81f,
        private val restZ: Float = 0f,
    ) {
        val detector = ShakeDetector()
        var now = 0L
        var triggered = 0

        fun rest(durationMs: Long, stepMs: Long = 20) {
            var remaining = durationMs
            while (remaining > 0) {
                now += stepMs * 1_000_000L
                if (detector.onSample(restX, restY, restZ, 0f, 0f, 0f, now)) triggered += 1
                remaining -= stepMs
            }
        }

        /** One firm vertical flick (up/down along gravity) at the current timestamp + step. */
        fun verticalFlick(stepMs: Long = 20, gyro: Float = 0f): Boolean {
            now += stepMs * 1_000_000L
            val fired = detector.onSample(restX, restY + 24f, restZ, 0f, 0f, gyro, now)
            if (fired) triggered += 1
            return fired
        }

        /** One firm left/right flick (perpendicular to gravity) at the current timestamp + step. */
        fun horizontalFlick(stepMs: Long = 20, gyro: Float = 0f): Boolean {
            now += stepMs * 1_000_000L
            val fired = detector.onSample(restX + 24f, restY, restZ, 0f, 0f, gyro, now)
            if (fired) triggered += 1
            return fired
        }
    }

    @Test
    fun `still phone never triggers`() {
        val stream = Stream()
        stream.rest(3_000)
        assertEquals(0, stream.triggered)
    }

    @Test
    fun `first sample only initializes gravity`() {
        val detector = ShakeDetector()
        assertFalse(detector.onSample(40f, 40f, 40f, 9f, 9f, 9f, 10L))
    }

    @Test
    fun `a single firm vertical flick triggers immediately without gyroscope`() {
        val stream = Stream()
        stream.rest(200)
        assertTrue(stream.verticalFlick(gyro = 0f))
        assertEquals(1, stream.triggered)
    }

    @Test
    fun `left-right horizontal flick never triggers`() {
        val stream = Stream()
        stream.rest(200)
        assertFalse(stream.horizontalFlick())
        assertFalse(stream.horizontalFlick())
        assertEquals(0, stream.triggered)
    }

    @Test
    fun `sustained left-right shaking never triggers and does not pollute gravity`() {
        val detector = ShakeDetector()
        val time = 0L
        var now = time
        var fired = 0
        detector.onSample(0f, 9.81f, 0f, 0f, 0f, 0f, now)
        // 2.4 s of strong sideways oscillation: the gravity reference must stay vertical.
        repeat(120) {
            now += 20_000_000L
            val sideways = if (it % 2 == 0) 24f else -24f
            if (detector.onSample(sideways, 9.81f, 0f, 0f, 0f, 0f, now)) fired += 1
        }
        assertEquals(0, fired)

        // Still armed afterwards: a real vertical flick at the end must work immediately.
        now += 20_000_000L
        assertTrue(detector.onSample(0f, 33.81f, 0f, 0f, 0f, 0f, now))
    }

    @Test
    fun `horizontal flick with strong gyro rotation never triggers`() {
        val detector = ShakeDetector()
        var time = 0L
        detector.onSample(0f, 9.81f, 0f, 0f, 0f, 0f, time)
        time += 20_000_000L
        // Strong sideways acceleration plus strong rotation: directional gate still rejects it.
        assertFalse(detector.onSample(24f, 9.81f, 0f, 0f, 0f, 6f, time))
    }

    @Test
    fun `a gentle vertical acceleration alone stays below the trigger threshold`() {
        val detector = ShakeDetector()
        var fired = 0
        var time = 0L
        detector.onSample(0f, 9.81f, 0f, 0f, 0f, 0f, time)
        repeat(10) {
            time += 20_000_000L
            // Vertical linear acceleration is 6.0 m/s^2: below triggerLinear (8.5) without gyro assist.
            if (detector.onSample(0f, 15.81f, 0f, 0f, 0f, 0f, time)) fired += 1
        }
        assertEquals(0, fired)
    }

    @Test
    fun `strong gyro rotation lets a gentler vertical flick trigger`() {
        val detector = ShakeDetector()
        var fired = 0
        var time = 0L
        detector.onSample(0f, 9.81f, 0f, 0f, 0f, 0f, time)
        time += 20_000_000L
        // Vertical linear acceleration 4.8 (>= 4.5) with gyro 3.5 rad/s (>= 3.0).
        if (detector.onSample(0f, 14.61f, 0f, 0f, 0f, 3.5f, time)) fired += 1
        assertEquals(1, fired)
    }

    @Test
    fun `gyro spin without acceleration never triggers`() {
        val detector = ShakeDetector()
        var time = 0L
        var fired = 0
        repeat(120) { index ->
            time += 20_000_000L
            val spin = if (index % 12 in 4..6) 9f else 0f
            if (detector.onSample(0f, 9.81f, 0f, spin, 0f, 0f, time)) fired += 1
        }
        assertEquals(0, fired)
    }

    @Test
    fun `one continuous vertical shake fires only once even past the cooldown boundary`() {
        val detector = ShakeDetector()
        var time = 0L
        var fired = 0
        detector.onSample(0f, 9.81f, 0f, 0f, 0f, 0f, time)
        // 2.4 seconds of sustained strong vertical acceleration: crosses the 1.2 s cooldown while high.
        repeat(120) {
            time += 20_000_000L
            if (detector.onSample(0f, 33.81f, 0f, 0f, 0f, 0f, time)) fired += 1
        }
        assertEquals(1, fired)
    }

    @Test
    fun `cooldown suppresses rapid retrigger then re-arms after release`() {
        val stream = Stream()
        stream.rest(200)
        assertTrue(stream.verticalFlick())
        assertEquals(1, stream.triggered)

        // Release and try again inside the 1.2 s cooldown: ignored.
        stream.rest(100)
        assertFalse(stream.verticalFlick())
        assertEquals(1, stream.triggered)

        // Release past the cooldown, then a fresh vertical flick fires again.
        stream.rest(1_300)
        assertTrue(stream.verticalFlick())
        assertEquals(2, stream.triggered)
    }

    @Test
    fun `long sensor gap rebaselines gravity and does not fire by itself`() {
        val stream = Stream()
        stream.rest(200)
        // No samples for 2 seconds (sensor paused / app backgrounded).
        stream.now += 2_000_000_000L
        assertFalse(stream.verticalFlick())
        assertEquals(0, stream.triggered)

        // After the gravity filter settles back to rest, a normal vertical flick still works.
        stream.rest(240)
        assertTrue(stream.verticalFlick())
        assertEquals(1, stream.triggered)
    }

    @Test
    fun `reset clears cooldown and rebaselines the detector`() {
        val stream = Stream()
        stream.rest(200)
        assertTrue(stream.verticalFlick())
        assertEquals(1, stream.triggered)

        stream.detector.reset()
        stream.rest(40)
        assertTrue(stream.verticalFlick())
        assertEquals(2, stream.triggered)
    }

    @Test
    fun `tilted phone accepts vertical shake along gravity and rejects perpendicular shake`() {
        val restX = 6.9f
        val restY = 6.9f
        val vertical = Stream(restX = restX, restY = restY)
        vertical.rest(200)
        // Add 24 m/s^2 along gravity unit vector (0.707, 0.707, 0).
        assertTrue(
            vertical.detector.onSample(
                restX + 16.97f,
                restY + 16.97f,
                0f,
                0f,
                0f,
                0f,
                vertical.now + 20_000_000L,
            ),
        )

        val sideways = Stream(restX = restX, restY = restY)
        sideways.rest(200)
        // Add 24 m/s^2 perpendicular to gravity: (-0.707, 0.707, 0).
        assertFalse(sideways.horizontalFlick())
        assertFalse(
            sideways.detector.onSample(
                restX - 16.97f,
                restY + 16.97f,
                0f,
                0f,
                0f,
                0f,
                sideways.now + 20_000_000L,
            ),
        )
    }

    @Test
    fun `flat phone accepts vertical z-axis shake and rejects sideways x-axis shake`() {
        val stream = Stream(restX = 0f, restY = 0f, restZ = 9.81f)
        stream.rest(200)

        assertFalse(stream.horizontalFlick())
        assertEquals(0, stream.triggered)

        stream.now += 20_000_000L
        assertTrue(stream.detector.onSample(0f, 0f, 33.81f, 0f, 0f, 0f, stream.now))
    }
}
