package com.jiaobei.app.core.share

import com.jiaobei.app.core.divination.DivinationReading
import com.jiaobei.app.core.divination.QuestionSceneClassifier
import com.jiaobei.app.core.divination.SceneReadingCatalog

/** Pure formatter for text sharing; kept free of Android types so it is unit-testable. */
object ShareTextFormatter {
    const val DISCLAIMER: String = "问筊为传统民俗文化体验，解读仅供自省与娱乐参考。"

    fun format(question: String, reading: DivinationReading): String = buildString {
        appendLine("【筊杯 JiaoBei · ${reading.pattern.title}】")
        appendLine("所问：${question.trim()}")
        appendLine("二筊：${reading.faces.joinToString(" · ") { it.cupName }}")
        appendLine("签语：${reading.pattern.verse}")
        appendLine("解读：${reading.pattern.interpretation}")
        appendLine("建议：${reading.pattern.advice}")
        val scene = QuestionSceneClassifier.classify(question)
        val guidance = SceneReadingCatalog.guidance(reading.pattern, scene)
        appendLine("所问归类：${scene.label} · ${guidance.verdict}")
        appendLine("场景解读：${guidance.detail}")
        appendLine("—— ${reading.pattern.fortune.label} · 二筊落定，心诚则明")
        append(DISCLAIMER)
    }
}