package com.jiaobei.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jiaobei.app.core.divination.CupFace
import com.jiaobei.app.core.divination.DivinationReading
import com.jiaobei.app.core.divination.QuestionScene
import com.jiaobei.app.core.divination.QuestionSceneClassifier
import com.jiaobei.app.core.divination.SceneReadingCatalog
import com.jiaobei.app.core.divination.TossSource
import com.jiaobei.app.data.settings.AppSettings
import com.jiaobei.app.sensor.ShakeSensorMonitor
import com.jiaobei.app.sensor.ShakeSensorStatus
import com.jiaobei.app.ui.HomeState
import com.jiaobei.app.ui.MAX_QUESTION_LENGTH
import com.jiaobei.app.ui.components.CupArt
import com.jiaobei.app.ui.components.CupStage
import com.jiaobei.app.ui.components.FortuneBadge
import com.jiaobei.app.ui.components.JbOrnamentDivider
import com.jiaobei.app.ui.components.JbPaperCard
import com.jiaobei.app.ui.components.JbPrimaryButton
import com.jiaobei.app.ui.components.JbSecondaryButton
import com.jiaobei.app.ui.components.JbSectionLabel
import com.jiaobei.app.ui.components.JbTinyAction
import com.jiaobei.app.ui.components.SealMark
import com.jiaobei.app.ui.components.TOSS_LANDING_MS
import com.jiaobei.app.ui.theme.JbTheme
import com.jiaobei.app.ui.util.CupSoundPlayer
import com.jiaobei.app.ui.util.rememberResultImageExport
import kotlinx.coroutines.delay

private val QUICK_PROMPTS: List<Pair<String, String>> = listOf(
    "近期出行" to "近期出行是否顺遂？",
    "工作抉择" to "手头的工作抉择该如何拿捏？",
    "人际和合" to "这段人际往来该如何相处？",
)

