package com.jiaobei.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiaobei.app.core.divination.CupFace
import com.jiaobei.app.core.divination.QuestionSceneClassifier
import com.jiaobei.app.core.divination.SceneReadingCatalog
import com.jiaobei.app.data.history.DivinationRecord
import com.jiaobei.app.ui.components.CupArt
import com.jiaobei.app.ui.components.FaceDot
import com.jiaobei.app.ui.components.FortuneBadge
import com.jiaobei.app.ui.components.JbConfirmDialog
import com.jiaobei.app.ui.components.JbFilterPill
import com.jiaobei.app.ui.components.JbPageTitle
import com.jiaobei.app.ui.components.JbPaperCard
import com.jiaobei.app.ui.components.JbSecondaryButton
import com.jiaobei.app.ui.components.JbSectionLabel
import com.jiaobei.app.ui.components.JbSoftDivider
import com.jiaobei.app.ui.components.JbTinyAction
import com.jiaobei.app.ui.theme.JbTheme
import com.jiaobei.app.ui.util.rememberResultImageExport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    records: List<DivinationRecord>,
    onToggleFavorite: (DivinationRecord) -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit,
    onShare: (DivinationRecord) -> Unit,
    onGoHome: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val p = JbTheme.palette
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var expandedId by rememberSaveable { mutableLongStateOf(-1L) }
    var pendingDelete by remember { mutableStateOf<DivinationRecord?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val favoritesCount = records.count { it.favorite }
    val visible = remember(records, favoritesOnly) {
        if (favoritesOnly) records.filter { it.favorite } else records
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "history_header") {
            JbPageTitle(
                title = "卦录",
                subtitle = "已记 ${records.size} 次问筊 · 收藏 $favoritesCount 次",
                trailing = if (records.isNotEmpty()) {
                    {
                        JbTinyAction(
                            text = "清空",
                            onClick = { confirmClear = true },
                        )
                    }
                } else {
                    null
                },
            )
        }
        if (records.isNotEmpty()) {
            item(key = "history_filters") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JbFilterPill(
                        text = "全部 ${records.size}",
                        selected = !favoritesOnly,
                        onClick = { favoritesOnly = false },
                    )
                    JbFilterPill(
                        text = "只看收藏 $favoritesCount",
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = true },
                    )
                }
            }
        }
        if (visible.isEmpty()) {
            item(key = "history_empty") {
                HistoryEmptyState(
                    favoritesOnly = favoritesOnly,
                    onGoHome = {
                        if (favoritesOnly) favoritesOnly = false else onGoHome()
                    },
                )
            }
        } else {
            items(items = visible, key = { it.id }) { record ->
                HistoryCard(
                    record = record,
                    expanded = expandedId == record.id,
                    onToggleExpand = {
                        expandedId = if (expandedId == record.id) -1L else record.id
                    },
                    onToggleFavorite = { onToggleFavorite(record) },
                    onShare = { onShare(record) },
                    onDelete = { pendingDelete = record },
                    onNotify = onNotify,
                )
            }
            item(key = "history_footer") {
                Text(
                    text = "卦录仅保存在本机 SQLite（schema v3），卸载应用会一并清除。",
                    fontSize = 11.sp,
                    lineHeight = 17.sp,
                    color = p.inkMuted.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
    }

    val deleteTarget = pendingDelete
    if (deleteTarget != null) {
        JbConfirmDialog(
            title = "删除这条卦录？",
            message = "“${deleteTarget.question}”的卦象会从本机移除，且无法恢复。",
            confirmLabel = "删除",
            onConfirm = {
                onDelete(deleteTarget.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
    if (confirmClear) {
        JbConfirmDialog(
            title = "清空全部卦录？",
            message = "将删除本机保存的 ${records.size} 条问筊记录，且无法恢复。",
            confirmLabel = "清空",
            onConfirm = {
                onClearAll()
                confirmClear = false
                expandedId = -1L
            },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
private fun HistoryEmptyState(
    favoritesOnly: Boolean,
    onGoHome: () -> Unit,
) {
    val p = JbTheme.palette
    JbPaperCard(
        modifier = Modifier.fillMaxWidth(),
        corner = 24.dp,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 26.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(CupFace.YANG, CupFace.YIN).forEachIndexed { index, face ->
                if (index > 0) Spacer(Modifier.width(10.dp))
                Box(Modifier.size(62.dp)) {
                    CupArt(face = face, modifier = Modifier.fillMaxSize())
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (favoritesOnly) "还没有收藏的卦象" else "还没有问筊记录",
            style = MaterialTheme.typography.titleLarge,
            color = p.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (favoritesOnly) {
                "在卦录里点“收藏”，把想留住的卦象收在这里。"
            } else {
                "回到问卜页，写下心中所问，上下摇动手机或点按钮投掷二筊；每一次落筊都会自动记在这里。"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = p.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        JbSecondaryButton(
            text = if (favoritesOnly) "查看全部卦录" else "去问一卦",
            onClick = onGoHome,
            glyph = "问",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun HistoryCard(
    record: DivinationRecord,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val p = JbTheme.palette
    val pattern = record.pattern
    val scene = remember(record.question) { QuestionSceneClassifier.classify(record.question) }
    val guidance = remember(pattern, scene) { SceneReadingCatalog.guidance(pattern, scene) }
    val timeText = remember(record.createdAtMillis) {
        SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.CHINA).format(Date(record.createdAtMillis))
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
            .then(if (export.isCapturing) Modifier else Modifier.animateContentSize())
            .drawWithContent {
                captureLayer.record { this@drawWithContent.drawContent() }
                drawLayer(captureLayer)
            },
        corner = 20.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                record.faces.forEach { face ->
                    FaceDot(face = face, size = 26.dp)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = record.question,
                    style = MaterialTheme.typography.titleMedium,
                    color = p.ink,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "$timeText · ${record.source.label}投掷",
                    fontSize = 11.sp,
                    color = p.inkMuted,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                FortuneBadge(label = pattern.fortune.label, tone = pattern.fortune.tone)
                if (record.favorite) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "已收藏",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.cinnabar,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = pattern.title,
                style = MaterialTheme.typography.titleLarge,
                color = p.ink,
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(p.gold),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = record.faces.joinToString(" · ") { it.glyph },
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = p.inkMuted,
            )
        }
        if (expanded) {
            Spacer(Modifier.height(10.dp))
            JbSoftDivider()
            Spacer(Modifier.height(10.dp))
            Text(
                text = pattern.verse,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 25.sp,
                color = p.ink,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = pattern.interpretation,
                style = MaterialTheme.typography.bodyMedium,
                color = p.ink,
            )
            Spacer(Modifier.height(10.dp))
            JbSectionLabel("建议")
            Spacer(Modifier.height(4.dp))
            Text(
                text = pattern.advice,
                style = MaterialTheme.typography.bodyMedium,
                color = p.ink,
            )
            Spacer(Modifier.height(10.dp))
            val guidanceShape = RoundedCornerShape(12.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(guidanceShape)
                    .background(p.paperDeep.copy(alpha = 0.40f))
                    .border(1.dp, p.goldSoft.copy(alpha = 0.30f), guidanceShape)
                    .padding(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "所问场景 · ${guidance.scene.label}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.cinnabar,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(p.gold),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = guidance.verdict,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.ink,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = guidance.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.ink,
                )
            }
        }
        if (!export.isCapturing) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                JbTinyAction(
                    text = if (expanded) "收起解读" else "展开解读",
                    onClick = onToggleExpand,
                    emphasized = !expanded,
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    JbTinyAction(
                        text = if (record.favorite) "已藏" else "收藏",
                        onClick = onToggleFavorite,
                        emphasized = record.favorite,
                    )
                    JbTinyAction(text = "分享", onClick = onShare)
                    if (expanded) {
                        JbTinyAction(
                            text = if (export.isSaving) "存图中" else "存图",
                            onClick = export.onSaveClick,
                        )
                    }
                    JbTinyAction(text = "删除", onClick = onDelete)
                }
            }
        }
    }
}