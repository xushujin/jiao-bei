package com.jiaobei.app.core.divination

/** Life situations a question can fall into. All scenes are shown in the result overview. */
enum class QuestionScene(val key: String, val label: String) {
    CAREER("career", "事业"),
    LOVE("love", "感情"),
    WEALTH("wealth", "财运"),
    STUDY("study", "学业"),
    TRAVEL("travel", "出行"),
    HEALTH("health", "健康"),
    RELATION("relation", "人际"),
    DECISION("decision", "抉择"),
    GENERAL("general", "综合"),
}

/** One pattern's concise verdict and actionable detail for a single question scene. */
data class SceneGuidance(
    val scene: QuestionScene,
    val verdict: String,
    val detail: String,
)

/**
 * Complete 3 patterns x 9 scenes reading matrix.
 * Every [DivinationPattern] has copy for every [QuestionScene]; missing entries fail fast via [getValue].
 */
object SceneReadingCatalog {
    private val copy: Map<DivinationPattern, Map<QuestionScene, Pair<String, String>>> = mapOf(
        DivinationPattern.SHENG_BEI to mapOf(
            QuestionScene.CAREER to ("稳中有进" to "事业得应允之象，目标可期；宜谋定后动、稳步推进，不宜因一时顺利而冒进。"),
            QuestionScene.LOVE to ("情意相合" to "感情有回应与互济之象；宜坦诚沟通、珍惜当下，单身者可主动增进了解，切勿急于求成。"),
            QuestionScene.WEALTH to ("正财渐旺" to "财运以稳正为先，量入为出、循序经营可有所得；偏财与高风险投机仍需谨慎。"),
            QuestionScene.STUDY to ("用心有成" to "学业与考试多得助力，按计划踏实复习、查漏补缺即可发挥；戒骄戒躁，临场守稳。"),
            QuestionScene.TRAVEL to ("行路顺遂" to "出行与变动多平顺，提前备好行程与证件即可；途中留有余地，遇变不慌。"),
            QuestionScene.HEALTH to ("调养得宜" to "身心整体向稳，宜规律作息、均衡饮食，配合医嘱调养；小恙勿拖，重在预防。"),
            QuestionScene.RELATION to ("和而不同" to "人际关系多能融洽相待，宜多听少争、以诚换诚；涉及原则之事仍需清楚表达。"),
            QuestionScene.DECISION to ("可择善从" to "当前方向总体可行，宜比较利弊后择善而定；一旦决定便专心执行，不反复摇摆。"),
            QuestionScene.GENERAL to ("诸事可期" to "整体气象顺遂，所问之事有进展与成事之机；守诚守正、顺势而为，自有回应。"),
        ),
        DivinationPattern.XIAO_BEI to mapOf(
            QuestionScene.CAREER to ("时机未熟" to "事业上条件或心意尚未齐备，像在笑问太宽太急；宜先厘清目标、补足准备，再谋推进。"),
            QuestionScene.LOVE to ("心意待明" to "感情里或有暧昧未明、步调不一之象，不必强求立刻定论；多观察、多沟通，先看清彼此。"),
            QuestionScene.WEALTH to ("宜守勿贪" to "财运暂不明朗，信息不足时不宜重仓或冲动交易；先控支出、留足现金，待机再动。"),
            QuestionScene.STUDY to ("方法待调" to "学业上并非能力不足，而是目标或方法尚散；先收窄范围、定好节奏，再问一次更清楚。"),
            QuestionScene.TRAVEL to ("缓行更稳" to "出行计划或条件仍有变数，宜把行程、预算与备选方案想清楚；不赶不急，留出弹性。"),
            QuestionScene.HEALTH to ("先观后调" to "身心状态需多留意日常信号，作息与情绪先稳住；若症状持续，及时就医查明。"),
            QuestionScene.RELATION to ("少猜多问" to "人际上可能有话未说透、误会暗生；与其揣测，不如真诚发问，给彼此表达的空间。"),
            QuestionScene.DECISION to ("再问本心" to "当前信息不足或内心未定，不妨把问题收窄、列出取舍；心念澄明后再抉择。"),
            QuestionScene.GENERAL to ("笑而不答" to "所问尚宽、时机未到或条件未明，暂时没有明确答案；先厘清问题、补足条件，再诚心问。"),
        ),
        DivinationPattern.YIN_BEI to mapOf(
            QuestionScene.CAREER to ("暂缓强求" to "事业当前阻力较大或方向未合，不宜辞职、冒进或硬碰硬；先稳住现状、修补短板，待势转再进。"),
            QuestionScene.LOVE to ("先止消耗" to "感情中或有误解、争执或消耗之象，忌情绪化决定；先冷静沟通、留白观察，必要时及时止损。"),
            QuestionScene.WEALTH to ("守财为先" to "财运不利，忌借贷、高风险投机与冲动消费；盘点账目、留好应急金，守住本金为上。"),
            QuestionScene.STUDY to ("戒浮求实" to "学业上易分心或急功近利，现有方法或方向需调整；退回基础、补齐缺漏，不要押注侥幸。"),
            QuestionScene.TRAVEL to ("暂避远行" to "出行与变动宜再等时机，非必要不远行；若必须出发，务必核对行程、天气与安全预案。"),
            QuestionScene.HEALTH to ("及时就医" to "身心信号不宜忽视，忌熬夜硬撑；尽快就医检查、遵循医嘱，并行减压与调养。"),
            QuestionScene.RELATION to ("退一步看" to "人际相处易有摩擦或误解，先降温、少争辩；换位思考、明确边界，勿在情绪中表态。"),
            QuestionScene.DECISION to ("停步审势" to "此问不宜在此时强求，先停下来审时度势；换时机、换方法或寻求助力，条件转好再议。"),
            QuestionScene.GENERAL to ("暂且停步" to "当前条件与心愿相逆，此事不宜在此时强求；先停下来审势，待条件转好或另寻他途。"),
        ),
    )