@Composable
fun HomeScreen(
    state: HomeState,
    settings: AppSettings,
    historyCount: Int,
    onQuestionChange: (String) -> Unit,
    onToss: (TossSource) -> Unit,
    onNewQuestion: () -> Unit,
    onShare: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val p = JbTheme.palette
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val monitor = remember { ShakeSensorMonitor(context) }
    val soundPlayer = remember(context) { CupSoundPlayer(context) }
    var sensorStatus by remember { mutableStateOf(monitor.availability()) }
    val latestOnShake by rememberUpdatedState(newValue = { onToss(TossSource.SHAKE) })

    DisposableEffect(settings.shakeEnabled, monitor) {
        if (settings.shakeEnabled) {
            sensorStatus = monitor.start { latestOnShake() }
        } else {
            monitor.stop()
            sensorStatus = monitor.availability()
        }
        onDispose { monitor.stop() }
    }
    DisposableEffect(soundPlayer) {
        onDispose { soundPlayer.release() }
    }

    val latestHapticsEnabled by rememberUpdatedState(settings.hapticsEnabled)
    val feedbackSeenToken = rememberSaveable { mutableIntStateOf(state.tossToken) }
    LaunchedEffect(state.tossToken) {
        if (state.tossToken > feedbackSeenToken.intValue) {
            feedbackSeenToken.intValue = state.tossToken
            delay(TOSS_LANDING_MS)
            soundPlayer.play()
            if (latestHapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    // Pop the result dialog automatically once a newly tossed reading is revealed.
    var lastDialogToken by rememberSaveable {
        mutableIntStateOf(if (state.revealed) state.tossToken else 0)
    }
    var showResultDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.revealed, state.tossToken, state.reading) {
        if (state.revealed && state.reading != null && state.tossToken > lastDialogToken) {
            lastDialogToken = state.tossToken
            showResultDialog = true
        }
    }

    val status = sensorStatus
    val sensorUsable = settings.shakeEnabled && status is ShakeSensorStatus.Available
    val hintText = when {
        state.isTossing -> "二筊已起，静候落台…"
        !settings.shakeEnabled && status is ShakeSensorStatus.Unavailable -> "${status.reason}；摇动已关闭，请手动投掷"
        !settings.shakeEnabled -> "摇动感应已关闭，请使用下方按钮手动投掷"
        status is ShakeSensorStatus.Unavailable -> "${status.reason}，已降级为手动投掷"
        else -> "写好问题后上下摇动手机；左右晃动不会触发投掷"
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(6.dp))
            HeroIntro()
            Spacer(Modifier.height(14.dp))
            QuestionCard(
                question = state.question,
                error = state.error,
                locked = state.isTossing,
                onQuestionChange = onQuestionChange,
            )
            Spacer(Modifier.height(14.dp))
            CupStage(
                faces = state.reading?.faces,
                showFaceLabels = state.revealed && !state.isTossing,
                isTossing = state.isTossing,
                tossToken = state.tossToken,
                hintText = hintText,
                hintPositive = sensorUsable && !state.isTossing,
            )
            Spacer(Modifier.height(14.dp))

            if (sensorUsable) {
                JbSecondaryButton(
                    text = when {
                        state.isTossing -> "落筊中…"
                        state.revealed -> "再掷二筊"
                        else -> "手动投掷二筊"
                    },
                    onClick = { onToss(TossSource.MANUAL) },
                    enabled = !state.isTossing,
                    glyph = "掷",
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                JbPrimaryButton(
                    text = when {
                        state.isTossing -> "落筊中…"
                        state.revealed -> "再掷二筊"
                        else -> "手动投掷二筊"
                    },
                    onClick = { onToss(TossSource.MANUAL) },
                    enabled = !state.isTossing,
                    glyph = "掷",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            AnimatedVisibility(
                visible = state.revealed && state.reading != null,
                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 6 },
                exit = fadeOut(tween(150)),
            ) {
                val reading = state.reading
                if (reading != null) {
                    Column {
                        Spacer(Modifier.height(16.dp))
                        ResultCard(
                            question = state.question,
                            reading = reading,
                            source = state.source,
                            tossToken = state.tossToken,
                            onNewQuestion = onNewQuestion,
                            onShare = onShare,
                            onNotify = onNotify,
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            JbOrnamentDivider()
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (historyCount > 0) {
                    "本机已留 $historyCount 条卦录 · 问筊为民俗文化体验，仅供自省与娱乐参考。"
                } else {
                    "问筊为民俗文化体验，解读仅供自省与娱乐参考，不替代专业意见。"
                },
                fontSize = 11.sp,
                lineHeight = 17.sp,
                color = p.inkMuted.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(28.dp))
        }

        val dialogReading = state.reading
        if (showResultDialog && state.revealed && dialogReading != null) {
            ResultDialog(
                question = state.question,
                reading = dialogReading,
                source = state.source,
                tossToken = state.tossToken,
                onDismiss = { showResultDialog = false },
                onNewQuestion = {
                    showResultDialog = false
                    onNewQuestion()
                },
                onShare = {
                    showResultDialog = false
                    onShare()
                },
                onNotify = onNotify,
            )
        }
    }
}

@Composable
private fun HeroIntro() {
    val p = JbTheme.palette
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "心有所问",
                style = MaterialTheme.typography.headlineLarge,
                color = p.ink,
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(p.cinnabar),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "二筊为凭",
                style = MaterialTheme.typography.headlineLarge,
                color = p.cinnabar,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "静心片刻，写下所问；默念于心，再上下摇动手机落二筊。",
            style = MaterialTheme.typography.bodyMedium,
            color = p.inkMuted,
        )
    }
}

@Composable
private fun QuestionCard(
    question: String,
    error: String?,
    locked: Boolean,
    onQuestionChange: (String) -> Unit,
) {
    val p = JbTheme.palette
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = when {
            error != null -> p.cinnabar
            focused -> p.cinnabar
            else -> p.goldSoft.copy(alpha = 0.48f)
        },
        animationSpec = tween(180),
        label = "questionBorder",
    )
    val fieldState = rememberTextFieldState(question)
    val latestOnQuestionChange by rememberUpdatedState(onQuestionChange)
    LaunchedEffect(fieldState) {
        snapshotFlow { fieldState.text.toString() }.collect { text ->
            latestOnQuestionChange(text)
        }
    }
    LaunchedEffect(question) {
        if (fieldState.text.toString() != question) {
            fieldState.setTextAndPlaceCursorAtEnd(question)
        }
    }
    val inputTransformation = remember {
        InputTransformation {
            val original = toString()
            val sanitized = original.replace('\n', ' ').take(MAX_QUESTION_LENGTH)
            if (sanitized != original) {
                replace(0, length, sanitized)
            }
        }
    }
    JbPaperCard(
        modifier = Modifier.fillMaxWidth(),
        corner = 22.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            JbSectionLabel("所问何事")
            Spacer(Modifier.weight(1f))
            Text(
                text = "${question.length} / $MAX_QUESTION_LENGTH",
                fontSize = 11.sp,
                color = p.inkMuted,
            )
        }
        Spacer(Modifier.height(10.dp))
        val fieldShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(fieldShape)
                .background(p.paperDeep.copy(alpha = if (p.isDark) 0.38f else 0.42f))
                .border(if (focused || error != null) 1.5.dp else 1.dp, borderColor, fieldShape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            BasicTextField(
                state = fieldState,
                enabled = !locked,
                modifier = Modifier.fillMaxWidth(),
                inputTransformation = inputTransformation,
                textStyle = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 17.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Medium,
                    color = p.ink,
                ),
                lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 3),
                interactionSource = interactionSource,
                cursorBrush = SolidColor(p.cinnabar),
                decorator = TextFieldDecorator { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) {
                        if (question.isEmpty()) {
                            Text(
                                text = "例如：这次出行是否顺利？",
                                color = p.inkMuted.copy(alpha = 0.62f),
                                fontSize = 16.sp,
                                lineHeight = 25.sp,
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(p.cinnabar),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = error,
                    color = p.cinnabar,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        if (question.isEmpty() && !locked) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QUICK_PROMPTS.forEach { (label, fullText) ->
                    QuickPromptChip(
                        label = label,
                        modifier = Modifier.weight(1f),
                        onClick = { onQuestionChange(fullText) },
                    )
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = "点选示例会直接填入，可再修改；最多 $MAX_QUESTION_LENGTH 字。",
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = p.inkMuted.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun QuickPromptChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(p.paperDeep.copy(alpha = 0.45f))
            .border(1.dp, p.goldSoft.copy(alpha = 0.42f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = p.inkMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ResultCard(
    question: String,
    reading: DivinationReading,
    source: TossSource?,
    tossToken: Int,
    onNewQuestion: () -> Unit,
    onShare: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val p = JbTheme.palette
    val pattern = reading.pattern
    val scene = remember(question) { QuestionSceneClassifier.classify(question) }
    var selectedScene by remember(question, pattern, tossToken) { mutableStateOf(scene) }
    val guidance = remember(pattern, selectedScene) {
        SceneReadingCatalog.guidance(pattern, selectedScene)
    }
    val captureLayer = rememberGraphicsLayer()
    val export = rememberResultImageExport(
        layer = captureLayer,
        palette = p,
        patternTitle = pattern.title,
        onNotify = onNotify,
    )
    JbPaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                captureLayer.record { this@drawWithContent.drawContent() }
                drawLayer(captureLayer)
            },
        corner = 24.dp,
        contentPadding = PaddingValues(20.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                JbSectionLabel("卦象已落")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = pattern.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = p.ink,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FortuneBadge(label = pattern.fortune.label, tone = pattern.fortune.tone)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${source?.label ?: TossSource.MANUAL.label}投掷 · 二筊",
                        fontSize = 11.sp,
                        color = p.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            SealMark(size = 54.dp, glyph = pattern.fortune.label.take(2))
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = pattern.verse,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, lineHeight = 31.sp),
            color = p.ink,
        )
        Spacer(Modifier.height(12.dp))
        QuestionAskedBlock(question = question, scene = scene, compact = false)
        Spacer(Modifier.height(14.dp))
        CupFaceRow(faces = reading.faces, cupSize = 54.dp, tight = false)
        Spacer(Modifier.height(16.dp))
        JbOrnamentDivider()
        Spacer(Modifier.height(14.dp))
        JbSectionLabel("简明解读")
        Spacer(Modifier.height(6.dp))
        Text(
            text = pattern.interpretation,
            style = MaterialTheme.typography.bodyLarge,
            color = p.ink,
        )
        Spacer(Modifier.height(12.dp))
        AdviceBlock(pattern.advice)
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            JbSectionLabel("场景速览 · 九类所问")
            Spacer(Modifier.weight(1f))
            if (!export.isCapturing) {
                Text(
                    text = "点选切换解读",
                    fontSize = 11.sp,
                    color = p.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        SceneOverviewGrid(
            pattern = pattern,
            activeScene = selectedScene,
            onSelect = if (export.isCapturing) ({}) else ({ selectedScene = it }),
            compact = false,
        )
        Spacer(Modifier.height(10.dp))
        SceneDetailCard(pattern = pattern, guidance = guidance, compact = false)
        if (!export.isCapturing) {
            Spacer(Modifier.height(16.dp))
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
                    text = if (export.isSaving) "保存中…" else "保存图片",
                    onClick = export.onSaveClick,
                    enabled = !export.isSaving,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "问筊为传统民俗文化体验，解读仅供自省与娱乐参考。",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = p.inkMuted.copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun AdviceBlock(advice: String) {
    val p = JbTheme.palette
    val adviceShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(adviceShape)
            .background(p.paperDeep.copy(alpha = 0.42f))
            .border(1.dp, p.goldSoft.copy(alpha = 0.30f), adviceShape)
            .padding(12.dp),
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(42.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(p.gold, p.cinnabar))),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = advice,
            style = MaterialTheme.typography.bodyLarge,
            color = p.ink,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Compact result sheet that pops up automatically and aims to fit on one phone screen. */
@Composable
private fun ResultDialog(
    question: String,
    reading: DivinationReading,
    source: TossSource?,
    tossToken: Int,
    onDismiss: () -> Unit,
    onNewQuestion: () -> Unit,
    onShare: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val p = JbTheme.palette
    val pattern = reading.pattern
    val scene = remember(question) { QuestionSceneClassifier.classify(question) }
    var selectedScene by remember(question, pattern, tossToken) { mutableStateOf(scene) }
    val captureLayer = rememberGraphicsLayer()
    val export = rememberResultImageExport(
        layer = captureLayer,
        palette = p,
        patternTitle = pattern.title,
        onNotify = onNotify,
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            val compact = maxWidth < 380.dp || maxHeight < 700.dp
            val tight = maxWidth < 340.dp || maxHeight < 560.dp
            val cupSize = when {
                tight -> 46.dp
                compact -> 50.dp
                else -> 58.dp
            }
            val pad = when {
                tight -> 14.dp
                compact -> 16.dp
                else -> 18.dp
            }
            val gap = if (compact) 7.dp else 9.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                ResultSheet(
                    question = question,
                    reading = reading,
                    source = source,
                    selectedScene = selectedScene,
                    onSelectScene = { selectedScene = it },
                    compact = compact,
                    tight = tight,
                    cupSize = cupSize,
                    pad = pad,
                    gap = gap,
                    captureMode = export.isCapturing,
                    savingImage = export.isSaving,
                    onDismiss = onDismiss,
                    onNewQuestion = onNewQuestion,
                    onShare = onShare,
                    onSaveImage = export.onSaveClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawWithContent {
                            captureLayer.record { this@drawWithContent.drawContent() }
                            drawLayer(captureLayer)
                        },
                )
            }
        }
    }
}
