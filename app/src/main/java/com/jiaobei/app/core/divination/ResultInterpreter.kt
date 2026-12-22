package com.jiaobei.app.core.divination

/** Maps the two landed faces to one of the three traditional readings. */
object ResultInterpreter {

    fun interpret(faces: List<CupFace>): DivinationReading {
        require(faces.size == CUP_COUNT) { "A reading needs exactly $CUP_COUNT cups, got ${faces.size}" }
        val yang = faces.count { it == CupFace.YANG }
        val yin = faces.count { it == CupFace.YIN }
        val pattern = when {
            yang == 1 && yin == 1 -> DivinationPattern.SHENG_BEI
            yang == 2 -> DivinationPattern.XIAO_BEI
            else -> DivinationPattern.YIN_BEI
        }
        return DivinationReading(faces = faces.toList(), pattern = pattern)
    }
}