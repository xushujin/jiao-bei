package com.jiaobei.app.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jiaobei.app.core.update.ByteSizeFormatter
import com.jiaobei.app.core.update.ReleaseNotesFormatter
import com.jiaobei.app.ui.components.BrandLogo
import com.jiaobei.app.ui.components.JbLinearProgress
import com.jiaobei.app.ui.components.JbPageTitle
import com.jiaobei.app.ui.components.JbPaperCard
import com.jiaobei.app.ui.components.JbPrimaryButton
import com.jiaobei.app.ui.components.JbSecondaryButton
import com.jiaobei.app.ui.components.JbSectionLabel
import com.jiaobei.app.ui.components.JbSoftDivider
import com.jiaobei.app.ui.components.SealMark
import com.jiaobei.app.ui.theme.JbTheme
import com.jiaobei.app.ui.util.findActivity
import com.jiaobei.app.update.UpdateInstaller
import com.jiaobei.app.update.UpdateState

@Composable
fun AboutScreen(
    updateState: UpdateState,
    updateSourceLabel: String,
    versionName: String,
    versionCode: Long,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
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
            title = "关于",
            subtitle = "应用信息、支持范围、权限说明与应用内更新",
        )
        Spacer(Modifier.height(16.dp))

        // App identity + version.
        JbPaperCard(
            modifier = Modifier.fillMaxWidth(),
            corner = 24.dp,
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandLogo(size = 68.dp, corner = 21.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "筊杯",
                        style = MaterialTheme.typography.headlineLarge,
                        color = p.ink,
                        letterSpacing = 4.sp,
                    )
                    Text(
                        text = "JIAOBEI · 二筊问卜",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        letterSpacing = 3.sp,
                        color = p.gold,
                    )
                    Spacer(Modifier.height(8.dp))
                    val versionShape = RoundedCornerShape(50)
                    Row(
                        modifier = Modifier
                            .clip(versionShape)
                            .background(p.cinnabar.copy(alpha = if (p.isDark) 0.22f else 0.10f))
                            .border(1.dp, p.cinnabar.copy(alpha = 0.38f), versionShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "版本 v$versionName",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.cinnabar,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "build $versionCode",
                            fontSize = 11.sp,
                            color = p.inkMuted,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "写下心中所问，上下摇动手机或以按钮投掷二枚筊杯，落定后自动弹出阴杯、笑杯、圣杯结果与简明民俗解读。随机结果、卦象解读与卦录都在本机完成。",
                style = MaterialTheme.typography.bodyMedium,
                color = p.inkMuted,
            )
        }
        Spacer(Modifier.height(14.dp))

        InfoCard(
            title = "技术栈",
            glyph = "栈",
            rows = listOf(
                "语言与界面" to "Kotlin 2.5.0 · Jetpack Compose（BOM 2026.12.00）· Material 3",
                "架构" to "单 Activity · ViewModel · StateFlow · 手写 AppContainer（无 DI 框架）",
                "存储" to "SQLiteOpenHelper（schema v3，显式迁移）+ DataStore Preferences",
                "更新" to "GitHub Releases REST API · HttpURLConnection · SHA-256 校验 · FileProvider 安装",
                "构建" to "AGP 9.5.3 · Gradle 9.9.4 · JDK 17 字节码 · minSdk 28 / compileSdk 37.2",
            ),
            footer = "未引入第三方 UI 库、DI 框架、网络库或 ORM；仅使用官方 AndroidX / Jetpack 与 kotlinx.coroutines。",
        )
        Spacer(Modifier.height(14.dp))

        InfoCard(
            title = "支持范围",
            glyph = "域",
            rows = listOf(
                "系统与语言" to "Android 9.0 及以上（API 28–37）· 简体中文",
                "核心玩法" to "二枚筊杯独立均匀随机（SecureRandom）；4 种有序结果归并为 3 种卦象（圣杯 / 笑杯 / 阴杯）",
                "投掷方式" to "默认上下摇动（加速度计按重力方向识别，陀螺仪辅助；左右晃动不触发）；传感器缺失、注册失败或关闭时降级为手动按钮",
                "其他功能" to "四套拟态民俗配色全局切换、落筊结果自动弹出、真实筊杯落台动画与音效、结果保存为图片到相册、悬浮底栏滑块动效、卦录收藏与删除、文本分享、应用内更新",
                "更新限制" to "仅 Release 包可接收后续更新；更新包须包名一致、签名一致且 versionCode 高于当前版本",
            ),
            footer = "问筊是传统民俗文化体验，解读仅供自省与娱乐参考，不构成医疗、法律、投资等专业建议。",
        )
        Spacer(Modifier.height(14.dp))

        InfoCard(
            title = "权限说明",
            glyph = "权",
            rows = listOf(
                "INTERNET" to "仅用于检查 GitHub Releases、读取 SHA256SUMS.txt 与下载更新 APK；问筊与卦录完全离线可用。",
                "REQUEST_INSTALL_PACKAGES" to "仅用于调起系统安装器安装已校验的更新；需你在系统设置中允许“安装未知应用”，应用不会静默安装。",
                "加速度计 / 陀螺仪" to "不属于运行时权限；Manifest 声明为非必需。加速度计用于判断上下晃动方向，陀螺仪仅作可选辅助。仅在内存中检测，不采集、不存储、不上传传感器数据。",
                "WRITE_EXTERNAL_STORAGE（仅 Android 9）" to "仅 Android 9 保存卦象图片到相册时申请一次；Android 10 及以上通过 MediaStore 写入 Pictures/JiaoBei，无需存储权限。拒绝授权不影响问筊、卦录与其他功能。",
                "未申请" to "位置、相机、麦克风、通讯录等权限均未申请；不读取相册或外部存储中的其他文件。",
            ),
        )
        Spacer(Modifier.height(18.dp))

        JbSectionLabel("应用内更新")
        Spacer(Modifier.height(5.dp))
        Text(
            text = "更新源：GitHub Releases · $updateSourceLabel",
            style = MaterialTheme.typography.bodySmall,
            color = p.inkMuted,
        )
        Spacer(Modifier.height(10.dp))
        JbPaperCard(
            modifier = Modifier.fillMaxWidth(),
            corner = 22.dp,
            contentPadding = PaddingValues(18.dp),
        ) {
            UpdatePanel(
                updateState = updateState,
                versionName = versionName,
                versionCode = versionCode,
                onCheckUpdate = onCheckUpdate,
                onDownloadUpdate = onDownloadUpdate,
                onCancelDownload = onCancelDownload,
            )
        }
        Spacer(Modifier.height(20.dp))
        JbSoftDivider()
        Spacer(Modifier.height(14.dp))
        Text(
            text = "筊杯 JiaoBei · 以二筊落定，以一心自省",
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun InfoCard(
    title: String,
    glyph: String,
    rows: List<Pair<String, String>>,
    footer: String? = null,
) {
    val p = JbTheme.palette
    JbPaperCard(
        modifier = Modifier.fillMaxWidth(),
        corner = 22.dp,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SealMark(size = 28.dp, glyph = glyph)
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = p.ink,
            )
        }
        Spacer(Modifier.height(12.dp))
        rows.forEachIndexed { index, row ->
            if (index > 0) {
                Spacer(Modifier.height(10.dp))
                JbSoftDivider()
                Spacer(Modifier.height(10.dp))
            }
            Text(
                text = row.first,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = p.cinnabar,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = row.second,
                style = MaterialTheme.typography.bodyMedium,
                color = p.ink,
            )
        }
        if (footer != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = p.inkMuted,
            )
        }
    }
}

