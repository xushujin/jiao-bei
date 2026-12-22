package com.jiaobei.app.core.divination

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultInterpreterTest {

    @Test
    fun `all four ordered two-cup outcomes map to the three traditional readings`() {
        val expected = mapOf(
            listOf(CupFace.YANG, CupFace.YIN) to DivinationPattern.SHENG_BEI,
            listOf(CupFace.YIN, CupFace.YANG) to DivinationPattern.SHENG_BEI,
            listOf(CupFace.YANG, CupFace.YANG) to DivinationPattern.XIAO_BEI,
            listOf(CupFace.YIN, CupFace.YIN) to DivinationPattern.YIN_BEI,
        )
        assertEquals(4, expected.size)
        assertEquals(2, CUP_COUNT)

        for ((faces, pattern) in expected) {
            val reading = ResultInterpreter.interpret(faces)
            assertEquals("faces=$faces", pattern, reading.pattern)
            assertEquals(2, reading.faces.size)
            assertEquals(2, reading.yangCount + reading.yinCount)
        }
    }

    @Test
    fun `two-cup counts match the interpreted pattern`() {
        val sheng = ResultInterpreter.interpret(listOf(CupFace.YANG, CupFace.YIN))
        assertEquals(1, sheng.yangCount)
        assertEquals(1, sheng.yinCount)

        val xiao = ResultInterpreter.interpret(listOf(CupFace.YANG, CupFace.YANG))
        assertEquals(2, xiao.yangCount)
        assertEquals(0, xiao.yinCount)

        val yin = ResultInterpreter.interpret(listOf(CupFace.YIN, CupFace.YIN))
        assertEquals(0, yin.yangCount)
        assertEquals(2, yin.yinCount)
    }

    @Test
    fun `face order does not change the reading`() {
        val a = ResultInterpreter.interpret(listOf(CupFace.YANG, CupFace.YIN))
        val b = ResultInterpreter.interpret(listOf(CupFace.YIN, CupFace.YANG))
        assertEquals(DivinationPattern.SHENG_BEI, a.pattern)
        assertEquals(a.pattern, b.pattern)
        assertEquals(listOf(CupFace.YANG, CupFace.YIN), a.faces)
        assertEquals(listOf(CupFace.YIN, CupFace.YANG), b.faces)
    }

    @Test
    fun `every pattern is reachable and has complete non-blank copy`() {
        val reachable = mutableSetOf<DivinationPattern>()
        for (a in CupFace.entries) for (b in CupFace.entries) {
            reachable += ResultInterpreter.interpret(listOf(a, b)).pattern
        }
        assertEquals(DivinationPattern.entries.toSet(), reachable)
        assertEquals(3, DivinationPattern.entries.size)
        for (pattern in DivinationPattern.entries) {
            assertTrue(pattern.key.isNotBlank())
            assertTrue(pattern.title.isNotBlank())
            assertTrue(pattern.fortune.label.isNotBlank())
            assertTrue(pattern.verse.isNotBlank())
            assertTrue(pattern.interpretation.length >= 20)
            assertTrue(pattern.advice.length >= 10)
        }
        assertEquals(DivinationPattern.entries.size, DivinationPattern.entries.map { it.key }.toSet().size)
        assertEquals(DivinationPattern.entries.size, DivinationPattern.entries.map { it.title }.toSet().size)
    }

    @Test
    fun `pattern keys round trip`() {
        for (pattern in DivinationPattern.entries) {
            assertEquals(pattern, DivinationPattern.fromKey(pattern.key))
        }
        assertEquals(null, DivinationPattern.fromKey("three_sheng"))
    }

    @Test
    fun `face storage keys round trip`() {
        assertEquals(2, CupFace.entries.size)
        for (face in CupFace.entries) {
            assertEquals(face, CupFace.fromStorageKey(face.storageKey))
        }
        assertEquals(null, CupFace.fromStorageKey("SHENG"))
        assertEquals(null, CupFace.fromStorageKey("YANG_OR_SOMETHING_ELSE"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `one face is rejected`() {
        ResultInterpreter.interpret(listOf(CupFace.YANG))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `three faces are rejected`() {
        ResultInterpreter.interpret(listOf(CupFace.YANG, CupFace.YIN, CupFace.YANG))
    }

    @Test
    fun `patterns cover the three used fortune tones with matching copy`() {
        val tones = DivinationPattern.entries.map { it.fortune.tone }.toSet()
        assertEquals(setOf(FortuneTone.POSITIVE, FortuneTone.NEUTRAL, FortuneTone.NEGATIVE), tones)
        assertEquals(Fortune.GOOD, DivinationPattern.SHENG_BEI.fortune)
        assertEquals(Fortune.FAIR, DivinationPattern.XIAO_BEI.fortune)
        assertEquals(Fortune.UNFAVORABLE, DivinationPattern.YIN_BEI.fortune)
        assertTrue(DivinationPattern.SHENG_BEI.verse.contains("圣"))
        assertTrue(DivinationPattern.XIAO_BEI.verse.contains("笑"))
        assertTrue(DivinationPattern.YIN_BEI.advice.contains("停"))
        assertFalse(DivinationPattern.YIN_BEI.interpretation.isBlank())
        assertNotNull(DivinationPattern.fromKey("xiao_bei"))
    }
}