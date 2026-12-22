package com.jiaobei.app.core.divination

/** Traditional divination uses a pair of moon blocks. */
const val CUP_COUNT: Int = 2

/**
 * One side of a single moon block as seen from above after landing.
 *
 * Each block has a flat side and a convex/rounded side. With two blocks:
 * - one flat (阳) + one convex (阴) -> 圣杯
 * - both flat (阳阳) -> 笑杯
 * - both convex (阴阴) -> 阴杯
 */
enum class CupFace(
    val storageKey: String,
    val glyph: String,
    val cupName: String,
    val faceHint: String,
) {
    YANG("YANG", "阳", "阳面（平）", "平面朝上"),
    YIN("YIN", "阴", "阴面（凸）", "凸面朝上"),
    ;

    companion object {
        fun fromStorageKey(value: String): CupFace? = entries.firstOrNull { it.storageKey == value }
    }
}

enum class FortuneTone {
    POSITIVE,
    NEUTRAL,
    CAUTION,
    NEGATIVE,
}

enum class Fortune(val label: String, val tone: FortuneTone) {
    GOOD("上吉", FortuneTone.POSITIVE),
    FAIR("中平", FortuneTone.NEUTRAL),
    UNFAVORABLE("不利", FortuneTone.NEGATIVE),
}

/** The three traditional readings formed by two moon blocks. */
enum class DivinationPattern(
    val key: String,
    val title: String,
    val fortune: Fortune,
    val verse: String,
    val interpretation: String,
    val advice: String,
) {
    SHENG_BEI(
        key = "sheng_bei",
        title = "圣杯",
        fortune = Fortune.GOOD,
        verse = "一平一凸，圣意相应。",
        interpretation = "两枚筊杯一平一凸、阴阳相济，传统称为圣杯，表示所问之事得到应允与指引，整体气象顺遂。",
        advice = "心有所向便可稳步去行，守诚守正，顺势而为。",
    ),
    XIAO_BEI(
        key = "xiao_bei",
        title = "笑杯",
        fortune = Fortune.FAIR,
        verse = "两平相笑，天机未语。",
        interpretation = "两枚筊杯皆平面朝上，传统称为笑杯；像在笑你所问尚宽、心意未定，或时机未到，暂时没有明确答案。",
        advice = "先把问题收窄、把心放平，补足条件后再诚心问一次。",
    ),
    YIN_BEI(
        key = "yin_bei",
        title = "阴杯",
        fortune = Fortune.UNFAVORABLE,
        verse = "两凸皆阴，暂且停步。",
        interpretation = "两枚筊杯皆凸面朝上，传统称为阴杯（亦名哭杯），表示当前条件与心愿相逆，此事不宜在此时强求。",
        advice = "先停下来审势，换时机、换方法或寻求助力，待条件转好再议。",
    ),
    ;

    companion object {
        fun fromKey(key: String): DivinationPattern? = entries.firstOrNull { it.key == key }
    }
}

data class DivinationReading(
    val faces: List<CupFace>,
    val pattern: DivinationPattern,
) {
    val yangCount: Int get() = faces.count { it == CupFace.YANG }
    val yinCount: Int get() = faces.count { it == CupFace.YIN }
}