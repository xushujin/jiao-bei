package com.jiaobei.app.core.sensor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShakeDetectorTest {

    private class Stream {
        val detector = ShakeDetector()
        var now = 0L
        var triggered = 0

        fun rest(durationMs: Long, stepMs: Long = 20) {
            var remaining = durationMs
            while (remaining > 0) {
                now += stepMs * 1_000_000L
                if (detector.onSample(0f, 9.81f, 0f, 0f, 0f, 0f, now)) triggered += 1
                remaining -= stepMs
            }
        }

        /** One firm flick sample at the current timestamp + step. */
        fun flick(stepMs: Long = 20, gyro: Float = 0f): Boolean {
            now += stepMs * 1_000_000L
            val fired = detector.onSample(24f, 9.81f, 0f, gyro, 0f, 0f, now)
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
    fun `a single firm flick triggers immediately without gyroscope`() {
        val stream = Stream()
        stream.rest(200)
        assertTrue(stream.flick(gyro = 0f))
        assertEquals(1, stream.triggered)
    }

    @Test
    fun `a gentle acceleration alone stays below the trigger threshold`() {
        val detector = ShakeDetector()
        var fired = 0
        var time = 0L
        detector.onSample(0f, 9.81f, 0f, 0f, 0f, 0f, time)
        repeat(10) {
            time += 20_000_000L
            // Peak linear magnitude is 6.0 m/s^2: below triggerLinear (8.5) without gyro assist.
            if (detector.onSample(7.5f, 9.81f, 0f, 0f, 0f, 0f, time)) fired += 1
        }
        assertEquals(0, fired)
    }

    @Test
    fun `strong gyro rotation lets a gentler flick trigger`() {
        val detector = ShakeDetector()
        var fired = 0
        var time = 0L
        detector.onSample(0f, 9.81f, 0f, 0f, 0f, 0f, time)
        time += 20_000_000L
        // Linear magnitude 4.8 (>= 4.5) with gyro 3.5 rad/s (>= 3.0).
        if (detector.onSample(6f, 9.81f, 0f, 0f, 0f, 3.5f, time)) fired += 1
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
    fun `one continuous shake fires only once even past the cooldown boundary`() {
        val detector = ShakeDetector()
        var time = 0L
        var fired = 0
        detector.onSample(0f, 9.81f, 0f, 0f, 0f, 0f, time)
        // 2.4 seconds of sustained strong acceleration: crosses the 1.2 s cooldown while still high.
        repeat(120) {
            time += 20_000_000L
            if (detector.onSample(24f, 9.81f, 0f, 0f, 0f, 0f, time)) fired += 1
        }
        assertEquals(1, fired)
    }

    @Test
    fun `cooldown suppresses rapid retrigger then re-arms after release`() {
        val stream = Stream()
        stream.rest(200)
        assertTrue(stream.flick())
        assertEquals(1, stream.triggered)

        // Release and try again inside the 1.2 s cooldown: ignored.
        stream.rest(100)
        assertFalse(stream.flick())
        assertEquals(1, stream.triggered)

        // Release past the cooldown, then a fresh flick fires again.
        stream.rest(1_300)
        assertTrue(stream.flick())
        assertEquals(2, stream.triggered)
    }

    @Test
    fun `long sensor gap rebaselines gravity and does not fire by itself`() {
        val stream = Stream()
        stream.rest(200)
        // No samples for 2 seconds (sensor paused / app backgrounded).
        stream.now += 2_000_000_000L
        assertFalse(stream.flick())
        assertEquals(0, stream.triggered)

        // After the gravity filter settles back to rest, a normal flick still works.
        stream.rest(240)
        assertTrue(stream.flick())
        assertEquals(1, stream.triggered)
    }

    @Test
    fun `reset clears cooldown and rebaselines the detector`() {
        val stream = Stream()
        stream.rest(200)
        assertTrue(stream.flick())
        assertEquals(1, stream.triggered)

        stream.detector.reset()
        stream.rest(40)
        assertTrue(stream.flick())
        assertEquals(2, stream.triggered)
    }
}