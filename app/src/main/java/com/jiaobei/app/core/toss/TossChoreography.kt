package com.jiaobei.app.core.toss

import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToLong
import kotlin.math.sin

/** Shared timing for the moon-block toss choreography (UI animation, sound cue, reveal). */
object TossTimeline {
    const val DURATION_MS: Long = 1800L
    const val ANTICIPATION_END: Float = 0.13f
    const val FLIGHT_END: Float = 0.66f
    const val BOUNCE_1_END: Float = 0.80f
    const val BOUNCE_2_END: Float = 0.88f

    /** Absolute time from toss start to the first strike on the altar (66% of 1800 ms). */
    const val LANDING_MS: Long = 1188L
}

/** Per-cup motion profile generated deterministically from a toss token. */
data class TossCupProfile(
    val index: Int,
    val side: Float,
    val restXDp: Float,
    val launchXDp: Float,
    val restAngleDeg: Float,
    val launchAngleDeg: Float,
    val spinDegrees: Float,
    val flipTurns: Int,
    val flightLiftDp: Float,
    val bounce1LiftDp: Float,
    val bounce2LiftDp: Float,
)

/** A sampled pose of one cup at a normalized 0..1 toss progress. */
data class TossCupPose(
    val xDp: Float,
    val liftDp: Float,
    val rotationZDeg: Float,
    val rotationXDeg: Float,
    val facingFront: Boolean,
    val scaleX: Float,
    val scaleY: Float,
    val heightNorm: Float,
    val squash: Float,
)

/** One dust mote kicked up at landing or a rebound. */
data class DustParticle(
    val cupIndex: Int,
    val startPhase: Float,
    val lifePhase: Float,
    val angleRad: Float,
    val speedDp: Float,
    val radiusDp: Float,
    val tone: Int,
)

/**
 * Pure-Kotlin choreography for the two-cup toss:
 * gather/tilt back -> varied launch -> end-over-end flip + z spin + arc -> impact squash,
 * rebound, micro-bounce and damped settle. Kept free of Android/Compose types for unit tests.
 */
object TossChoreography {
    private const val TWO_PI: Float = (PI * 2.0).toFloat()

    fun profile(index: Int, token: Int): TossCupProfile {
        val random = Random(token.toLong() * 7919L + index * 104729L + 37L)
        val side = if (index == 0) -1f else 1f
        val restX = side * (7f + random.nextFloat() * 4f)
        val launchX = -side * (30f + random.nextFloat() * 8f)
        val restAngle = side * (3.5f + random.nextFloat() * 3.5f)
        val launchAngle = restAngle + side * (34f + random.nextFloat() * 18f)
        val spinMagnitude = if (random.nextInt(4) == 0) 720f else 360f
        val spinDirection = if (random.nextBoolean()) 1f else -1f
        return TossCupProfile(
            index = index,
            side = side,
            restXDp = restX,
            launchXDp = launchX,
            restAngleDeg = restAngle,
            launchAngleDeg = launchAngle,
            spinDegrees = spinMagnitude * spinDirection,
            flipTurns = 2 + random.nextInt(3),
            flightLiftDp = 66f + random.nextFloat() * 16f,
            bounce1LiftDp = 18f + random.nextFloat() * 12f,
            bounce2LiftDp = 4f + random.nextFloat() * 4f,
        )
    }

