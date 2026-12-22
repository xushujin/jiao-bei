package com.jiaobei.app.core.divination

import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionSceneClassifierTest {

    @Test
    fun `classifies all nine scenes from typical questions`() {
        val cases = mapOf(
            "这次跳槽去新公司好不好？" to QuestionScene.CAREER,
            "要不要跟男朋友分手？" to QuestionScene.LOVE,
            "这笔投资能不能赚到钱？" to QuestionScene.WEALTH,
            "考研能不能顺利上岸？" to QuestionScene.STUDY,
            "下周出差去外地顺利吗？" to QuestionScene.TRAVEL,
            "最近总是失眠需要去医院吗？" to QuestionScene.HEALTH,
            "和室友之间的误会怎么化解？" to QuestionScene.RELATION,
            "该不该继续坚持现在这条路？" to QuestionScene.DECISION,
            "明天会更好吗？" to QuestionScene.GENERAL,
        )
        assertEquals(QuestionScene.entries.size, cases.size)
        for ((question, expected) in cases) {
            assertEquals(question, expected, QuestionSceneClassifier.classify(question))
        }
    }

    @Test
    fun `concrete topic wins over generic decision wording`() {
        assertEquals(QuestionScene.CAREER, QuestionSceneClassifier.classify("该不该离职？"))
        assertEquals(QuestionScene.LOVE, QuestionSceneClassifier.classify("要不要跟他复合？"))
        assertEquals(QuestionScene.WEALTH, QuestionSceneClassifier.classify("现在是否应该买房？"))
        assertEquals(QuestionScene.STUDY, QuestionSceneClassifier.classify("要不要继续考研？"))
        assertEquals(QuestionScene.TRAVEL, QuestionSceneClassifier.classify("该不该搬家去另一个城市？"))
    }

    @Test
    fun `blank and open-ended questions fall back to general`() {
        assertEquals(QuestionScene.GENERAL, QuestionSceneClassifier.classify(""))
        assertEquals(QuestionScene.GENERAL, QuestionSceneClassifier.classify("   "))
        assertEquals(QuestionScene.GENERAL, QuestionSceneClassifier.classify("接下来会怎样？"))
        assertEquals(QuestionScene.DECISION, QuestionSceneClassifier.classify("该不该选它？"))
    }

    @Test
    fun `english and mixed-case keywords are matched case-insensitively`() {
        assertEquals(QuestionScene.CAREER, QuestionSceneClassifier.classify("这个 OFFER 要不要接？"))
        assertEquals(QuestionScene.HEALTH, QuestionSceneClassifier.classify("最近总是失眠怎么办"))
    }
}
