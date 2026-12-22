package com.jiaobei.app.core.divination

import java.security.SecureRandom

/** Supplies one landed face per call. Kept as an interface so tests can be deterministic. */
fun interface FacePicker {
    fun nextFace(): CupFace
}

/** Uniform, cryptographically strong picker over the two possible faces. */
class SecureFacePicker(
    private val random: SecureRandom = SecureRandom(),
) : FacePicker {
    override fun nextFace(): CupFace = CupFace.entries[random.nextInt(CupFace.entries.size)]
}

/** Tosses two independent moon blocks; all divination logic lives in this project. */
class TossEngine(
    private val facePicker: FacePicker = SecureFacePicker(),
) {
    fun toss(): DivinationReading {
        val faces = List(CUP_COUNT) { facePicker.nextFace() }
        return ResultInterpreter.interpret(faces)
    }
}