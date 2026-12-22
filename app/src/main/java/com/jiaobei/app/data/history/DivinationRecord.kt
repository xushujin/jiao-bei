package com.jiaobei.app.data.history

import com.jiaobei.app.core.divination.CupFace
import com.jiaobei.app.core.divination.DivinationPattern
import com.jiaobei.app.core.divination.FortuneTone
import com.jiaobei.app.core.divination.TossSource

data class DivinationRecord(
    val id: Long,
    val question: String,
    val faces: List<CupFace>,
    val patternKey: String,
    val fortune: String,
    val source: TossSource,
    val createdAtMillis: Long,
    val favorite: Boolean,
) {
    val pattern: DivinationPattern
        get() = requireNotNull(DivinationPattern.fromKey(patternKey)) { "Unknown pattern key: $patternKey" }

    val tone: FortuneTone
        get() = pattern.fortune.tone
}