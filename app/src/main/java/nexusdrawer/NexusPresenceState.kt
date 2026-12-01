package com.nexus.cli.nexusdrawer

enum class NexusPresenceState(val defaultStatus: String) {
    IDLE("Siap membantu"),
    LISTENING("Mendengarkan…"),
    THINKING("Sedang berpikir…"),
    EXECUTING("Menjalankan perintah…"),
    SPEAKING("Menjawab…"),
    SINGING("Mengikuti musik…"),
    ERROR("Terjadi kesalahan")
}
