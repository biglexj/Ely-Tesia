package com.biglexj.elytesia.midi

import kotlin.math.roundToInt

/**
 * Reverberación estéreo ligera estilo Schroeder/Freeverb con amortiguación de agudos (damping)
 * para dar cuerpo, calidez y cola natural a los instrumentos virtuales sin asignar memoria en audio.
 */
internal class StereoReverb(sampleRate: Int) {
    private class CombFilter(size: Int, private val feedback: Float, private val damp: Float) {
        private val buffer = FloatArray(size.coerceAtLeast(16))
        private var index = 0
        private var filterStore = 0f
        private val dampInv = 1f - damp

        fun process(input: Float): Float {
            val output = buffer[index]
            filterStore = output * dampInv + filterStore * damp
            buffer[index] = input + filterStore * feedback
            if (++index >= buffer.size) index = 0
            return output
        }

        fun clear() {
            buffer.fill(0f)
            filterStore = 0f
            index = 0
        }
    }

    private class AllPassFilter(size: Int, private val feedback: Float = 0.5f) {
        private val buffer = FloatArray(size.coerceAtLeast(8))
        private var index = 0

        fun process(input: Float): Float {
            val buffered = buffer[index]
            val output = -input + buffered
            buffer[index] = input + buffered * feedback
            if (++index >= buffer.size) index = 0
            return output
        }

        fun clear() {
            buffer.fill(0f)
            index = 0
        }
    }

    private val scale = sampleRate / 44100.0
    private fun scaled(baseSamples: Int) = (baseSamples * scale).roundToInt().coerceAtLeast(16)

    // 4 filtros comb por canal con longitudes primas escaladas y ligera descorrelación estéreo
    private val combL = arrayOf(
        CombFilter(scaled(1116), feedback = 0.80f, damp = 0.34f),
        CombFilter(scaled(1188), feedback = 0.79f, damp = 0.36f),
        CombFilter(scaled(1277), feedback = 0.78f, damp = 0.38f),
        CombFilter(scaled(1356), feedback = 0.77f, damp = 0.40f)
    )
    private val combR = arrayOf(
        CombFilter(scaled(1116 + 23), feedback = 0.80f, damp = 0.34f),
        CombFilter(scaled(1188 + 23), feedback = 0.79f, damp = 0.36f),
        CombFilter(scaled(1277 + 23), feedback = 0.78f, damp = 0.38f),
        CombFilter(scaled(1356 + 23), feedback = 0.77f, damp = 0.40f)
    )

    private val allPassL = arrayOf(
        AllPassFilter(scaled(556)),
        AllPassFilter(scaled(441))
    )
    private val allPassR = arrayOf(
        AllPassFilter(scaled(556 + 23)),
        AllPassFilter(scaled(441 + 23))
    )

    var wetMix: Float = 0.22f
    var dryMix: Float = 0.92f

    var outLeft: Float = 0f
        private set
    var outRight: Float = 0f
        private set

    fun process(inLeft: Float, inRight: Float) {
        val monoIn = (inLeft + inRight) * 0.25f

        var wetL = 0f
        var wetR = 0f
        for (i in 0 until 4) {
            wetL += combL[i].process(monoIn)
            wetR += combR[i].process(monoIn)
        }
        for (i in 0 until 2) {
            wetL = allPassL[i].process(wetL)
            wetR = allPassR[i].process(wetR)
        }

        outLeft = inLeft * dryMix + wetL * wetMix
        outRight = inRight * dryMix + wetR * wetMix
    }

    fun clear() {
        combL.forEach { it.clear() }
        combR.forEach { it.clear() }
        allPassL.forEach { it.clear() }
        allPassR.forEach { it.clear() }
        outLeft = 0f
        outRight = 0f
    }
}
