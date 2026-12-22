package com.jiaobei.app.core.divination

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TossEngineTest {

    @Test
    fun `toss reads exactly two faces from the picker`() {
        val queue = ArrayDeque(listOf(CupFace.YANG, CupFace.YIN))
        var calls = 0
        val engine = TossEngine { calls += 1; queue.removeFirst() }

        val reading = engine.toss()

        assertEquals(2, calls)
        assertEquals(listOf(CupFace.YANG, CupFace.YIN), reading.faces)
        assertEquals(DivinationPattern.SHENG_BEI, reading.pattern)
    }

    @Test
    fun `secure picker produces all three patterns with balanced faces over a large sample`() {
        val engine = TossEngine(SecureFacePicker())
        val seenPatterns = mutableSetOf<DivinationPattern>()
        val faceCounts = IntArray(CupFace.entries.size)
        val rounds = 12_000

        repeat(rounds) {
            val reading = engine.toss()
            seenPatterns += reading.pattern
            for (face in reading.faces) faceCounts[face.ordinal] += 1
        }

        assertEquals(DivinationPattern.entries.toSet(), seenPatterns)
        val total = rounds * CUP_COUNT.toDouble()
        for (count in faceCounts) {
            // Each face should be close to 1/2; the bound is > 10 sigma for this sample size.
            assertTrue("face count $count out of range", count / total in 0.46..0.54)
        }
    }

    @Test
    fun `every ordered pair can be produced by a deterministic picker`() {
        val faces = CupFace.entries
        var produced = 0
        for (a in faces) for (b in faces) {
            val queue = ArrayDeque(listOf(a, b))
            val reading = TossEngine { queue.removeFirst() }.toss()
            assertEquals(listOf(a, b), reading.faces)
            produced += 1
        }
        assertEquals(4, produced)
    }
}