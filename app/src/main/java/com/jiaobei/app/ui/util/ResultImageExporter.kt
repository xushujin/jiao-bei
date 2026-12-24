package com.jiaobei.app.ui.util

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.jiaobei.app.core.share.ResultImageFileNamer
import com.jiaobei.app.ui.theme.JbPalette
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.util.concurrent.CancellationException
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val RESULT_IMAGE_ALBUM_DIR: String = "JiaoBei"
const val RESULT_IMAGE_MAX_WIDTH_PX: Int = 1440

/** Result of saving one exported result image. */
data class SavedResultImage(
    val fileName: String,
    val locationLabel: String,
    val uri: Uri?,
)

/**
 * Compose helper that captures [layer] (the rendered result card) and saves it as a real PNG
 * into the system gallery. On Android 10+ it writes through MediaStore without any permission;
 * on Android 9 it asks for WRITE_EXTERNAL_STORAGE only for that single save.
 */
@Immutable
data class ResultImageExportHandle(
    val isSaving: Boolean,
    val isCapturing: Boolean,
    val onSaveClick: () -> Unit,
)

@Composable
fun rememberResultImageExport(
    layer: GraphicsLayer,
    palette: JbPalette,
    patternTitle: String,
    onNotify: (String) -> Unit,
): ResultImageExportHandle {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val latestPalette by rememberUpdatedState(palette)
    val latestTitle by rememberUpdatedState(patternTitle)
    val latestNotify by rememberUpdatedState(onNotify)
    val latestDensity by rememberUpdatedState(density)
    var isSaving by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }

    val performSave: () -> Unit = {
        if (!isSaving) {
            isSaving = true
            isCapturing = true
            scope.launch {
                try {
                    // Let capture-mode recomposition and the full-height card draw land first.
                    repeat(2) { withFrameNanos { } }
                    val captured = layer.toImageBitmap().asAndroidBitmap()
                    isCapturing = false
                    val poster = composeResultPoster(
                        captured = captured,
                        palette = latestPalette,
                        density = latestDensity,
                    )
                    val saved = withContext(Dispatchers.IO) {
                        ResultImageSaver.save(
                            context = context,
                            bitmap = poster,
                            patternTitle = latestTitle,
                            timestampMillis = System.currentTimeMillis(),
                        )
                    }
                    latestNotify("图片已保存到相册：${saved.locationLabel}")
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (error: Exception) {
                    latestNotify("保存图片失败：${error.message ?: "请稍后重试"}")
                } finally {
                    isCapturing = false
                    isSaving = false
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            performSave()
        } else {
            latestNotify("未授予存储权限，无法保存图片")
        }
    }

    val onSaveClick: () -> Unit = {
        if (!isSaving) {
            val needsLegacyPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                ) != PackageManager.PERMISSION_GRANTED
            if (needsLegacyPermission) {
                permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                performSave()
            }
        }
    }

    return ResultImageExportHandle(
        isSaving = isSaving,
        isCapturing = isCapturing,
        onSaveClick = onSaveClick,
    )
}

/**
 * Composites the captured card onto the app's paper background, adds a soft shadow and returns
 * a PNG-ready bitmap whose visual style matches the current theme.
 */
fun composeResultPoster(
    captured: Bitmap,
    palette: JbPalette,
    density: Float,
    paddingDp: Float = 18f,
    cornerDp: Float = 24f,
): Bitmap {
    require(captured.width > 0 && captured.height > 0) { "Captured bitmap is empty" }
    // On Android 9+ GraphicsLayer.toImageBitmap() is backed by a hardware Bitmap
    // (Bitmap.createBitmap(Picture) with requiresHardwareAcceleration). A software
    // Canvas cannot draw a HARDWARE bitmap, so always copy it into a software
    // ARGB_8888 bitmap first. Bitmap.copy() supports HARDWARE -> ARGB_8888 readback.
    val source = captured.copy(Bitmap.Config.ARGB_8888, false)
        ?: throw IOException("无法读取结果卡片图像")
    val safeDensity = density.coerceIn(1f, 4f)
    val pad = (paddingDp * safeDensity).roundToInt().coerceAtLeast(16)
    val outWidth = source.width + pad * 2
    val outHeight = source.height + pad * 2
    val output = createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)

    val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f,
            0f,
            0f,
            outHeight.toFloat(),
            palette.paper.toArgb(),
            palette.paperDeep.toArgb(),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, outWidth.toFloat(), outHeight.toFloat(), paperPaint)

    // Soft top-center glow, deterministic paper fibers and corner clouds (mirrors FolkPaperBackground).
    val glowColor = palette.highlight.copy(alpha = if (palette.isDark) 0.055f else 0.35f).toArgb()
    val glowCenterY = outHeight * 0.24f
    val glowRadius = outWidth * 0.72f
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            outWidth * 0.5f,
            glowCenterY,
            glowRadius,
            glowColor,
            glowColor and 0x00FFFFFF,
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawCircle(outWidth * 0.5f, glowCenterY, glowRadius, glowPaint)
    val fiberColor = palette.ink.copy(alpha = if (palette.isDark) 0.10f else 0.055f).toArgb()
    val fiberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fiberColor
        strokeCap = Paint.Cap.ROUND
    }
    var seed = 20261222
    fun next(): Float {
        seed = seed * 1664525 + 1013904223
        return ((seed ushr 8) and 0xFFFF) / 65535f
    }
    repeat(46) {
        val x = next() * outWidth
        val y = next() * outHeight
        val length = (18f + next() * 64f) * safeDensity
        val angle = (next() - 0.5f) * 0.7f
        fiberPaint.strokeWidth = 1.1f * safeDensity
        canvas.drawLine(
            x,
            y,
            x + cos(angle) * length,
            y + sin(angle) * length,
            fiberPaint,
        )
    }
    val dotAlpha = (((fiberColor ushr 24) * 0.7f).roundToInt()).coerceIn(0, 255)
    fiberPaint.color = (fiberColor and 0x00FFFFFF) or (dotAlpha shl 24)
    repeat(95) {
        canvas.drawCircle(
            next() * outWidth,
            next() * outHeight,
            (0.8f + next() * 1.5f) * safeDensity,
            fiberPaint,
        )
    }
    val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.gold.copy(alpha = if (palette.isDark) 0.13f else 0.16f).toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * safeDensity
    }
    val cloudSize = 44f * safeDensity
    val topRight = RectF(outWidth - cloudSize - 8f * safeDensity, 8f * safeDensity, outWidth - 8f * safeDensity, cloudSize + 8f * safeDensity)
    for (i in 0..2) {
        val inset = i * 8f * safeDensity
        canvas.drawArc(
            RectF(topRight.left + inset, topRight.top, topRight.right, topRight.bottom - inset),
            180f,
            90f,
            false,
            cloudPaint,
        )
    }
    val bottomLeft = RectF(8f * safeDensity, outHeight - cloudSize - 8f * safeDensity, cloudSize + 8f * safeDensity, outHeight - 8f * safeDensity)
    for (i in 0..2) {
        val inset = i * 7f * safeDensity
        canvas.drawArc(
            RectF(bottomLeft.left, bottomLeft.top + inset, bottomLeft.right - inset, bottomLeft.bottom),
            0f,
            90f,
            false,
            cloudPaint,
        )
    }

    val cardRect = RectF(
        pad.toFloat(),
        pad.toFloat(),
        (pad + source.width).toFloat(),
        (pad + source.height).toFloat(),
    )
    val radius = cornerDp * safeDensity
    val shadowArgb = palette.shadow.toArgb()
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (step in 3 downTo 1) {
        shadowPaint.color = (shadowArgb and 0x00FFFFFF) or ((18 + step * 10) shl 24)
        val offset = step * 1.6f * safeDensity
        canvas.drawRoundRect(
            RectF(cardRect.left, cardRect.top + offset, cardRect.right, cardRect.bottom + offset),
            radius,
            radius,
            shadowPaint,
        )
    }
    canvas.drawBitmap(source, pad.toFloat(), pad.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG))

    if (outWidth > RESULT_IMAGE_MAX_WIDTH_PX) {
        val scaledHeight = (outHeight * (RESULT_IMAGE_MAX_WIDTH_PX / outWidth.toFloat())).roundToInt()
        val scaled = output.scale(RESULT_IMAGE_MAX_WIDTH_PX, scaledHeight, filter = true)
        if (scaled !== output) output.recycle()
        return scaled
    }
    return output
}

