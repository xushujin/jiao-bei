package com.jiaobei.app.core.toss

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TossChoreographyTest {

    @Test
    fun `landing timestamp matches the flight phase boundary`() {
        assertEquals(1800L, TossTimeline.DURATION_MS)
        assertEquals(1188L, TossTimeline.LANDING_MS)
        assertEquals(TossTimeline.LANDING_MS, TossChoreography.landingMsFromPhases())
    }

    @Test
    fun `profiles are deterministic but vary by cup and toss token`() {
        val left = TossChoreography.profile(0, 5)
        val right = TossChoreography.profile(1, 5)
        assertEquals(left, TossChoreography.profile(0, 5))
        assertEquals(-1f, left.side)
        assertEquals(1f, right.side)
        assertNotEquals(left, right)
        assertTrue(left.flightLiftDp in 66f..82f)
        assertTrue(left.flipTurns in 2..4)
        assertTrue(right.flipTurns in 2..4)
        assertTrue(abs(left.spinDegrees) == 360f || abs(left.spinDegrees) == 720f)

        val lifts = (1..12).map { TossChoreography.profile(0, it).flightLiftDp }
        assertTrue("toss tokens should vary trajectories", lifts.distinct().size >= 2)
        assertNotEquals(TossChoreography.profile(0, 3), TossChoreography.profile(0, 4))
    }

    @Test
    fun `pose starts from and settles back to a resting upright cup`() {
        for (index in 0..1) {
            val profile = TossChoreography.profile(index, 7)
            val start = TossChoreography.pose(profile, 0f)
            val end = TossChoreography.pose(profile, 1f)

            assertEquals(profile.restXDp, start.xDp, 0.001f)
            assertEquals(profile.restXDp, end.xDp, 0.001f)
            assertEquals(profile.restAngleDeg, start.rotationZDeg, 0.001f)
            assertEquals(profile.restAngleDeg, end.rotationZDeg, 0.001f)
            assertEquals(0f, start.liftDp, 0.001f)
            assertEquals(0f, end.liftDp, 0.001f)
            assertTrue(start.facingFront)
            assertTrue(end.facingFront)
            assertEquals(1f, start.scaleX, 0.001f)
            assertEquals(1f, start.scaleY, 0.001f)
            assertEquals(1f, end.scaleX, 0.001f)
            assertEquals(1f, end.scaleY, 0.001f)
            assertTrue(abs(end.squash) < 0.001f)
        }
    }

    @Test
    fun `anticipation gathers the cup toward center and tilts it back`() {
        val profile = TossChoreography.profile(0, 9)
        val mid = TossChoreography.pose(profile, TossTimeline.ANTICIPATION_END / 2f)
        assertEquals((profile.restXDp + profile.launchXDp) / 2f, mid.xDp, 0.01f)
        assertTrue(abs(mid.rotationZDeg) > abs(profile.restAngleDeg))
        assertTrue(mid.scaleY < 1f)
        assertTrue(mid.scaleX > 1f)
        assertEquals(0f, mid.liftDp, 0.001f)
    }

    @Test
    fun `flight lifts the cup to the profile peak and flips faces`() {
        val profile = TossChoreography.profile(0, 11)
        val span = TossTimeline.FLIGHT_END - TossTimeline.ANTICIPATION_END
        val apex = TossChoreography.pose(profile, TossTimeline.ANTICIPATION_END + span / 2f)
        assertEquals(profile.flightLiftDp, apex.liftDp, 0.01f)
        assertEquals(1f, apex.heightNorm, 0.001f)
        assertTrue(apex.scaleX > 1f)

        var sawFront = false
        var sawBack = false
        for (step in 0..100) {
            val progress = TossTimeline.ANTICIPATION_END + span * step / 100f
            val pose = TossChoreography.pose(profile, progress)
            if (pose.facingFront) sawFront = true else sawBack = true
        }
        assertTrue("cup should show its rest face during part of the flight", sawFront)
        assertTrue("cup should flip to the opposite face mid-flight", sawBack)
    }

    @Test
    fun `landing triggers squash then rebound and stays upright through settle`() {
        val profile = TossChoreography.profile(1, 13)
        val impactPose = TossChoreography.pose(profile, TossTimeline.FLIGHT_END)
        assertTrue(impactPose.squash > 0.15f)
        assertTrue(impactPose.scaleY < 1f)
        assertTrue(impactPose.scaleX > 1f)

        val bounceMid = (TossTimeline.FLIGHT_END + TossTimeline.BOUNCE_1_END) / 2f
        val bouncePose = TossChoreography.pose(profile, bounceMid)
        assertEquals(profile.bounce1LiftDp, bouncePose.liftDp, 0.01f)
        assertTrue(bouncePose.heightNorm > 0f)

        for (step in 0..60) {
            val progress = TossTimeline.FLIGHT_END +
                (1f - TossTimeline.FLIGHT_END) * step / 60f
            assertTrue(
                "settled cup must keep its final face",
                TossChoreography.pose(profile, progress).facingFront,
            )
        }
    }

    @Test
    fun `dust particles are deterministic and cover both cups and all impact stages`() {
        val first = TossChoreography.dustParticles(21)
        val second = TossChoreography.dustParticles(21)
        assertEquals(first, second)
        assertEquals(22, first.size)
        assertEquals(setOf(0, 1), first.map { it.cupIndex }.toSet())
        val stages = first.map { it.startPhase }.toSet()
        assertTrue(TossTimeline.FLIGHT_END in stages)
        assertTrue(TossTimeline.BOUNCE_1_END in stages)
        assertTrue(TossTimeline.BOUNCE_2_END in stages)
        assertTrue(first.all { it.lifePhase > 0f && it.speedDp > 0f && it.radiusDp > 0f })
        assertTrue(first.any { it.angleRad > 1.2f && it.angleRad < 2.0f })
        assertFalse(first.all { it.tone == first.first().tone })
    }
}