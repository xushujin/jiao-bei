package com.jiaobei.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import com.jiaobei.app.core.divination.CupFace
import com.jiaobei.app.core.divination.DivinationPattern
import com.jiaobei.app.core.divination.DivinationReading
import com.jiaobei.app.core.divination.QuestionScene
import com.jiaobei.app.core.divination.TossSource
import com.jiaobei.app.core.share.ResultImageFileNamer
import com.jiaobei.app.data.settings.ThemeId
import com.jiaobei.app.ui.screens.ResultSheet
import com.jiaobei.app.ui.theme.JiaoBeiTheme
import com.jiaobei.app.ui.theme.JbPalettes
import com.jiaobei.app.ui.util.ResultImageSaver
import com.jiaobei.app.ui.util.composeResultPoster
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResultImageExportTest {

    @Test
    fun `result sheet renders full poster png matching theme composition`() {
        var layer: GraphicsLayer? = null
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val composeView = ComposeView(activity)
        activity.setContentView(composeView)
        composeView.setContent {
            JiaoBeiTheme(themeId = ThemeId.CINNABAR) {
                CaptureHarness(onLayer = { layer = it })
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        val root = activity.window.decorView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1179, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2556, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1179, 2556)
        val screenCanvas = Bitmap.createBitmap(1179, 2556, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(screenCanvas))
        shadowOf(Looper.getMainLooper()).idle()

        val capture = requireNotNull(layer)
        val snapshot = runBlocking { capture.toImageBitmap() }.asAndroidBitmap()
        println("SNAPSHOT_SIZE=${snapshot.width}x${snapshot.height}")
        assertTrue("captured width should be positive", snapshot.width > 0)
        assertTrue("captured height should exceed 400dp scroll viewport", snapshot.height > 400 * 3)

        val poster = composeResultPoster(
            captured = snapshot,
            palette = JbPalettes.Cinnabar,
            density = 3f,
        )
        val outDir = File(System.getProperty("user.dir"), "build/reports").apply { mkdirs() }
        val outFile = File(outDir, "result-image-preview.png")
        FileOutputStream(outFile).use { ResultImageSaver.writePng(poster, it) }
        println("POSTER_FILE=${outFile.absolutePath} SIZE=${poster.width}x${poster.height} SNAPSHOT=${snapshot.width}x${snapshot.height}")

        // Verify the real binary on disk, not just in-memory compression.
        val bytes = outFile.readBytes()
        assertTrue(bytes.size > 10_000)
        val pngSignature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        assertTrue(bytes.copyOfRange(0, 8).contentEquals(pngSignature))
        val ihdrWidth = readInt(bytes, 16)
        val ihdrHeight = readInt(bytes, 20)
        assertEquals(poster.width, ihdrWidth)
        assertEquals(poster.height, ihdrHeight)
        assertEquals(8, bytes[24].toInt())
        assertEquals(6, bytes[25].toInt()) // RGBA PNG

        val decoded = BitmapFactory.decodeFile(outFile.absolutePath)
        assertNotNull(decoded)
        assertEquals(poster.width, decoded.width)
        assertEquals(poster.height, decoded.height)
        assertTrue("PNG must not be transparent at paper corner", Color.alpha(decoded.getPixel(2, 2)) == 255)

        var darkInk = 0
        var paperPixels = 0
        var cinnabarPixels = 0
        val step = 3
        var y = 0
        while (y < decoded.height) {
            var x = 0
            while (x < decoded.width) {
                val c = decoded.getPixel(x, y)
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                if (r < 100 && g < 80 && b < 70) darkInk++
                if (r > 210 && g > 190 && b > 150) paperPixels++
                if (r > 130 && g < 95 && b < 85) cinnabarPixels++
                x += step
            }
            y += step
        }
        println("POSTER_STATS darkInk=$darkInk paper=$paperPixels cinnabar=$cinnabarPixels bytes=${bytes.size}")
        assertTrue("poster should contain dark ink text", darkInk > 1500)
        assertTrue("poster should contain warm paper background", paperPixels > 3000)
        assertTrue("poster should contain cinnabar accents", cinnabarPixels > 120)
    }

    @Test
    fun `poster composer pads captured card and clamps oversized width`() {
        val card = Bitmap.createBitmap(300, 500, Bitmap.Config.ARGB_8888)
        card.eraseColor(Color.RED)
        val poster = composeResultPoster(card, JbPalettes.Indigo, density = 1f, paddingDp = 20f)
        assertEquals(340, poster.width)
        assertEquals(540, poster.height)
        assertEquals(Color.RED, poster.getPixel(170, 270))
        val bg = poster.getPixel(1, 1)
        assertEquals(255, Color.alpha(bg))
        assertTrue(Color.red(bg) in 215..250 && Color.green(bg) in 220..250 && Color.blue(bg) in 210..245)
    }

    @Test
    fun `saver writes a real decodable png to MediaStore on Android 10 plus`() {
        val context = RuntimeEnvironment.getApplication()
        val bitmap = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(181, 51, 40))
        val timestamp = 1798079415000L
        val saved = runBlocking {
            ResultImageSaver.save(context, bitmap, "圣杯", timestamp)
        }
        assertEquals(ResultImageFileNamer.fileName("圣杯", timestamp), saved.fileName)
        assertEquals("Pictures/JiaoBei/${saved.fileName}", saved.locationLabel)
        val uri = saved.uri
        assertNotNull(uri)
        val decoded = context.contentResolver.openInputStream(uri!!)?.use { BitmapFactory.decodeStream(it) }
        assertNotNull(decoded)
        assertEquals(120, decoded!!.width)
        assertEquals(80, decoded.height)
        assertEquals(Color.rgb(181, 51, 40), decoded.getPixel(10, 10))
    }

    @Test
    fun `poster composer scales output down to max width`() {
        val card = Bitmap.createBitmap(1600, 800, Bitmap.Config.ARGB_8888)
        card.eraseColor(Color.BLUE)
        val poster = composeResultPoster(card, JbPalettes.Lacquer, density = 1f, paddingDp = 20f)
        assertEquals(1440, poster.width)
        assertEquals(738, poster.height)
    }

    private fun readInt(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)
}

@Composable
private fun CaptureHarness(onLayer: (GraphicsLayer) -> Unit) {
    val layer = rememberGraphicsLayer()
    onLayer(layer)
    Box(
        modifier = Modifier
            .requiredWidth(365.dp)
            .height(400.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        ResultSheet(
            question = "该不该离职？",
            reading = DivinationReading(
                faces = listOf(CupFace.YANG, CupFace.YIN),
                pattern = DivinationPattern.SHENG_BEI,
            ),
            source = TossSource.SHAKE,
            selectedScene = QuestionScene.CAREER,
            onSelectScene = {},
            compact = true,
            tight = false,
            cupSize = 50.dp,
            pad = 16.dp,
            gap = 7.dp,
            captureMode = true,
            savingImage = false,
            onDismiss = {},
            onNewQuestion = {},
            onShare = {},
            onSaveImage = {},
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                },
        )
    }
}