    fun pose(profile: TossCupProfile, rawProgress: Float): TossCupPose {
        val p = rawProgress.coerceIn(0f, 1f)
        var x = profile.restXDp
        var lift = 0f
        var rotationZ = profile.restAngleDeg
        var rotationX = 0f
        var flip = 0f
        var heightNorm = 0f
        var squash = 0f
        var scaleX = 1f
        var scaleY = 1f
        var facingFront = true

        when {
            p < TossTimeline.ANTICIPATION_END -> {
                val a = p / TossTimeline.ANTICIPATION_END
                val eased = smoothStep(a)
                val crouch = sin(a * PI).toFloat()
                x = lerp(profile.restXDp, profile.launchXDp, eased)
                rotationZ = lerp(profile.restAngleDeg, profile.launchAngleDeg, eased)
                scaleX = 1f + 0.07f * crouch
                scaleY = 1f - 0.13f * crouch
                squash = 0.10f * crouch
            }

            p < TossTimeline.FLIGHT_END -> {
                val span = TossTimeline.FLIGHT_END - TossTimeline.ANTICIPATION_END
                val f = ((p - TossTimeline.ANTICIPATION_END) / span).coerceIn(0f, 1f)
                val easeOut = 1f - (1f - f) * (1f - f)
                val arc = 4f * f * (1f - f)
                x = lerp(profile.launchXDp, profile.restXDp, easeOut) +
                    profile.side * sin(f * PI).toFloat() * 6f
                lift = profile.flightLiftDp * arc
                heightNorm = arc
                flip = profile.flipTurns * TWO_PI * f
                facingFront = cos(flip) >= 0f
                val spinEase = smoothStep(f)
                rotationZ = lerp(profile.launchAngleDeg, profile.restAngleDeg, spinEase) +
                    profile.spinDegrees * spinEase +
                    sin(f * PI * 3f).toFloat() * 5f * (1f - f)
                rotationX = sin(flip) * 9f
                val grow = sin(f * PI).toFloat()
                scaleX = 1f + 0.09f * grow
                scaleY = 1f + 0.09f * grow
            }

            else -> {
                flip = profile.flipTurns * TWO_PI
                facingFront = cos(flip) >= 0f
                val settle = ((p - TossTimeline.FLIGHT_END) / (1f - TossTimeline.FLIGHT_END))
                    .coerceIn(0f, 1f)
                x = profile.restXDp +
                    profile.side * sin(settle * PI * 2f).toFloat() * (1f - settle) * 2.2f
                when {
                    p < TossTimeline.BOUNCE_1_END -> {
                        val span = TossTimeline.BOUNCE_1_END - TossTimeline.FLIGHT_END
                        val b = ((p - TossTimeline.FLIGHT_END) / span).coerceIn(0f, 1f)
                        lift = profile.bounce1LiftDp * 4f * b * (1f - b)
                        heightNorm = (lift / profile.flightLiftDp).coerceIn(0f, 0.5f)
                        rotationX = -sin(b * PI).toFloat() * 7f
                        rotationZ = profile.restAngleDeg + profile.side * sin(b * PI).toFloat() * 4f
                    }

                    p < TossTimeline.BOUNCE_2_END -> {
                        val span = TossTimeline.BOUNCE_2_END - TossTimeline.BOUNCE_1_END
                        val b = ((p - TossTimeline.BOUNCE_1_END) / span).coerceIn(0f, 1f)
                        lift = profile.bounce2LiftDp * 4f * b * (1f - b)
                        heightNorm = (lift / profile.flightLiftDp).coerceIn(0f, 0.2f)
                        rotationZ = profile.restAngleDeg +
                            profile.side * sin(b * PI * 1.5f).toFloat() * 2f
                    }

                    else -> {
                        val span = 1f - TossTimeline.BOUNCE_2_END
                        val s = ((p - TossTimeline.BOUNCE_2_END) / span).coerceIn(0f, 1f)
                        rotationZ = profile.restAngleDeg +
                            sin(s * PI * 4f).toFloat() * (1f - s) * (1f - s) * 3.5f
                    }
                }
                squash = impact(p, TossTimeline.FLIGHT_END, 0.20f) +
                    impact(p, TossTimeline.BOUNCE_1_END, 0.12f) +
                    impact(p, TossTimeline.BOUNCE_2_END, 0.06f)
                scaleX = 1f + squash * 0.55f
                scaleY = 1f - squash
            }
        }

        if (p >= TossTimeline.ANTICIPATION_END && p < TossTimeline.FLIGHT_END) {
            scaleY *= abs(cos(flip)).coerceAtLeast(0.12f)
        }

        return TossCupPose(
            xDp = x,
            liftDp = lift,
            rotationZDeg = rotationZ,
            rotationXDeg = rotationX,
            facingFront = facingFront,
            scaleX = scaleX,
            scaleY = scaleY,
            heightNorm = heightNorm,
            squash = squash,
        )
    }

    fun dustParticles(token: Int): List<DustParticle> {
        val random = Random(token.toLong() * 3571L + 99L)
        val particles = ArrayList<DustParticle>(22)
        for (cup in 0..1) {
            repeat(11) { i ->
                val startPhase = when {
                    i < 6 -> TossTimeline.FLIGHT_END
                    i < 9 -> TossTimeline.BOUNCE_1_END
                    else -> TossTimeline.BOUNCE_2_END
                }
                particles += DustParticle(
                    cupIndex = cup,
                    startPhase = startPhase,
                    lifePhase = 0.055f + random.nextFloat() * 0.045f,
                    angleRad = (PI * (0.12 + random.nextDouble() * 0.76)).toFloat(),
                    speedDp = 18f + random.nextFloat() * 26f,
                    radiusDp = 1.3f + random.nextFloat() * 2.1f,
                    tone = random.nextInt(3),
                )
            }
        }
        return particles
    }

    /** Verifies the landing timestamp constant against the phase table. */
    fun landingMsFromPhases(): Long = (TossTimeline.DURATION_MS * TossTimeline.FLIGHT_END).roundToLong()

    private fun impact(progress: Float, center: Float, strength: Float): Float {
        val d = ((progress - center) / 0.022f).toDouble()
        return (strength * exp(-(d * d))).toFloat()
    }

    private fun smoothStep(t: Float): Float = t * t * (3f - 2f * t)

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}