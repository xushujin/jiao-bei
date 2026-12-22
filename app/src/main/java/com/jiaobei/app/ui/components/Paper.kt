package com.jiaobei.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiaobei.app.core.divination.CupFace
import com.jiaobei.app.core.divination.FortuneTone
import com.jiaobei.app.ui.theme.JbTheme
import com.jiaobei.app.ui.theme.JbPalette
import kotlin.math.cos
import kotlin.math.sin

/** Warm rice-paper background with deterministic fibers, speckles and faint corner clouds. */
@Composable
fun FolkPaperBackground(modifier: Modifier = Modifier) {
    val p = JbTheme.palette
    Canvas(modifier) {
        val glow = p.highlight.copy(alpha = if (p.isDark) 0.055f else 0.35f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(glow, Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.26f),
                radius = size.maxDimension * 0.68f,
            ),
        )
        val fiber = p.ink.copy(alpha = if (p.isDark) 0.10f else 0.055f)
        var seed = 20261222
        fun next(): Float {
            seed = seed * 1664525 + 1013904223
            return ((seed ushr 8) and 0xFFFF) / 65535f
        }
        repeat(46) {
            val x = next() * size.width
            val y = next() * size.height
            val length = (18f + next() * 64f) * density
            val angle = (next() - 0.5f) * 0.7f
            drawLine(
                color = fiber,
                start = Offset(x, y),
                end = Offset(x + cos(angle) * length, y + sin(angle) * length),
                strokeWidth = 1.1f * density,
                cap = StrokeCap.Round,
            )
        }
        repeat(95) {
            drawCircle(
                color = fiber.copy(alpha = fiber.alpha * 0.7f),
                radius = (0.8f + next() * 1.5f) * density,
                center = Offset(next() * size.width, next() * size.height),
            )
        }
        val cloud = p.gold.copy(alpha = if (p.isDark) 0.13f else 0.16f)
        val topX = size.width - 22.dp.toPx()
        val topY = 16.dp.toPx()
        for (i in 0..2) {
            val radius = (42f + i * 20f).dp.toPx()
            drawArc(
                color = cloud,
                startAngle = 180f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(topX - radius, topY),
                size = Size(radius, radius),
                style = Stroke(width = 1.6.dp.toPx()),
            )
        }
        val bottomX = 22.dp.toPx()
        val bottomY = size.height - 72.dp.toPx()
        for (i in 0..2) {
            val radius = (36f + i * 18f).dp.toPx()
            drawArc(
                color = cloud,
                startAngle = 0f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(bottomX, bottomY - radius),
                size = Size(radius, radius),
                style = Stroke(width = 1.6.dp.toPx()),
            )
        }
    }
}

@Composable
fun JbPaperCard(
    modifier: Modifier = Modifier,
    corner: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape(corner)
    Column(
        modifier = modifier
            .shadow(
                elevation = if (p.isDark) 10.dp else 6.dp,
                shape = shape,
                ambientColor = p.shadow.copy(alpha = 0.50f),
                spotColor = p.shadow.copy(alpha = 0.55f),
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.surfaceRaised, p.surface)))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        p.highlight.copy(alpha = if (p.isDark) 0.30f else 0.92f),
                        p.goldSoft.copy(alpha = 0.38f),
                    ),
                ),
                shape = shape,
            )
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Seal glyphs are usually one character ("筊", "问"); fortune seals use two ("上吉" / "中平" / "不利").
 * Two-character seals get a smaller scale so both characters stay fully visible on one line.
 */
internal fun sealGlyphScale(glyph: String): Float = if (glyph.length <= 1) 0.52f else 0.40f

internal fun sealGlyphLineHeightScale(glyph: String): Float = if (glyph.length <= 1) 0.60f else 0.48f