    fun guidance(pattern: DivinationPattern, scene: QuestionScene): SceneGuidance {
        val (verdict, detail) = copy.getValue(pattern).getValue(scene)
        return SceneGuidance(scene = scene, verdict = verdict, detail = detail)
    }

    /** All scenes in display order; always one entry per [QuestionScene]. */
    fun all(pattern: DivinationPattern): List<SceneGuidance> =
        QuestionScene.entries.map { scene -> guidance(pattern, scene) }
}

/** Keyword-based question classifier; pure Kotlin so every scene branch is unit-testable. */
object QuestionSceneClassifier {
    private val sceneKeywords: Map<QuestionScene, List<String>> = linkedMapOf(
        QuestionScene.CAREER to listOf(
            "工作", "事业", "职业", "职场", "离职", "辞职", "跳槽", "升职", "加薪", "创业",
            "面试", "入职", "转行", "项目", "公司", "老板", "领导", "副业", "合作", "客户",
            "业绩", "试用期", "offer", "裁员", "调岗",
        ),
        QuestionScene.LOVE to listOf(
            "感情", "恋爱", "爱情", "喜欢", "表白", "分手", "复合", "结婚", "婚姻", "对象",
            "男友", "女友", "男朋友", "女朋友", "暗恋", "暧昧", "相亲", "伴侣", "离婚", "异地",
            "彩礼", "老公", "老婆",
        ),
        QuestionScene.WEALTH to listOf(
            "财运", "财富", "钱", "收入", "投资", "理财", "股票", "基金", "生意", "赚", "亏",
            "债务", "贷款", "薪资", "工资", "中奖", "收益", "花销", "买房", "卖房", "存款",
            "预算", "盈利", "负债",
        ),
        QuestionScene.STUDY to listOf(
            "考试", "考研", "考公", "高考", "中考", "学习", "学业", "论文", "毕业", "升学",
            "留学", "成绩", "证书", "复习", "学校", "大学", "录取", "保研", "上岸",
        ),
        QuestionScene.TRAVEL to listOf(
            "出行", "旅行", "旅游", "出差", "搬家", "远行", "移民", "回家", "签证", "航班",
            "机票", "火车", "自驾", "路线", "行程", "路况", "导航",
        ),
        QuestionScene.HEALTH to listOf(
            "健康", "身体", "生病", "疾病", "医院", "手术", "治疗", "康复", "睡眠", "失眠",
            "怀孕", "备孕", "减肥", "体检", "吃药", "病", "疼", "焦虑", "抑郁", "复查",
        ),
        QuestionScene.RELATION to listOf(
            "朋友", "友情", "人际", "家人", "父母", "妈妈", "爸爸", "亲戚", "室友", "同事",
            "关系", "相处", "沟通", "误会", "矛盾", "社交", "邻居", "婆媳", "同学", "家庭",
            "子女", "孩子",
        ),
    )

    private val decisionKeywords = listOf(
        "该不该", "要不要", "是否", "能不能", "可不可以", "选择", "决定", "抉择", "犹豫",
        "放弃", "坚持", "继续", "值得", "合适", "还是", "换", "留", "走",
    )

    fun classify(question: String): QuestionScene {
        val text = question.trim().lowercase()
        if (text.isEmpty()) return QuestionScene.GENERAL

        var best: QuestionScene? = null
        var bestScore = 0
        for ((scene, keywords) in sceneKeywords) {
            val score = keywords.filter { text.contains(it) }.sumOf { it.length }
            if (score > bestScore) {
                bestScore = score
                best = scene
            }
        }
        if (best != null) return best
        if (decisionKeywords.any { text.contains(it) }) return QuestionScene.DECISION
        return QuestionScene.GENERAL
    }
}