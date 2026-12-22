package com.jiaobei.app.core.share

import com.jiaobei.app.core.divination.CupFace
import com.jiaobei.app.core.divination.ResultInterpreter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareTextFormatterTest {

    @Test
    fun format_includesQuestionFacesReadingAndDisclaimer() {
        val reading = ResultInterpreter.interpret(listOf(CupFace.YANG, CupFace.YIN))
        val text = ShareTextFormatter.format("  近期出行是否顺遂？  ", reading)

        assertTrue(text.startsWith("【筊杯 JiaoBei · ${reading.pattern.title}】"))
        assertTrue(text.contains("所问：近期出行是否顺遂？"))
        assertTrue(text.contains("二筊：阳面（平） · 阴面（凸）"))
        assertTrue(text.contains("签语：${reading.pattern.verse}"))
        assertTrue(text.contains("解读：${reading.pattern.interpretation}"))
        assertTrue(text.contains("建议：${reading.pattern.advice}"))
        assertTrue(text.contains("所问归类：出行 · 行路顺遂"))
        assertTrue(text.contains("场景解读：出行与变动多平顺"))
        assertTrue(text.contains("—— ${reading.pattern.fortune.label} · 二筊落定，心诚则明"))
        assertTrue(text.endsWith(ShareTextFormatter.DISCLAIMER))
    }

    @Test
    fun format_includesMatchedSceneGuidanceForCareerQuestion() {
        val reading = ResultInterpreter.interpret(listOf(CupFace.YANG, CupFace.YIN))
        val text = ShareTextFormatter.format("该不该离职？", reading)

        assertTrue(text.contains("所问归类：事业 · 稳中有进"))
        assertTrue(text.contains("场景解读："))
        assertTrue(text.contains("所问之事"))
    }

    @Test
    fun format_twoYang_usesXiaoBeiTitleAndBothFaces() {
        val reading = ResultInterpreter.interpret(listOf(CupFace.YANG, CupFace.YANG))
        val text = ShareTextFormatter.format("工作抉择", reading)

        assertEquals("笑杯", reading.pattern.title)
        assertTrue(text.contains("【筊杯 JiaoBei · 笑杯】"))
        assertTrue(text.contains("二筊：阳面（平） · 阳面（平）"))
        assertTrue(text.contains("—— 中平 · 二筊落定，心诚则明"))
    }

    @Test
    fun format_twoYin_usesYinBeiTitleAndBothFaces() {
        val reading = ResultInterpreter.interpret(listOf(CupFace.YIN, CupFace.YIN))
        val text = ShareTextFormatter.format("人际和合", reading)

        assertEquals("阴杯", reading.pattern.title)
        assertTrue(text.contains("【筊杯 JiaoBei · 阴杯】"))
        assertTrue(text.contains("二筊：阴面（凸） · 阴面（凸）"))
        assertTrue(text.contains("—— 不利 · 二筊落定，心诚则明"))
    }
}