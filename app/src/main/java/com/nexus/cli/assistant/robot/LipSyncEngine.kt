package com.nexus.cli.assistant.robot

/** Lightweight mapper for real RMS values and speech visemes. */
object LipSyncEngine {
    enum class Viseme { REST, A, E, I, O, U, M, F, L }

    data class MouthFrame(val openness: Float, val viseme: Viseme)

    fun fromAmplitude(rms: Float): MouthFrame {
        val normalized = ((rms - 0.03f) / 0.55f).coerceIn(0f, 1f)
        val viseme = when {
            normalized < 0.08f -> Viseme.REST
            normalized < 0.28f -> Viseme.M
            normalized < 0.48f -> Viseme.E
            normalized < 0.72f -> Viseme.A
            else -> Viseme.O
        }
        return MouthFrame(normalized, viseme)
    }

    /** Phoneme events can be supplied by a TTS engine that exposes word/phoneme timing. */
    fun fromPhoneme(phoneme: String): MouthFrame = when (phoneme.uppercase()) {
        "A", "AA", "AH" -> MouthFrame(0.95f, Viseme.A)
        "E", "EH" -> MouthFrame(0.58f, Viseme.E)
        "I", "EE" -> MouthFrame(0.34f, Viseme.I)
        "O", "OH" -> MouthFrame(0.82f, Viseme.O)
        "U", "OO" -> MouthFrame(0.48f, Viseme.U)
        "M", "B", "P" -> MouthFrame(0.02f, Viseme.M)
        "F", "V" -> MouthFrame(0.12f, Viseme.F)
        "L", "T", "D", "N" -> MouthFrame(0.24f, Viseme.L)
        else -> MouthFrame(0.05f, Viseme.REST)
    }
}