@Composable
private fun UpdatePanel(
    updateState: UpdateState,
    versionName: String,
    versionCode: Long,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
) {
    val p = JbTheme.palette
    val context = LocalContext.current
    var installNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(updateState) {
        if (updateState !is UpdateState.Ready) installNotice = null
    }

    when (updateState) {
        UpdateState.Idle -> {
            Text(
                text = "当前版本 v$versionName（build $versionCode）。点击检查 GitHub 最新 Release，仅当存在更高版本时提供下载。",
                style = MaterialTheme.typography.bodyMedium,
                color = p.inkMuted,
            )
            Spacer(Modifier.height(14.dp))
            JbPrimaryButton(
                text = "检查更新",
                onClick = onCheckUpdate,
                glyph = "检",
                modifier = Modifier.fillMaxWidth(),
            )
        }
        UpdateState.Checking -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = p.cinnabar,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "正在检查最新 Release…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.ink,
                )
            }
            Spacer(Modifier.height(14.dp))
            JbSecondaryButton(
                text = "检查中…",
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        is UpdateState.UpToDate -> {
            StatusRow(
                title = "已是最新版本",
                detail = "当前 v$versionName，GitHub 最新版本为 v${updateState.latestVersion}。",
                toneColor = p.jade,
            )
            Spacer(Modifier.height(14.dp))
            JbSecondaryButton(
                text = "重新检查",
                onClick = onCheckUpdate,
                glyph = "检",
                modifier = Modifier.fillMaxWidth(),
            )
        }
        is UpdateState.Available -> {
            val release = updateState.release
            StatusRow(
                title = "发现新版本 v${release.version}",
                detail = release.title.trim().takeIf { it.isNotEmpty() && it != release.tagName }
                    ?: "GitHub Release ${release.tagName}",
                toneColor = p.cinnabar,
            )
            val notes = remember(release.notes) { ReleaseNotesFormatter.plain(release.notes, 360) }
            if (notes.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                val notesShape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(notesShape)
                        .background(p.paperDeep.copy(alpha = 0.40f))
                        .border(1.dp, p.goldSoft.copy(alpha = 0.28f), notesShape)
                        .padding(12.dp),
                ) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 19.sp,
                        color = p.inkMuted,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            val sizeText = ByteSizeFormatter.format(release.apk.sizeBytes)
            Text(
                text = "安装包：${release.apk.name} · $sizeText\nSHA-256：${ByteSizeFormatter.shortSha(updateState.sha256)}",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 18.sp,
                color = p.inkMuted,
            )
            Spacer(Modifier.height(14.dp))
            JbPrimaryButton(
                text = "下载更新",
                onClick = onDownloadUpdate,
                glyph = "载",
                modifier = Modifier.fillMaxWidth(),
            )
        }
        is UpdateState.Downloading -> {
            val percent = updateState.percent
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "正在下载 v${updateState.release.version}",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (percent != null) "$percent%" else "…",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = p.cinnabar,
                )
            }
            Spacer(Modifier.height(10.dp))
            JbLinearProgress(progress = if (percent != null) percent / 100f else null)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${ByteSizeFormatter.format(updateState.downloadedBytes)} / ${ByteSizeFormatter.format(updateState.totalBytes)} · ${updateState.release.apk.name}",
                fontSize = 11.sp,
                lineHeight = 17.sp,
                color = p.inkMuted,
            )
            Spacer(Modifier.height(14.dp))
            JbSecondaryButton(
                text = "取消下载",
                onClick = onCancelDownload,
                glyph = "止",
                modifier = Modifier.fillMaxWidth(),
            )
        }
        is UpdateState.Verifying -> {
            Text(
                text = "正在校验更新包",
                style = MaterialTheme.typography.titleMedium,
                color = p.ink,
            )
            Spacer(Modifier.height(10.dp))
            JbLinearProgress(progress = null)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "核对 SHA-256 摘要，并检查 APK 包名、签名证书与 versionCode…",
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = p.inkMuted,
            )
        }
        is UpdateState.Ready -> {
            StatusRow(
                title = "更新包已就绪 v${updateState.release.version}",
                detail = "已通过 SHA-256、包名、签名与 versionCode 校验，将打开系统安装器。",
                toneColor = p.jade,
            )
            Spacer(Modifier.height(14.dp))
            JbPrimaryButton(
                text = "安装更新",
                onClick = {
                    val activity = context.findActivity()
                    installNotice = if (activity == null) {
                        "无法获取当前界面，安装未启动"
                    } else {
                        when (val result = UpdateInstaller.install(activity, updateState.apkFile)) {
                            UpdateInstaller.LaunchResult.Launched ->
                                "已打开系统安装器，请按系统提示完成安装。"
                            UpdateInstaller.LaunchResult.NeedsPermission ->
                                "请先允许“安装未知应用”，返回本页后再点“安装更新”。"
                            is UpdateInstaller.LaunchResult.Failed -> result.message
                        }
                    }
                },
                glyph = "装",
                modifier = Modifier.fillMaxWidth(),
            )
            val notice = installNotice
            if (notice != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = notice,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = p.cinnabar,
                )
            }
        }
        is UpdateState.Failed -> {
            StatusRow(
                title = "更新未完成",
                detail = updateState.message,
                toneColor = p.cinnabar,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (updateState.canRetry) {
                    JbPrimaryButton(
                        text = "重试下载",
                        onClick = onDownloadUpdate,
                        glyph = "试",
                        modifier = Modifier.weight(1f),
                    )
                    JbSecondaryButton(
                        text = "重新检查",
                        onClick = onCheckUpdate,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    JbPrimaryButton(
                        text = "重新检查",
                        onClick = onCheckUpdate,
                        glyph = "检",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusRow(
    title: String,
    detail: String,
    toneColor: Color,
) {
    val p = JbTheme.palette
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 4.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(toneColor),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = p.ink,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = p.inkMuted,
            )
        }
    }
}