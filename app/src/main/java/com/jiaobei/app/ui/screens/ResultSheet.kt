package com.jiaobei.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiaobei.app.core.divination.CupFace
import com.jiaobei.app.core.divination.DivinationPattern
import com.jiaobei.app.core.divination.DivinationReading
import com.jiaobei.app.core.divination.QuestionScene
import com.jiaobei.app.core.divination.QuestionSceneClassifier
import com.jiaobei.app.core.divination.SceneGuidance
import com.jiaobei.app.core.divination.SceneReadingCatalog
import com.jiaobei.app.core.divination.TossSource
import com.jiaobei.app.ui.components.CupArt
import com.jiaobei.app.ui.components.FortuneBadge
import com.jiaobei.app.ui.components.JbPaperCard
import com.jiaobei.app.ui.components.JbPrimaryButton
import com.jiaobei.app.ui.components.JbSecondaryButton
import com.jiaobei.app.ui.components.JbSectionLabel
import com.jiaobei.app.ui.components.JbTinyAction
import com.jiaobei.app.ui.components.SealMark
import com.jiaobei.app.ui.theme.JbTheme

/** Full, readable question block shared by the in-page result card and the result dialog. */
@Composable
internal fun QuestionAskedBlock(
    question: String,
    scene: QuestionScene,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape(if (compact) 12.dp else 14.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.cinnabar.copy(alpha = if (p.isDark) 0.15f else 0.055f))
            .border(1.dp, p.goldSoft.copy(alpha = 0.34f), shape)
            .padding(
                horizontal = if (compact) 9.dp else 14.dp,
                vertical = if (compact) 5.dp else 10.dp,
            ),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            JbSectionLabel("所问何事")
            Spacer(Modifier.weight(1f))
            Text(
                text = "所问归类 · ${scene.label}",
                fontSize = if (compact) 9.5.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.cinnabar,
                maxLines = 1,
                softWrap = false,
            )
        }
        Spacer(Modifier.height(if (compact) 1.dp else 4.dp))
        Text(
            text = question,
            fontSize = if (compact) 12.5.sp else 15.sp,
            lineHeight = if (compact) 16.5.sp else 23.sp,
            fontWeight = FontWeight.Medium,
            color = p.ink,
            maxLines = 6,
            overflow = TextOverflow.Clip,
        )
    }
}

/** Highlighted reading for the scene the question was classified into. */
@Composable
internal fun SceneDetailCard(
    pattern: DivinationPattern,
    guidance: SceneGuidance,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape(if (compact) 12.dp else 14.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.paperDeep.copy(alpha = 0.40f))
            .border(1.dp, p.goldSoft.copy(alpha = 0.30f), shape)
            .padding(
                horizontal = if (compact) 9.dp else 14.dp,
                vertical = if (compact) 5.dp else 10.dp,
            ),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "场景详解 · ${guidance.scene.label}",
                fontSize = if (compact) 10.sp else 12.sp,
                lineHeight = if (compact) 13.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                color = p.cinnabar,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .size(if (compact) 4.dp else 5.dp)
                    .clip(CircleShape)
                    .background(p.gold),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = guidance.verdict,
                fontSize = if (compact) 10.5.sp else 12.5.sp,
                lineHeight = if (compact) 13.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                color = p.ink,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = pattern.title,
                fontSize = if (compact) 9.5.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.inkMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
        Spacer(Modifier.height(if (compact) 1.dp else 4.dp))
        Text(
            text = guidance.detail,
            fontSize = if (compact) 11.5.sp else 14.sp,
            lineHeight = if (compact) 15.5.sp else 21.sp,
            color = p.ink,
            maxLines = 3,
            overflow = TextOverflow.Clip,
        )
        if (!compact) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "行止总纲：${pattern.advice}",
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = p.inkMuted,
            )
        }
    }
}

/** 3 x 3 overview of every life scene, with the classified scene highlighted. */
@Composable
internal fun SceneOverviewGrid(
    pattern: DivinationPattern,
    activeScene: QuestionScene,
    onSelect: (QuestionScene) -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    val items = remember(pattern) { SceneReadingCatalog.all(pattern) }
    val tileGap = if (compact) 4.dp else 8.dp
    val shape = RoundedCornerShape(if (compact) 9.dp else 12.dp)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tileGap),
    ) {
        items.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tileGap),
            ) {
                rowItems.forEach { guidance ->
                    val active = guidance.scene == activeScene
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(
                                if (active) {
                                    p.cinnabar.copy(alpha = if (p.isDark) 0.24f else 0.10f)
                                } else {
                                    p.paperDeep.copy(alpha = 0.34f)
                                },
                            )
                            .border(
                                width = if (active) 1.2.dp else 1.dp,
                                color = if (active) {
                                    p.cinnabar.copy(alpha = 0.78f)
                                } else {
                                    p.goldSoft.copy(alpha = 0.26f)
                                },
                                shape = shape,
                            )
                            .clickable { onSelect(guidance.scene) }
                            .padding(
                                horizontal = if (compact) 5.dp else 9.dp,
                                vertical = if (compact) 4.dp else 7.dp,
                            ),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = guidance.scene.label,
                                fontSize = if (compact) 9.sp else 11.sp,
                                lineHeight = if (compact) 11.5.sp else 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) p.cinnabar else p.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                            )
                            if (active) {
                                Spacer(Modifier.width(3.dp))
                                Box(
                                    Modifier
                                        .size(if (compact) 3.5.dp else 4.5.dp)
                                        .clip(CircleShape)
                                        .background(p.cinnabar),
                                )
                            }
                        }
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = guidance.verdict,
                            fontSize = if (compact) 10.sp else 12.sp,
                            lineHeight = if (compact) 12.5.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) p.cinnabar else p.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                        )
                    }
                }
            }
        }
    }
}

