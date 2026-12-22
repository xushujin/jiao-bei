package com.jiaobei.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiaobei.app.R
import com.jiaobei.app.core.divination.CupFace
import com.jiaobei.app.core.toss.DustParticle
import com.jiaobei.app.core.toss.TossChoreography
import com.jiaobei.app.core.toss.TossCupProfile
import com.jiaobei.app.core.toss.TossTimeline
import com.jiaobei.app.ui.theme.JbTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** UI animation duration; the ViewModel reveals the reading slightly after the cups settle. */
const val TOSS_ANIMATION_MS: Long = TossTimeline.DURATION_MS

/** Moment the cups first strike the altar; the HomeScreen uses it to cue clack + haptics. */
const val TOSS_LANDING_MS: Long = TossTimeline.LANDING_MS

private const val CUP_WIDTH_FRACTION = 0.74f
private const val CUP_BASE_Y_DP = 12f
private const val CUP_VISUAL_CENTER_FRACTION = 0.332f

private fun drawableFor(face: CupFace?): Int = when (face) {
    CupFace.YIN -> R.drawable.cup_yin
    CupFace.YANG, null -> R.drawable.cup_yang
}

/** Realistic photo cutout of a moon block; `face == null` shows a muted idle block. */
@Composable
fun CupArt(
    face: CupFace?,
    modifier: Modifier = Modifier,
) {
    val description = when (face) {
        CupFace.YANG -> "阳面朝上的筊杯"
        CupFace.YIN -> "阴面朝上的筊杯"
        null -> "待掷的筊杯"
    }
    val idleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.55f) })
    }
    Image(
        painter = painterResource(drawableFor(face)),
        contentDescription = description,
        modifier = modifier,
        contentScale = ContentScale.Fit,
        alpha = if (face == null) 0.78f else 1f,
        colorFilter = if (face == null) idleFilter else null,
    )
}

/** Generated lacquer-seal brand mark used in the top bar and About identity card. */
@Composable
fun BrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    corner: Dp = 13.dp,
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape(corner)
    Image(
        painter = painterResource(R.drawable.brand_logo),
        contentDescription = "筊杯应用图标",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 5.dp,
                shape = shape,
                ambientColor = p.shadow.copy(alpha = 0.45f),
                spotColor = p.shadow.copy(alpha = 0.55f),
            )
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        p.goldSoft.copy(alpha = 0.90f),
                        p.cinnabar.copy(alpha = 0.55f),
                    ),
                ),
                shape = shape,
            ),
    )
}

private fun opposite(face: CupFace): CupFace = when (face) {
    CupFace.YANG -> CupFace.YIN
    CupFace.YIN -> CupFace.YANG
}

private fun phaseLabel(progress: Float): String = when {
    progress < TossTimeline.ANTICIPATION_END -> "起势"
    progress < TossTimeline.FLIGHT_END -> "翻飞"
    progress < TossTimeline.BOUNCE_1_END -> "落台"
    progress < TossTimeline.BOUNCE_2_END -> "回弹"
    else -> "定筊"
}

private fun tossEnergy(progress: Float): Float = when {
    progress >= 1f -> 0f
    progress < TossTimeline.ANTICIPATION_END ->
        (progress / TossTimeline.ANTICIPATION_END).coerceIn(0f, 1f) * 0.55f
    progress < TossTimeline.FLIGHT_END -> {
        val f = (progress - TossTimeline.ANTICIPATION_END) /
            (TossTimeline.FLIGHT_END - TossTimeline.ANTICIPATION_END)
        sin(f * PI).toFloat().coerceIn(0f, 1f)
    }
    else -> ((1f - progress) / (1f - TossTimeline.FLIGHT_END)).coerceIn(0f, 1f) * 0.35f
}

/**
 * Two-cup altar with staged toss choreography from [TossChoreography]: gather and tilt back,
 * varied launch arcs, end-over-end flipping with z spin, motion-ghost trails, impact rings,
 * dust motes, rebound, micro-bounce and a damped settle.
 */