@Composable
fun SealMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    glyph: String = "筊",
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape((size.value * 0.27f).dp)
    Box(
        modifier = modifier
            .size(size)
            .shadow(4.dp, shape, ambientColor = p.cinnabarDeep, spotColor = p.cinnabarDeep)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.cinnabar, p.cinnabarDeep)))
            .border(1.5.dp, p.goldSoft.copy(alpha = 0.85f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(3.dp)) {
            drawRoundRect(
                color = p.onCinnabar.copy(alpha = 0.35f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        Text(
            text = glyph,
            color = p.onCinnabar,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * sealGlyphScale(glyph)).sp,
            lineHeight = (size.value * sealGlyphLineHeightScale(glyph)).sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
fun DiamondMark(
    modifier: Modifier = Modifier,
    color: Color = JbTheme.palette.gold,
    size: Dp = 7.dp,
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w / 2f, 0f)
            lineTo(w, h / 2f)
            lineTo(w / 2f, h)
            lineTo(0f, h / 2f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun JbPageTitle(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = JbTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(p.cinnabar, p.gold))),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.headlineMedium, color = p.ink)
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = p.inkMuted)
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
fun JbSectionLabel(text: String, modifier: Modifier = Modifier) {
    val p = JbTheme.palette
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        DiamondMark(color = p.cinnabar, size = 6.dp)
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            color = p.cinnabar,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            fontFamily = FontFamily.SansSerif,
        )
    }
}

@Composable
fun JbOrnamentDivider(modifier: Modifier = Modifier) {
    val p = JbTheme.palette
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, p.goldSoft.copy(alpha = 0.55f)))),
        )
        Spacer(Modifier.width(10.dp))
        DiamondMark(color = p.gold, size = 6.dp)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(p.goldSoft.copy(alpha = 0.55f), Color.Transparent))),
        )
    }
}

/**
 * Shrinks a button label's font size by [stepSp] until it fits, but never below [minSp].
 * Button labels must stay on one line and remain fully readable — never ellipsized.
 */
internal fun shrunkButtonFontSize(currentSp: Float, minSp: Float, stepSp: Float = 0.5f): Float =
    (currentSp - stepSp).coerceAtLeast(minSp)

/** One-line button label that auto-fits its available width instead of hiding characters. */
@Composable
private fun JbFittedButtonText(
    text: String,
    color: Color,
    style: TextStyle,
    maxFontSizeSp: Float,
    minFontSizeSp: Float,
    modifier: Modifier = Modifier,
) {
    var fontSizeSp by remember(text) { mutableFloatStateOf(maxFontSizeSp) }
    Text(
        text = text,
        color = color,
        style = style,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.25f).sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { layout ->
            if (layout.hasVisualOverflow) {
                val next = shrunkButtonFontSize(fontSizeSp, minFontSizeSp)
                if (next < fontSizeSp) fontSizeSp = next
            }
        },
        modifier = modifier,
    )
}

@Composable
fun JbPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glyph: String? = null,
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .heightIn(min = 54.dp)
            .shadow(
                elevation = if (enabled) 7.dp else 0.dp,
                shape = shape,
                ambientColor = p.cinnabarDeep,
                spotColor = p.cinnabarDeep,
            )
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.verticalGradient(listOf(p.cinnabar, p.cinnabarDeep))
                } else {
                    Brush.verticalGradient(listOf(p.inkMuted.copy(alpha = 0.28f), p.inkMuted.copy(alpha = 0.18f)))
                },
            )
            .border(
                width = 1.dp,
                color = if (enabled) p.goldSoft.copy(alpha = 0.80f) else p.goldSoft.copy(alpha = 0.25f),
                shape = shape,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (glyph != null) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (enabled) p.onCinnabar.copy(alpha = 0.16f) else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = glyph,
                        color = if (enabled) p.onCinnabar else p.inkMuted,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Spacer(Modifier.width(7.dp))
            }
            JbFittedButtonText(
                text = text,
                color = if (enabled) p.onCinnabar else p.inkMuted,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                maxFontSizeSp = 16f,
                minFontSizeSp = 10f,
            )
        }
    }
}

@Composable
fun JbSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glyph: String? = null,
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(p.surfaceRaised.copy(alpha = 0.72f))
            .border(1.dp, p.cinnabar.copy(alpha = if (enabled) 0.55f else 0.20f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (glyph != null) {
                Text(
                    text = glyph,
                    color = if (enabled) p.cinnabar else p.inkMuted,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(5.dp))
            }
            JbFittedButtonText(
                text = text,
                color = if (enabled) p.ink else p.inkMuted,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                ),
                maxFontSizeSp = 15f,
                minFontSizeSp = 10f,
            )
        }
    }
}

