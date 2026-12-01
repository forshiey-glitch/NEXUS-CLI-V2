package com.nexus.nexus_cli_v2

import com.nexus.cli.assistant.robot.LipSyncEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LipSyncEngineTest {
    @Test
    fun amplitudeIsClampedAndMapped() {
        val quiet = LipSyncEngine.fromAmplitude(0f)
        val loud = LipSyncEngine.fromAmplitude(1f)
        assertEquals(LipSyncEngine.Viseme.REST, quiet.viseme)
        assertEquals(1f, loud.openness, 0.001f)
        assertTrue(loud.openness > quiet.openness)
    }

    @Test
    fun phonemesMapToExpectedVisemes() {
        assertEquals(LipSyncEngine.Viseme.A, LipSyncEngine.fromPhoneme("AA").viseme)
        assertEquals(LipSyncEngine.Viseme.M, LipSyncEngine.fromPhoneme("M").viseme)
        assertEquals(LipSyncEngine.Viseme.REST, LipSyncEngine.fromPhoneme("sil").viseme)
    }
}
