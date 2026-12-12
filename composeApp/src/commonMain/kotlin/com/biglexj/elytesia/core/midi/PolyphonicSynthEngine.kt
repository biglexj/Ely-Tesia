package com.biglexj.elytesia.midi

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Motor polifónico de síntesis DSP multiplataforma (Desktop JVM & Android).
 * Diseñado para cero asignaciones en el hilo de audio, con envolventes naturales exponenciales,
 * colas de resonancia (release suave), paneo estéreo por registro, detune acústico y reverberación de sala.
 */
class PolyphonicSynthEngine(val sampleRate: Int = 44_100) {
    private val invSampleRate = 1.0 / sampleRate.toDouble()
    private val nyquist = sampleRate * 0.5
    private val twoPi = 2.0 * PI
    private val maxVoices = 28

    private val voices = ArrayList<Voice>(maxVoices)
    private val sustainedPitches = HashSet<Int>(16)
    private var sustainPedal = false
    private val reverb = StereoReverb(sampleRate)
    private var tailSamplesRemaining = 0
    private var noiseSeed = 0x12345678

    private class Voice(
        var pitch: Int,
        var frequency: Double,
        var velocity: Int,
        var instrument: InstrumentType,
        var phaseInc: Double,
        var panLeft: Double,
        var panRight: Double,
        var brightness: Double
    ) {
        var phase = 0.0
        var phaseDetune = 0.0
        var phaseSub = 0.0
        var ageSamples = 0L
        var released = false
        var releaseSamples = 0L
        var releaseStartAmp = 0.0
        var amplitude = 0.0
        var active = true
    }

    private fun nextNoise(): Double {
        // Generador Xorshift32 sin asignaciones para aire/martillo sutil
        var x = noiseSeed
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        noiseSeed = x
        return (x.toDouble() / Int.MAX_VALUE.toDouble())
    }

    fun noteOn(pitch: Int, velocity: Int, instrument: InstrumentType) {
        val vel = velocity.coerceIn(1, 127)
        val freq = 440.0 * 2.0.pow((pitch - 69.0) / 12.0)
        // Paneo estéreo natural: graves ligeramente a la izquierda, agudos a la derecha
        val pan = ((pitch - 60.0) / 44.0).coerceIn(-0.55, 0.55)
        val panAngle = (pan + 1.0) * 0.25 * PI
        val panL = kotlin.math.cos(panAngle)
        val panR = sin(panAngle)
        val brightness = (0.35 + 0.65 * (vel / 127.0)).coerceIn(0.35, 1.0)

        // Liberar suavemente instancias previas de la misma tecla (evita cortes secos / clicks)
        for (i in voices.indices) {
            val v = voices[i]
            if (v.pitch == pitch && !v.released) {
                v.released = true
                v.releaseStartAmp = v.amplitude
                v.releaseSamples = 0L
            }
        }
        sustainedPitches.remove(pitch)

        // Si alcanzamos el límite de polifonía, reciclar la voz más silenciosa o antigua
        if (voices.size >= maxVoices) {
            var victimIndex = 0
            var lowestScore = Double.MAX_VALUE
            for (i in voices.indices) {
                val v = voices[i]
                val score = if (v.released) v.amplitude * 0.25 else v.amplitude + 1.0
                if (score < lowestScore) {
                    lowestScore = score
                    victimIndex = i
                }
            }
            voices.removeAt(victimIndex)
        }

        voices.add(
            Voice(
                pitch = pitch,
                frequency = freq,
                velocity = vel,
                instrument = instrument,
                phaseInc = twoPi * freq * invSampleRate,
                panLeft = panL,
                panRight = panR,
                brightness = brightness
            )
        )
        tailSamplesRemaining = sampleRate * 2 // Mantener viva la cola de reverb ~2 s
    }

    fun noteOff(pitch: Int) {
        if (sustainPedal) {
            sustainedPitches.add(pitch)
            return
        }
        releasePitch(pitch)
    }

    fun setSustain(enabled: Boolean) {
        sustainPedal = enabled
        if (!enabled && sustainedPitches.isNotEmpty()) {
            sustainedPitches.forEach(::releasePitch)
            sustainedPitches.clear()
        }
    }

    fun playClick() {
        voices.add(
            Voice(
                pitch = -1,
                frequency = 1150.0,
                velocity = 100,
                instrument = InstrumentType.XILOFONO,
                phaseInc = twoPi * 1150.0 * invSampleRate,
                panLeft = 0.707,
                panRight = 0.707,
                brightness = 1.0
            ).apply { amplitude = 0.22 }
        )
        tailSamplesRemaining = sampleRate / 2
    }