/** Writes result PNGs into the system Pictures/JiaoBei album. */
object ResultImageSaver {
    private const val MIME_PNG: String = "image/png"

    suspend fun save(
        context: Context,
        bitmap: Bitmap,
        patternTitle: String,
        timestampMillis: Long,
    ): SavedResultImage = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveWithMediaStore(
                context = context,
                bitmap = bitmap,
                patternTitle = patternTitle,
                timestampMillis = timestampMillis,
            )
        } else {
            saveLegacyPictures(
                context = context,
                bitmap = bitmap,
                patternTitle = patternTitle,
                timestampMillis = timestampMillis,
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveWithMediaStore(
        context: Context,
        bitmap: Bitmap,
        patternTitle: String,
        timestampMillis: Long,
    ): SavedResultImage {
        val resolver = context.contentResolver
        val fileName = ResultImageFileNamer.fileName(patternTitle, timestampMillis)
        val relativePath = "${Environment.DIRECTORY_PICTURES}/$RESULT_IMAGE_ALBUM_DIR"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, MIME_PNG)
            put(MediaStore.Images.Media.RELATIVE_PATH, relativePath)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values)
            ?: throw IOException("无法在系统相册创建图片")
        try {
            val output = resolver.openOutputStream(uri)
                ?: throw IOException("无法打开相册输出流")
            output.use { writePng(bitmap, it) }
            val publish = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, publish, null, null)
        } catch (error: Exception) {
            try {
                resolver.delete(uri, null, null)
            } catch (_: Exception) {
                // Best-effort cleanup of the pending MediaStore row.
            }
            throw error
        }
        return SavedResultImage(
            fileName = fileName,
            locationLabel = "$relativePath/$fileName",
            uri = uri,
        )
    }

    private fun saveLegacyPictures(
        context: Context,
        bitmap: Bitmap,
        patternTitle: String,
        timestampMillis: Long,
    ): SavedResultImage {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            throw SecurityException("缺少存储权限")
        }
        @Suppress("DEPRECATION")
        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val albumDir = File(picturesDir, RESULT_IMAGE_ALBUM_DIR)
        if (!albumDir.isDirectory && !albumDir.mkdirs()) {
            throw IOException("无法创建相册目录")
        }
        val target = ResultImageFileNamer.uniqueFile(
            directory = albumDir,
            patternTitle = patternTitle,
            timestampMillis = timestampMillis,
        )
        FileOutputStream(target).use { output -> writePng(bitmap, output) }
        MediaScannerConnection.scanFile(
            context,
            arrayOf(target.absolutePath),
            arrayOf(MIME_PNG),
            null,
        )
        return SavedResultImage(
            fileName = target.name,
            locationLabel = "${Environment.DIRECTORY_PICTURES}/$RESULT_IMAGE_ALBUM_DIR/${target.name}",
            uri = Uri.fromFile(target),
        )
    }

    /** Real PNG encoder shared by both storage channels; also asserted in unit tests. */
    fun writePng(bitmap: Bitmap, output: OutputStream) {
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
            throw IOException("PNG 编码失败")
        }
    }
}