@Composable
fun CupStage(
    faces: List<CupFace>?,
    showFaceLabels: Boolean,
    isTossing: Boolean,
    tossToken: Int,
    hintText: String,
    hintPositive: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape(26.dp)
    val seenToken = rememberSaveable { mutableIntStateOf(tossToken) }
    val progress = remember { Animatable(if (seenToken.intValue == tossToken) 1f else 0f) }

    LaunchedEffect(tossToken) {
        if (tossToken <= 0 || tossToken == seenToken.intValue) return@LaunchedEffect
        seenToken.intValue = tossToken
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = TossTimeline.DURATION_MS.toInt(), easing = LinearEasing),
        )
    }
    val rawProgress = progress.value
    val tokenChanged = tossToken > seenToken.intValue
    val animating = tossToken > 0 && (tokenChanged || rawProgress < 1f)
    val shownProgress = if (tokenChanged) 0f else if (animating) rawProgress else 1f

    val profiles = remember(tossToken) { List(2) { TossChoreography.profile(it, tossToken) } }
    val dust = remember(tossToken) { TossChoreography.dustParticles(tossToken) }
    val poses = profiles.map { TossChoreography.pose(it, shownProgress) }

    val statusText = if (isTossing) phaseLabel(shownProgress) else if (showFaceLabels) "已落定" else "静候一问"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = p.shadow.copy(alpha = 0.45f),
                spotColor = p.shadow.copy(alpha = 0.50f),
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.surfaceRaised, p.surface, p.paperDeep.copy(alpha = 0.92f))))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        p.highlight.copy(alpha = if (p.isDark) 0.32f else 0.9f),
                        p.goldSoft.copy(alpha = 0.42f),
                    ),
                ),
                shape = shape,
            ),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height * 0.46f)
            val outer = size.minDimension * 0.40f
            drawCircle(
                color = p.gold.copy(alpha = if (p.isDark) 0.18f else 0.15f),
                radius = outer,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            drawCircle(
                color = p.gold.copy(alpha = 0.11f),
                radius = outer * 0.78f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )
            for (index in 0 until 8) {
                val angle = index * (PI / 4.0) + (PI / 8.0)
                val inner = outer * 0.88f
                val outerTick = outer * 1.04f
                drawLine(
                    color = p.gold.copy(alpha = 0.22f),
                    start = Offset(
                        center.x + cos(angle).toFloat() * inner,
                        center.y + sin(angle).toFloat() * inner,
                    ),
                    end = Offset(
                        center.x + cos(angle).toFloat() * outerTick,
                        center.y + sin(angle).toFloat() * outerTick,
                    ),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            // Altar table edge under the landing spots.
            drawLine(
                color = p.gold.copy(alpha = 0.22f),
                start = Offset(size.width * 0.10f, size.height * 0.775f),
                end = Offset(size.width * 0.90f, size.height * 0.775f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = p.gold.copy(alpha = 0.10f),
                start = Offset(size.width * 0.20f, size.height * 0.795f),
                end = Offset(size.width * 0.80f, size.height * 0.795f),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "二 筊 台",
                    color = p.inkMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = statusText,
                    color = if (showFaceLabels) p.cinnabar else p.inkMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(Modifier.height(2.dp))

            Box(modifier = Modifier.fillMaxWidth().height(236.dp)) {
                Canvas(Modifier.matchParentSize()) {
                    val halfWidth = (size.width - 2.dp.toPx()) / 2f
                    val cupSizePx = halfWidth * CUP_WIDTH_FRACTION
                    val restY = size.height / 2f + CUP_BASE_Y_DP.dp.toPx() +
                        cupSizePx * CUP_VISUAL_CENTER_FRACTION
                    val centers = listOf(
                        Offset(size.width * 0.25f + poses[0].xDp * density, restY),
                        Offset(size.width * 0.75f + poses[1].xDp * density, restY),
                    )
                    val glowCenter = Offset(size.width / 2f, size.height * 0.42f)
                    val glowRadius = size.width * 0.56f
                    val energy = if (animating || isTossing) tossEnergy(shownProgress) else 0f
                    if (energy > 0.001f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    p.gold.copy(alpha = 0.16f * energy),
                                    p.cinnabar.copy(alpha = 0.05f * energy),
                                    Color.Transparent,
                                ),
                                center = glowCenter,
                                radius = glowRadius,
                            ),
                            radius = glowRadius,
                            center = glowCenter,
                        )
                    }
                    for (index in 0..1) {
                        drawImpactRing(
                            center = centers[index],
                            progress = shownProgress,
                            start = TossTimeline.FLIGHT_END,
                            duration = 0.12f,
                            maxRadiusDp = 58f,
                            color = p.gold,
                            widthDp = 1.8f,
                        )
                        drawImpactRing(
                            center = centers[index],
                            progress = shownProgress,
                            start = TossTimeline.BOUNCE_1_END,
                            duration = 0.085f,
                            maxRadiusDp = 38f,
                            color = p.cinnabar,
                            widthDp = 1.4f,
                        )
                        drawImpactRing(
                            center = centers[index],
                            progress = shownProgress,
                            start = TossTimeline.BOUNCE_2_END,
                            duration = 0.06f,
                            maxRadiusDp = 24f,
                            color = p.goldSoft,
                            widthDp = 1.1f,
                        )
                    }
                    drawDust(
                        particles = dust,
                        progress = shownProgress,
                        centers = centers,
                        gold = p.gold,
                        cinnabar = p.cinnabar,
                        inkMuted = p.inkMuted,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (index in 0 until 2) {
                        val face = if (tossToken > 0) faces?.getOrNull(index) else null
                        TossCup(
                            face = face,
                            profile = profiles[index],
                            progress = shownProgress,
                            animating = animating,
                            isTossing = isTossing,
                            showFaceLabels = showFaceLabels,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.paperDeep.copy(alpha = 0.45f))
                    .border(1.dp, p.goldSoft.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (hintPositive) p.jade else p.gold),
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = hintText,
                    color = p.inkMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TossCup(
    face: CupFace?,
    profile: TossCupProfile,
    progress: Float,
    animating: Boolean,
    isTossing: Boolean,
    showFaceLabels: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    val pose = TossChoreography.pose(profile, progress)
    val restFace = face ?: CupFace.YANG
    val visibleFace = if (face == null) null else if (pose.facingFront) restFace else opposite(restFace)

    val flightT = ((progress - TossTimeline.ANTICIPATION_END) /
        (TossTimeline.FLIGHT_END - TossTimeline.ANTICIPATION_END)).coerceIn(0f, 1f)
    val trailFade = ((flightT * 10f).coerceIn(0f, 1f) * ((1f - flightT) * 10f).coerceIn(0f, 1f))
    val showTrails = face != null && progress > TossTimeline.ANTICIPATION_END &&
        progress < TossTimeline.FLIGHT_END && trailFade > 0f

    Column(
        modifier = modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (showTrails) {
                for (step in 2 downTo 1) {
                    val sampleProgress = progress - step * 0.028f
                    if (sampleProgress > TossTimeline.ANTICIPATION_END) {
                        val ghost = TossChoreography.pose(profile, sampleProgress)
                        val ghostFace = if (ghost.facingFront) face else opposite(face)
                        Image(
                            painter = painterResource(drawableFor(ghostFace)),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            alpha = (0.17f / step) * trailFade,
                            modifier = Modifier
                                .fillMaxWidth(CUP_WIDTH_FRACTION)
                                .aspectRatio(1f)
                                .graphicsLayer {
                                    translationX = ghost.xDp * density
                                    translationY = (CUP_BASE_Y_DP - ghost.liftDp) * density
                                    rotationZ = ghost.rotationZDeg
                                    rotationX = ghost.rotationXDeg
                                    cameraDistance = 14f * density
                                    scaleX = ghost.scaleX * 0.97f
                                    scaleY = ghost.scaleY * 0.97f
                                },
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth(CUP_WIDTH_FRACTION)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        translationX = pose.xDp * density
                        translationY = (CUP_BASE_Y_DP - pose.liftDp) * density
                        rotationZ = pose.rotationZDeg
                        rotationX = pose.rotationXDeg
                        cameraDistance = 14f * density
                        scaleX = pose.scaleX
                        scaleY = pose.scaleY
                    },
                contentAlignment = Alignment.Center,
            ) {
                CupArt(face = visibleFace, modifier = Modifier.fillMaxSize())
            }
        }
        val label = when {
            showFaceLabels && face != null -> face.cupName
            animating || isTossing -> phaseLabel(progress)
            else -> "待掷"
        }
        Text(
            text = label,
            color = if (showFaceLabels && face != null) p.ink else p.inkMuted,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = if (showFaceLabels) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        )
    }
}

private fun DrawScope.drawImpactRing(
    center: Offset,
    progress: Float,
    start: Float,
    duration: Float,
    maxRadiusDp: Float,
    color: Color,
    widthDp: Float,
) {
    val t = (progress - start) / duration
    if (t < 0f || t > 1f) return
    val ease = 1f - (1f - t) * (1f - t) * (1f - t)
    val radius = (14f + (maxRadiusDp - 14f) * ease) * density
    val alpha = (1f - t) * 0.60f
    drawCircle(
        color = color.copy(alpha = alpha),
        radius = radius,
        center = center,
        style = Stroke(width = widthDp.dp.toPx()),
    )
    drawCircle(
        color = color.copy(alpha = alpha * 0.45f),
        radius = radius * 0.72f,
        center = center,
        style = Stroke(width = widthDp.dp.toPx() * 0.7f),
    )
}

private fun DrawScope.drawDust(
    particles: List<DustParticle>,
    progress: Float,
    centers: List<Offset>,
    gold: Color,
    cinnabar: Color,
    inkMuted: Color,
) {
    for (particle in particles) {
        val elapsed = progress - particle.startPhase
        if (elapsed <= 0f || elapsed >= particle.lifePhase) continue
        val t = elapsed / particle.lifePhase
        val ease = 1f - (1f - t) * (1f - t)
        val base = centers[particle.cupIndex]
        val x = base.x + cos(particle.angleRad) * particle.speedDp * ease * density
        val y = base.y - sin(particle.angleRad) * particle.speedDp * ease * 0.72f * density +
            (t * t) * 16f * density
        val color = when (particle.tone) {
            0 -> gold
            1 -> cinnabar
            else -> inkMuted
        }
        val radius = particle.radiusDp * (1f - t * 0.35f) * density
        drawCircle(
            color = color.copy(alpha = (1f - t) * 0.55f),
            radius = radius,
            center = Offset(x, y),
        )
    }
}