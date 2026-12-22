package com.jiaobei.app.core.divination

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneReadingCatalogTest {

    @Test
    fun `every pattern covers every question scene with complete non-blank copy`() {
        assertEquals(3, DivinationPattern.entries.size)
        assertEquals(9, QuestionScene.entries.size)

        for (pattern in DivinationPattern.entries) {
            val all = SceneReadingCatalog.all(pattern)
            assertEquals("pattern=${pattern.title}", QuestionScene.entries, all.map { it.scene })
            assertEquals(QuestionScene.entries.size, all.size)
            for (guidance in all) {
                assertTrue("${pattern.title}/${guidance.scene.label} verdict", guidance.verdict.length in 3..6)
                assertTrue("${pattern.title}/${guidance.scene.label} detail", guidance.detail.length >= 20)
                assertTrue("${pattern.title}/${guidance.scene.label} detail", guidance.detail.length <= 60)
            }
            assertEquals("each scene needs its own verdict", all.size, all.map { it.verdict }.toSet().size)
        }
    }

    @Test
    fun `all 27 pattern-scene combinations are distinct and deterministic`() {
        val details = mutableSetOf<String>()
        for (pattern in DivinationPattern.entries) {
            for (scene in QuestionScene.entries) {
                val first = SceneReadingCatalog.guidance(pattern, scene)
                val second = SceneReadingCatalog.guidance(pattern, scene)
                assertEquals(first, second)
                details += first.detail
            }
        }
        assertEquals(27, details.size)
        assertNotEquals(
            SceneReadingCatalog.guidance(DivinationPattern.SHENG_BEI, QuestionScene.CAREER),
            SceneReadingCatalog.guidance(DivinationPattern.YIN_BEI, QuestionScene.CAREER),
        )
    }

    @Test
    fun `representative guidance matches the expected scene nuance`() {
        assertEquals(
            "稳中有进",
            SceneReadingCatalog.guidance(DivinationPattern.SHENG_BEI, QuestionScene.CAREER).verdict,
        )
        assertEquals(
            "心意待明",
            SceneReadingCatalog.guidance(DivinationPattern.XIAO_BEI, QuestionScene.LOVE).verdict,
        )
        assertEquals(
            "守财为先",
            SceneReadingCatalog.guidance(DivinationPattern.YIN_BEI, QuestionScene.WEALTH).verdict,
        )
        assertTrue(
            SceneReadingCatalog.guidance(DivinationPattern.YIN_BEI, QuestionScene.HEALTH)
                .detail.contains("就医"),
        )
        assertTrue(
            SceneReadingCatalog.guidance(DivinationPattern.XIAO_BEI, QuestionScene.DECISION)
                .detail.contains("收窄"),
        )
    }

    @Test
    fun `scene metadata keys and labels are unique`() {
        assertEquals(QuestionScene.entries.size, QuestionScene.entries.map { it.key }.toSet().size)
        assertEquals(QuestionScene.entries.size, QuestionScene.entries.map { it.label }.toSet().size)
        for (scene in QuestionScene.entries) {
            assertTrue(scene.key.isNotBlank())
            assertTrue(scene.label.isNotBlank())
        }
    }
}
