package com.biglexj.elytesia.midi

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PolyphonicSynthEngineTest {

    @Test
    fun allInstrumentsProduceAudibleStereoOutput() {
        val engine = PolyphonicSynthEngine(sampleRate = 44_100)
        val buffer = ShortArray(256 * 2)

        for (instrument in InstrumentType.entries) {
            engine.allNotesOff()
            engine.noteOn(pitch = 60, velocity = 100, instrument = instrument)
            var peak = 0
            // Renderizar ~60 ms para cubrir ataques lentos como Pad o Saxofón
            repeat(10) {
                engine.renderStereo(buffer, 256)
                for (s in buffer) {
                    val a = abs(s.toInt())
                    if (a > peak) peak = a
                }
            }
            assertTrue(peak > 500, "El instrumento $instrument debe producir audio audible (peak=$peak)")
        }
    }

    @Test
    fun noteOffProducesSmoothDecayTail() {
        val engine = PolyphonicSynthEngine(sampleRate = 44_100)
        val buffer = ShortArray(256 * 2)

        engine.noteOn(pitch = 64, velocity = 110, instrument = InstrumentType.PIANO_ACUSTICO)
        repeat(6) { engine.renderStereo(buffer, 256) }
        engine.noteOff(pitch = 64)

        // Inmediatamente después de soltar, la cola natural debe seguir sonando (sin corte seco)
        engine.renderStereo(buffer, 256)
        val immediatePeak = buffer.maxOf { abs(it.toInt()) }
        assertTrue(immediatePeak > 300, "Al soltar la tecla debe conservar una cola natural (peak=$immediatePeak)")
    }

    @Test
    fun allNotesOffSilencesOutput() {
        val engine = PolyphonicSynthEngine(sampleRate = 44_100)
        val buffer = ShortArray(256 * 2)

        engine.noteOn(pitch = 60, velocity = 100, instrument = InstrumentType.ORGANO)
        engine.renderStereo(buffer, 256)
        engine.allNotesOff()
        engine.renderStereo(buffer, 256)

        assertEquals(0, buffer.maxOf { abs(it.toInt()) })
    }
}
