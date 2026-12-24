package com.jiaobei.app.ui

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.jiaobei.app.ui.util.ResultImageSaver
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResultImageLegacySaveTest {

    @Test
    fun `android 9 save writes png file and avoids overwriting same second`() {
        val context = RuntimeEnvironment.getApplication()
        shadowOf(context).grantPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        val bitmap = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(62, 113, 104))
        val timestamp = 1798079415000L

        val first = runBlocking { ResultImageSaver.save(context, bitmap, "笑杯", timestamp) }
        val second = runBlocking { ResultImageSaver.save(context, bitmap, "笑杯", timestamp) }

        assertTrue(first.locationLabel.startsWith("Pictures/JiaoBei/筊杯_笑杯_"))
        assertTrue(second.fileName.endsWith("_1.png"))
        val firstFile = File(requireNotNull(requireNotNull(first.uri).path))
        val secondFile = File(requireNotNull(requireNotNull(second.uri).path))
        assertTrue(firstFile.isFile)
        assertTrue(secondFile.isFile)
        assertTrue(firstFile.length() > 0)
        val decoded = BitmapFactory.decodeFile(firstFile.absolutePath)
        assertNotNull(decoded)
        assertEquals(64, decoded.width)
        assertEquals(48, decoded.height)
        assertEquals(Color.rgb(62, 113, 104), decoded.getPixel(5, 5))
    }
}