    fun allNotesOff() {
        voices.clear()
        sustainedPitches.clear()
        sustainPedal = false
        reverb.clear()
        tailSamplesRemaining = 0
    }

    private fun releasePitch(pitch: Int) {
        for (i in voices.indices) {
            val v = voices[i]
            if (v.pitch == pitch && !v.released) {
                v.released = true
                v.releaseStartAmp = v.amplitude
                v.releaseSamples = 0L
            }
        }
    }

    private fun updateVoiceEnvelope(v: Voice) {
        v.ageSamples++
        val sec = v.ageSamples * invSampleRate
        if (v.pitch == -1) {
            v.amplitude = exp(-55.0 * sec) * 0.22
            if (v.amplitude < 0.0005) v.active = false
            return
        }

        if (v.released) {
            v.releaseSamples++
            val relSec = v.releaseSamples * invSampleRate
            // Caída exponencial natural (se alarga suavemente al soltar la tecla, sin cortes bruscos)
            val tau = when (v.instrument) {
                InstrumentType.PIANO_ACUSTICO -> 0.22
                InstrumentType.PIANO_ELECTRICO -> 0.26
                InstrumentType.XILOFONO -> 0.18
                InstrumentType.SINTETIZADOR_PAD -> 0.55
                InstrumentType.CLAVECIN -> 0.14
                InstrumentType.FLAUTA -> 0.16
                InstrumentType.SAXOFON -> 0.13
                InstrumentType.MELODICA -> 0.11
                InstrumentType.ORGANO -> 0.12
                InstrumentType.BAJO_SINTETIZADO -> 0.14
            }
            v.amplitude = v.releaseStartAmp * exp(-relSec / tau)
            if (v.amplitude < 0.0004) v.active = false
            return
        }

        val vel = v.velocity / 127.0
        // Las notas agudas de piano decaen más rápido que los graves, como cuerdas reales
        val pitchDecayScale = (0.65 + (v.pitch - 21).coerceIn(0, 87) / 87.0 * 1.15)
        v.amplitude = when (v.instrument) {
            InstrumentType.PIANO_ACUSTICO -> {
                val attack = (sec / 0.004).coerceIn(0.0, 1.0)
                val decay = 0.72 * exp(-0.85 * pitchDecayScale * sec) + 0.28 * exp(-0.28 * sec)
                attack * decay * vel * 0.44
            }
            InstrumentType.PIANO_ELECTRICO -> {
                val attack = (sec / 0.003).coerceIn(0.0, 1.0)
                val decay = 0.65 * exp(-0.75 * sec) + 0.35 * exp(-0.22 * sec)
                attack * decay * vel * 0.45
            }
            InstrumentType.XILOFONO -> {
                val attack = (sec / 0.001).coerceIn(0.0, 1.0)
                val decay = exp(-3.4 * pitchDecayScale * sec)
                attack * decay * vel * 0.50
            }
            InstrumentType.SAXOFON -> {
                val attack = (sec / 0.042).coerceIn(0.0, 1.0)
                attack * vel * 0.30
            }
            InstrumentType.MELODICA -> {
                val attack = (sec / 0.016).coerceIn(0.0, 1.0)
                attack * vel * 0.30
            }
            InstrumentType.ORGANO -> {
                val attack = (sec / 0.008).coerceIn(0.0, 1.0)
                attack * vel * 0.27
            }
            InstrumentType.SINTETIZADOR_PAD -> {
                val attack = (sec / 0.22).coerceIn(0.0, 1.0)
                attack * vel * 0.36
            }
            InstrumentType.CLAVECIN -> {
                val attack = (sec / 0.0015).coerceIn(0.0, 1.0)
                val decay = exp(-1.65 * pitchDecayScale * sec)
                attack * decay * vel * 0.40
            }
            InstrumentType.FLAUTA -> {
                val attack = (sec / 0.038).coerceIn(0.0, 1.0)
                attack * vel * 0.36
            }
            InstrumentType.BAJO_SINTETIZADO -> {
                val attack = (sec / 0.006).coerceIn(0.0, 1.0)
                val decay = 0.65 * exp(-0.55 * sec) + 0.35 * exp(-0.18 * sec)
                attack * decay * vel * 0.46
            }
        }
        if (v.ageSamples > sampleRate / 10 && v.amplitude < 0.0004) {
            v.active = false
        }
    }

