package com.jiaobei.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SealMarkGlyphTest {

    @Test
    fun `single-character seals keep the large centered glyph`() {
        assertEquals(0.52f, sealGlyphScale("筊"), 0.0001f)
        assertEquals(0.60f, sealGlyphLineHeightScale("筊"), 0.0001f)
    }

    @Test
    fun `two-character fortune seals shrink so both characters fit inside the seal`() {
        for (label in listOf("上吉", "中平", "不利")) {
            val scale = sealGlyphScale(label)
            assertEquals(0.40f, scale, 0.0001f)
            assertEquals(0.48f, sealGlyphLineHeightScale(label), 0.0001f)
            assertTrue("two glyphs plus spacing must fit inside the square seal", 2f * scale <= 0.85f)
        }
    }
}