/** Pair of real cup photos with their face labels, shared by result card and dialog. */
@Composable
internal fun CupFaceRow(
    faces: List<CupFace>,
    cupSize: Dp,
    tight: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        faces.forEach { face ->
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(p.paperDeep.copy(alpha = 0.36f))
                    .border(1.dp, p.goldSoft.copy(alpha = 0.28f), shape)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CupArt(face = face, modifier = Modifier.size(cupSize))
                Spacer(Modifier.width(5.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = face.cupName,
                        fontSize = if (tight) 10.sp else 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = face.faceHint,
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        color = p.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Compact result sheet rendered inside the auto popup dialog and reused as the captured poster.
 * When [captureMode] is true, interactive controls (close / scene hint / action buttons) are
 * omitted so the exported PNG contains exactly the result content and theme styling.
 */
@Composable
internal fun ResultSheet(
    question: String,
    reading: DivinationReading,
    source: TossSource?,
    selectedScene: QuestionScene,
    onSelectScene: (QuestionScene) -> Unit,
    compact: Boolean,
    tight: Boolean,
    cupSize: Dp,
    pad: Dp,
    gap: Dp,
    captureMode: Boolean,
    savingImage: Boolean,
    onDismiss: () -> Unit,
    onNewQuestion: () -> Unit,
    onShare: () -> Unit,
    onSaveImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    val pattern = reading.pattern
    val scene = remember(question) { QuestionSceneClassifier.classify(question) }
    val guidance = remember(pattern, selectedScene) {
        SceneReadingCatalog.guidance(pattern, selectedScene)
    }
    JbPaperCard(
        modifier = modifier.fillMaxWidth(),
        corner = 24.dp,
        contentPadding = PaddingValues(pad),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                JbSectionLabel("落筊结果")
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${source?.label ?: TossSource.MANUAL.label}投掷 · 二筊",
                    fontSize = 10.sp,
                    color = p.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                )
                if (!captureMode) {
                    Spacer(Modifier.width(6.dp))
                    JbTinyAction(text = "收起", onClick = onDismiss)
                }
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = pattern.title,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = if (compact) 27.sp else 31.sp,
                                lineHeight = if (compact) 33.sp else 37.sp,
                            ),
                            color = p.ink,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(Modifier.width(8.dp))
                        FortuneBadge(label = pattern.fortune.label, tone = pattern.fortune.tone)
                    }
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = pattern.verse,
                        fontSize = if (compact) 12.5.sp else 13.5.sp,
                        lineHeight = if (compact) 17.sp else 18.sp,
                        color = p.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                SealMark(size = if (compact) 40.dp else 46.dp, glyph = pattern.fortune.label.take(2))
            }
            Spacer(Modifier.height(gap))
            QuestionAskedBlock(question = question, scene = scene, compact = true)
            Spacer(Modifier.height(gap))
            CupFaceRow(faces = reading.faces, cupSize = cupSize, tight = tight)
            Spacer(Modifier.height(gap))
            JbSectionLabel("简明解读")
            Spacer(Modifier.height(2.dp))
            Text(
                text = pattern.interpretation,
                fontSize = if (compact) 12.5.sp else 13.sp,
                lineHeight = if (compact) 16.5.sp else 19.sp,
                color = p.ink,
                maxLines = 4,
                overflow = TextOverflow.Clip,
            )
            Spacer(Modifier.height(if (compact) 5.dp else 7.dp))
            SceneDetailCard(pattern = pattern, guidance = guidance, compact = true)
            Spacer(Modifier.height(gap))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                JbSectionLabel("场景速览 · 九类所问")
                Spacer(Modifier.weight(1f))
                if (!captureMode) {
                    Text(
                        text = "点选切换解读",
                        fontSize = if (compact) 9.sp else 10.sp,
                        color = p.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            SceneOverviewGrid(
                pattern = pattern,
                activeScene = selectedScene,
                onSelect = if (captureMode) ({}) else onSelectScene,
                compact = true,
            )
            if (!captureMode) {
                Spacer(Modifier.height(gap))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    JbSecondaryButton(
                        text = "再问一卦",
                        onClick = onNewQuestion,
                        modifier = Modifier.weight(1f),
                    )
                    JbSecondaryButton(
                        text = "分享此卦",
                        onClick = onShare,
                        modifier = Modifier.weight(1f),
                    )
                    JbPrimaryButton(
                        text = if (savingImage) "保存中…" else "保存图片",
                        onClick = onSaveImage,
                        enabled = !savingImage,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "问筊为传统民俗文化体验，解读仅供自省与娱乐参考。",
                fontSize = 9.5.sp,
                lineHeight = 13.sp,
                color = p.inkMuted.copy(alpha = 0.85f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}