    private fun synthesizeVoiceSample(v: Voice): Double {
        val f = v.frequency
        val sec = v.ageSamples * invSampleRate
        v.phase += v.phaseInc
        if (v.phase > twoPi) v.phase -= twoPi
        val p = v.phase
        val b = v.brightness

        return when (v.instrument) {
            InstrumentType.PIANO_ACUSTICO -> {
                // Doble cuerda con micro-detune acústico (+0.11%) + golpe de martillo suave + armónicos cálidos
                v.phaseDetune += v.phaseInc * 1.0011
                if (v.phaseDetune > twoPi) v.phaseDetune -= twoPi
                var s = (sin(p) + sin(v.phaseDetune) * 0.55) * 0.66
                if (f * 2.0 < nyquist) s += sin(p * 2.0004) * (0.40 * b * exp(-2.4 * sec))
                if (f * 3.0 < nyquist) s += sin(p * 3.0012) * (0.22 * b * exp(-4.8 * sec))
                if (f * 4.0 < nyquist) s += sin(p * 4.0024) * (0.12 * b * exp(-7.5 * sec))
                if (f * 5.0 < nyquist) s += sin(p * 5.0040) * (0.06 * b * exp(-10.5 * sec))
                // Transitorio suave de fieltro del martillo (primeros 8 ms)
                if (sec < 0.008) s += nextNoise() * 0.14 * b * exp(-420.0 * sec)
                s
            }
            InstrumentType.PIANO_ELECTRICO -> {
                // Cuerpo cálido Rhodes + "tine" metálico brillante al ataque + trémolo suave 5 Hz
                var s = sin(p)
                if (f * 2.0 < nyquist) s += sin(p * 2.0) * (0.45 * b * exp(-1.6 * sec))
                if (f * 3.0 < nyquist) s += sin(p * 3.0) * (0.22 * b * exp(-3.5 * sec))
                if (f * 7.0 < nyquist) s += sin(p * 7.0) * (0.18 * b * exp(-18.0 * sec))
                val tremolo = 1.0 + 0.14 * sin(twoPi * 5.0 * sec)
                s * tremolo
            }
            InstrumentType.XILOFONO -> {
                // Barras de madera resonantes (armónicos 1, 3 y 6) + golpe seco de baqueta
                var s = sin(p)
                if (f * 3.0 < nyquist) s += sin(p * 3.0) * (0.45 * b * exp(-14.0 * sec))
                if (f * 6.0 < nyquist) s += sin(p * 6.0) * (0.22 * b * exp(-28.0 * sec))
                if (sec < 0.004) s += nextNoise() * 0.20 * exp(-700.0 * sec)
                s
            }
            InstrumentType.SAXOFON -> {
                // Vibrato expresivo con entrada progresiva + timbre rico de lengüeta + soplo inicial
                val vibDepth = 0.007 * ((sec - 0.16) / 0.25).coerceIn(0.0, 1.0)
                val mp = p * (1.0 + vibDepth * sin(twoPi * 5.4 * sec))
                var s = sin(mp)
                if (f * 2.0 < nyquist) s += sin(mp * 2.0) * (0.42 * b)
                if (f * 3.0 < nyquist) s += sin(mp * 3.0) * (0.48 * b)
                if (f * 4.0 < nyquist) s += sin(mp * 4.0) * (0.22 * b)
                if (f * 5.0 < nyquist) s += sin(mp * 5.0) * (0.24 * b)
                val breath = nextNoise() * (0.025 + 0.08 * exp(-12.0 * sec))
                (s + breath) * 0.85
            }
            InstrumentType.MELODICA -> {
                val vib = 1.0 + 0.004 * sin(twoPi * 5.2 * sec)
                val mp = p * vib
                var s = sin(mp)
                if (f * 2.0 < nyquist) s += sin(mp * 2.0) * 0.32
                if (f * 3.0 < nyquist) s += sin(mp * 3.0) * 0.55
                if (f * 5.0 < nyquist) s += sin(mp * 5.0) * 0.35
                if (f * 7.0 < nyquist) s += sin(mp * 7.0) * 0.16
                s * 0.80
            }
            InstrumentType.ORGANO -> {
                // Drawbars clásicos (16', 8', 4', 2⅔', 2') + ligero efecto rotativo Leslie
                v.phaseSub += v.phaseInc * 0.5
                if (v.phaseSub > twoPi) v.phaseSub -= twoPi
                val leslie = 1.0 + 0.06 * sin(twoPi * 6.0 * sec)
                var s = sin(v.phaseSub) * 0.38 + sin(p)
                if (f * 2.0 < nyquist) s += sin(p * 2.0) * 0.52
                if (f * 3.0 < nyquist) s += sin(p * 3.0) * 0.30
                if (f * 4.0 < nyquist) s += sin(p * 4.0) * 0.22
                if (sec < 0.004) s += nextNoise() * 0.10 * exp(-550.0 * sec) // Key-click
                s * 0.78 * leslie
            }
            InstrumentType.SINTETIZADOR_PAD -> {
                // 3 osciladores desafinados suavemente con apertura cálida de armónicos
                v.phaseDetune += v.phaseInc * 1.0038
                if (v.phaseDetune > twoPi) v.phaseDetune -= twoPi
                v.phaseSub += v.phaseInc * 0.9962
                if (v.phaseSub > twoPi) v.phaseSub -= twoPi
                val sweep = (0.3 + 0.7 * (1.0 - exp(-1.2 * sec))) * b
                var s = (sin(p) + sin(v.phaseDetune) + sin(v.phaseSub)) * 0.42
                if (f * 2.0 < nyquist) s += (sin(p * 2.0) + sin(v.phaseDetune * 2.0)) * 0.18 * sweep
                if (f * 3.0 < nyquist) s += sin(p * 3.0) * 0.09 * sweep
                s
            }
            InstrumentType.CLAVECIN -> {
                var s = sin(p)
                if (f * 2.0 < nyquist) s += sin(p * 2.0) * (0.68 * b * exp(-2.5 * sec))
                if (f * 3.0 < nyquist) s += sin(p * 3.0) * (0.48 * b * exp(-4.0 * sec))
                if (f * 4.0 < nyquist) s += sin(p * 4.0) * (0.36 * b * exp(-5.8 * sec))
                if (f * 5.0 < nyquist) s += sin(p * 5.0) * (0.24 * b * exp(-7.5 * sec))
                if (sec < 0.003) s += nextNoise() * 0.15 * exp(-750.0 * sec)
                s * 0.85
            }
            InstrumentType.FLAUTA -> {
                val vibDepth = 0.0055 * ((sec - 0.14) / 0.22).coerceIn(0.0, 1.0)
                val mp = p * (1.0 + vibDepth * sin(twoPi * 5.0 * sec))
                var s = sin(mp)
                if (f * 2.0 < nyquist) s += sin(mp * 2.0) * 0.16
                if (f * 3.0 < nyquist) s += sin(mp * 3.0) * 0.05
                val chiff = nextNoise() * (0.02 + 0.09 * exp(-18.0 * sec))
                s + chiff
            }
            InstrumentType.BAJO_SINTETIZADO -> {
                // Sub-octava profunda + armónicos tipo diente de sierra con filtro envolvente
                v.phaseSub += v.phaseInc * 0.5
                if (v.phaseSub > twoPi) v.phaseSub -= twoPi
                val filterEnv = 0.25 + 0.75 * exp(-3.5 * sec)
                var s = sin(v.phaseSub) * 0.55 + sin(p) * 0.85
                if (f * 2.0 < nyquist) s += sin(p * 2.0) * (0.45 * filterEnv * b)
                if (f * 3.0 < nyquist) s += sin(p * 3.0) * (0.30 * filterEnv * b)
                if (f * 4.0 < nyquist) s += sin(p * 4.0) * (0.18 * filterEnv * b)
                s * 0.82
            }
        }
    }