@Composable
fun JbTinyAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (emphasized) p.cinnabar.copy(alpha = 0.12f) else p.paperDeep.copy(alpha = 0.45f))
            .border(1.dp, (if (emphasized) p.cinnabar else p.goldSoft).copy(alpha = 0.40f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        JbFittedButtonText(
            text = text,
            color = if (emphasized) p.cinnabar else p.inkMuted,
            style = TextStyle(fontWeight = FontWeight.SemiBold),
            maxFontSizeSp = 12f,
            minFontSizeSp = 9f,
        )
    }
}

@Composable
fun JbFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) p.cinnabar else p.surfaceRaised.copy(alpha = 0.7f))
            .border(1.dp, if (selected) p.goldSoft.copy(alpha = 0.8f) else p.goldSoft.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        JbFittedButtonText(
            text = text,
            color = if (selected) p.onCinnabar else p.inkMuted,
            style = TextStyle(fontWeight = FontWeight.SemiBold),
            maxFontSizeSp = 13f,
            minFontSizeSp = 9f,
        )
    }
}

@Composable
fun JbToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val p = JbTheme.palette
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 25.dp else 3.dp,
        animationSpec = tween(180),
        label = "toggleThumb",
    )
    val trackColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (checked) p.cinnabar else p.paperDeep.copy(alpha = 0.9f),
        animationSpec = tween(180),
        label = "toggleTrack",
    )
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, if (checked) p.goldSoft.copy(alpha = 0.7f) else p.goldSoft.copy(alpha = 0.45f), CircleShape)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(24.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(if (checked) p.onCinnabar else p.surfaceRaised),
        )
    }
}

@Composable
fun JbSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = p.ink)
            Spacer(Modifier.height(3.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = p.inkMuted)
        }
        Spacer(Modifier.width(14.dp))
        JbToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun JbLinearProgress(progress: Float?, modifier: Modifier = Modifier) {
    val p = JbTheme.palette
    if (progress != null) {
        val animated by animateFloatAsState(
            targetValue = progress.coerceIn(0.02f, 1f),
            animationSpec = tween(180),
            label = "determinateProgress",
        )
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(p.paperDeep.copy(alpha = 0.8f))
                .border(1.dp, p.goldSoft.copy(alpha = 0.35f), CircleShape),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(animated)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(p.cinnabar, p.gold))),
            )
        }
    } else {
        val transition = rememberInfiniteTransition(label = "indeterminateProgress")
        val fraction by transition.animateFloat(
            initialValue = 0.18f,
            targetValue = 0.82f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "indeterminateFraction",
        )
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(p.paperDeep.copy(alpha = 0.8f))
                .border(1.dp, p.goldSoft.copy(alpha = 0.35f), CircleShape),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(p.cinnabar, p.gold))),
            )
        }
    }
}

fun sealColors(palette: JbPalette, tone: FortuneTone): Pair<Color, Color> = when (tone) {
    FortuneTone.POSITIVE -> palette.cinnabar to palette.onCinnabar
    FortuneTone.NEUTRAL -> palette.gold to palette.onGold
    FortuneTone.CAUTION -> palette.wood to palette.onWood
    FortuneTone.NEGATIVE -> palette.ink to palette.paper
}

@Composable
fun FortuneBadge(
    label: String,
    tone: FortuneTone,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    val (background, foreground) = sealColors(p, tone)
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(1.dp, p.goldSoft.copy(alpha = 0.55f), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = foreground,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.4.sp,
            maxLines = 1,
        )
    }
}

fun cupColors(palette: JbPalette, face: CupFace): Pair<Color, Color> = when (face) {
    CupFace.YANG -> palette.woodLight to palette.woodDark
    CupFace.YIN -> palette.cinnabarDeep to palette.onCinnabar
}

@Composable
fun FaceDot(
    face: CupFace,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
) {
    val p = JbTheme.palette
    val (background, foreground) = cupColors(p, face)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, p.highlight.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = face.glyph,
            color = foreground,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.46f).sp,
            lineHeight = (size.value * 0.56f).sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun JbSoftDivider(modifier: Modifier = Modifier) {
    val p = JbTheme.palette
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, p.goldSoft.copy(alpha = 0.55f), Color.Transparent))),
    )
}

@Composable
fun JbConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = JbTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surfaceRaised,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = title,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = p.ink,
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = p.inkMuted,
            )
        },
        confirmButton = {
            JbTinyAction(text = confirmLabel, onClick = onConfirm, emphasized = true)
        },
        dismissButton = {
            JbTinyAction(text = "取消", onClick = onDismiss)
        },
    )
}