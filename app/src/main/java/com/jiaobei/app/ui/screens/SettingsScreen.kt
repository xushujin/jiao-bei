package com.jiaobei.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiaobei.app.data.settings.AppSettings
import com.jiaobei.app.data.settings.ThemeId
import com.jiaobei.app.ui.components.JbPageTitle
import com.jiaobei.app.ui.components.JbPaperCard
import com.jiaobei.app.ui.components.JbSecondaryButton
import com.jiaobei.app.ui.components.JbSectionLabel
import com.jiaobei.app.ui.components.JbSettingRow
import com.jiaobei.app.ui.components.JbSoftDivider
import com.jiaobei.app.ui.theme.JbPalette
import com.jiaobei.app.ui.theme.JbPalettes
import com.jiaobei.app.ui.theme.JbTheme

@Composable
fun SettingsScreen(
    settings: AppSettings,
    recordCount: Int,
    onSelectTheme: (ThemeId) -> Unit,
    onShakeEnabledChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onOpenHistory: () -> Unit,
) {
    val p = JbTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(6.dp))
        JbPageTitle(
            title = "设置",
            subtitle = "配色与感应偏好即时生效，统一保存在本机 DataStore",
        )
        Spacer(Modifier.height(16.dp))
        JbSectionLabel("配色主题")
        Spacer(Modifier.height(4.dp))
        Text(
            text = "当前：${p.displayName}。切换后全局即时生效，重启应用后仍保留。",
            style = MaterialTheme.typography.bodySmall,
            color = p.inkMuted,
        )
        Spacer(Modifier.height(10.dp))
        val palettes = JbPalettes.all
        palettes.chunked(2).forEachIndexed { index, rowPalettes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowPalettes.forEach { palette ->
                    ThemeOptionCard(
                        palette = palette,
                        selected = palette.id == settings.theme,
                        onClick = { onSelectTheme(palette.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowPalettes.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
            if (index < palettes.chunked(2).lastIndex) {
                Spacer(Modifier.height(10.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        JbPaperCard(
            modifier = Modifier.fillMaxWidth(),
            corner = 22.dp,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        ) {
            JbSectionLabel("感应与触感")
            Spacer(Modifier.height(8.dp))
            JbSettingRow(
                title = "摇动投掷",
                subtitle = "只识别上下晃动，左右晃动不触发（陀螺仪辅助）；缺失或关闭时用按钮",
                checked = settings.shakeEnabled,
                onCheckedChange = onShakeEnabledChange,
            )
            JbSoftDivider()
            JbSettingRow(
                title = "触感反馈",
                subtitle = "开始投掷时给予一次轻震提示",
                checked = settings.hapticsEnabled,
                onCheckedChange = onHapticsEnabledChange,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "传感器不需要运行时权限；应用不读取、不上传传感器数据，方向与摇动判定只在内存中完成。",
                style = MaterialTheme.typography.bodySmall,
                color = p.inkMuted,
            )
        }
        Spacer(Modifier.height(14.dp))
        JbPaperCard(
            modifier = Modifier.fillMaxWidth(),
            corner = 22.dp,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        ) {
            JbSectionLabel("本机数据")
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "卦录与收藏",
                        style = MaterialTheme.typography.titleMedium,
                        color = p.ink,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "现有 $recordCount 条 · SQLite schema v3 · 仅存本机",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.inkMuted,
                    )
                }
                Spacer(Modifier.width(10.dp))
                JbSecondaryButton(
                    text = "查看卦录",
                    onClick = onOpenHistory,
                    glyph = "录",
                )
            }
            Spacer(Modifier.height(12.dp))
            JbSoftDivider()
            Spacer(Modifier.height(12.dp))
            Text(
                text = "主题、摇动开关与触感开关只有 DataStore 这一处设置源，界面不保存第二份副本；数据库升级只走显式迁移，不做破坏性重建。",
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = p.inkMuted,
            )
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ThemeOptionCard(
    palette: JbPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = JbTheme.palette
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(palette.surfaceRaised, palette.surface)))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) p.cinnabar else p.goldSoft.copy(alpha = 0.42f),
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(11.dp),
    ) {
        val previewShape = RoundedCornerShape(12.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(previewShape)
                .background(Brush.verticalGradient(listOf(palette.paper, palette.paperDeep)))
                .border(1.dp, palette.goldSoft.copy(alpha = 0.45f), previewShape),
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    color = palette.gold.copy(alpha = 0.20f),
                    radius = size.minDimension * 0.62f,
                    center = Offset(size.width * 0.86f, size.height * 0.72f),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val sealShape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(sealShape)
                        .background(Brush.verticalGradient(listOf(palette.cinnabar, palette.cinnabarDeep)))
                        .border(1.dp, palette.goldSoft.copy(alpha = 0.8f), sealShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "筊",
                        color = palette.onCinnabar,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Box(
                        Modifier
                            .width(44.dp)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.ink.copy(alpha = 0.72f)),
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .width(28.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.inkMuted.copy(alpha = 0.55f)),
                    )
                }
                Box(
                    Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(palette.gold),
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.cinnabar)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "已选",
                        color = p.onCinnabar,
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = palette.displayName,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = p.ink,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = palette.subtitle,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            color = p.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}