    /**
     * Renderiza [frameCount] fotogramas estéreo intercalados (L, R) en [outInterleaved].
     * Debe llamarse bajo sincronización externa o desde un único hilo de audio.
     */
    fun renderStereo(outInterleaved: ShortArray, frameCount: Int) {
        if (voices.isEmpty() && tailSamplesRemaining <= 0) {
            outInterleaved.fill(0, 0, frameCount * 2)
            return
        }

        val activeCount = voices.size.coerceAtLeast(1)
        val polyGain = 1.0 / sqrt(activeCount.toDouble() * 0.75 + 0.25)

        for (i in 0 until frameCount) {
            var dryL = 0.0
            var dryR = 0.0

            var idx = voices.lastIndex
            while (idx >= 0) {
                val v = voices[idx]
                if (!v.active) {
                    voices.removeAt(idx)
                } else {
                    val sample = synthesizeVoiceSample(v) * v.amplitude
                    dryL += sample * v.panLeft
                    dryR += sample * v.panRight
                    updateVoiceEnvelope(v)
                }
                idx--
            }

            val scaledL = (dryL * polyGain).toFloat()
            val scaledR = (dryR * polyGain).toFloat()
            reverb.process(scaledL, scaledR)

            val outL = (tanh(reverb.outLeft * 1.35) * Short.MAX_VALUE * 0.92).toInt().coerceIn(-32768, 32767)
            val outR = (tanh(reverb.outRight * 1.35) * Short.MAX_VALUE * 0.92).toInt().coerceIn(-32768, 32767)

            outInterleaved[i * 2] = outL.toShort()
            outInterleaved[i * 2 + 1] = outR.toShort()
        }

        if (voices.isEmpty()) {
            tailSamplesRemaining = (tailSamplesRemaining - frameCount).coerceAtLeast(0)
        }
    }
}
