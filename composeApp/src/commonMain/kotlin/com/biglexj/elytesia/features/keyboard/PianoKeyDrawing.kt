package com.biglexj.elytesia.features.keyboard

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.biglexj.elytesia.theme.HandColorResolver
import com.biglexj.elytesia.theme.ResolvedMusicTheme
import com.biglexj.elytesia.theme.ThemeEffects

/**
 * Geometría precalculada para un rango de teclas [minPitch]..[maxPitch].
 * Evita recalcular índices O(N) en cada tecla, nota visible y partícula a 60-144 FPS.
 */
internal class PianoKeyLayout(
    val minPitch: Int,
    val maxPitch: Int
) {
    private val safeMin = minPitch.coerceIn(0, 127)
    private val safeMax = maxPitch.coerceIn(safeMin, 127)

    val whiteKeyCount: Int
    val whitePitches: IntArray
    val blackPitches: IntArray
    // Índice de tecla blanca (para teclas blancas) o de la tecla blanca inmediatamente a la izquierda (para teclas negras)
    private val anchorWhiteIndex = IntArray(128)
    private val blackLookup = BooleanArray(128)

    init {
        var whiteCount = 0
        var blackCount = 0
        for (p in safeMin..safeMax) {
            if (PianoKeyDrawing.isBlackKey(p)) blackCount++ else whiteCount++
        }
        whiteKeyCount = whiteCount.coerceAtLeast(1)

        val whites = IntArray(whiteCount)
        val blacks = IntArray(blackCount)
        var wIdx = 0
        var bIdx = 0
        for (p in safeMin..safeMax) {
            val black = PianoKeyDrawing.isBlackKey(p)
            blackLookup[p] = black
            if (black) {
                blacks[bIdx++] = p
                anchorWhiteIndex[p] = (wIdx - 1).coerceAtLeast(0)
            } else {
                whites[wIdx] = p
                anchorWhiteIndex[p] = wIdx
                wIdx++
            }
        }
        whitePitches = whites
        blackPitches = blacks
    }

    fun isBlack(pitch: Int): Boolean =
        if (pitch in 0..127) blackLookup[pitch] else PianoKeyDrawing.isBlackKey(pitch)

    fun keyLeft(pitch: Int, whiteKeyWidth: Float, blackKeyWidth: Float): Float {
        if (pitch !in 0..127) return 0f
        return if (blackLookup[pitch]) {
            (anchorWhiteIndex[pitch] + 1) * whiteKeyWidth - (blackKeyWidth * 0.5f)
        } else {
            anchorWhiteIndex[pitch] * whiteKeyWidth
        }
    }

    fun whiteKeyLeft(pitch: Int, whiteKeyWidth: Float): Float =
        if (pitch in 0..127) anchorWhiteIndex[pitch] * whiteKeyWidth else 0f

    fun keyWidth(pitch: Int, whiteKeyWidth: Float, blackKeyWidth: Float): Float =
        if (isBlack(pitch)) blackKeyWidth else whiteKeyWidth
}

/**
 * Caché de mediciones de texto para las 7 notas naturales (activas e inactivas).
 * Elimina 52 llamadas a TextMeasurer.measure por cada fotograma del teclado.
 */
internal class CachedNoteLabels(
    val activeLayouts: Array<TextLayoutResult?>,
    val inactiveLayouts: Array<TextLayoutResult?>
)

/**
 * Utilitarios de renderizado modular para teclas de piano y etiquetas (Material 3 Expressive).
 * Separa la lógica de dibujo de Canvas del composable de control táctil.
 */
object PianoKeyDrawing {

    private val WHITE_KEY_STROKE = Stroke(width = 1.2f)
    private val BLACK_KEY_STROKE = Stroke(width = 1f)
    private val SOLFEGE = arrayOf("Do", "Re", "Mi", "Fa", "Sol", "La", "Si")
    private val LETTERS = arrayOf("C", "D", "E", "F", "G", "A", "B")
    private val DEGREE_BY_PITCH_CLASS = intArrayOf(0, -1, 1, -1, 2, 3, -1, 4, -1, 5, -1, 6)
    private val INACTIVE_LABEL_COLOR = Color(0xFF0F172A)

    fun isBlackKey(pitch: Int): Boolean = when ((pitch % 12 + 12) % 12) {
        1, 3, 6, 8, 10 -> true
        else -> false
    }

    fun getWhiteKeyCount(minPitch: Int, maxPitch: Int): Int {
        var count = 0
        for (p in minPitch..maxPitch) {
            if (!isBlackKey(p)) count++
        }
        return count.coerceAtLeast(1)
    }

    fun getWhiteKeyIndex(pitch: Int, minPitch: Int): Int {
        var index = 0
        for (p in minPitch until pitch) {
            if (!isBlackKey(p)) index++
        }
        return index
    }

    internal fun buildNoteLabelCache(
        noteLabelMode: NoteLabelMode,
        isSmallFont: Boolean,
        textMeasurer: TextMeasurer
    ): CachedNoteLabels {
        val active = arrayOfNulls<TextLayoutResult>(7)
        val inactive = arrayOfNulls<TextLayoutResult>(7)
        if (noteLabelMode == NoteLabelMode.NONE) return CachedNoteLabels(active, inactive)

        val fontSize = if (isSmallFont) 7.sp else 10.sp
        val activeStyle = TextStyle(color = Color.White, fontSize = fontSize, fontWeight = FontWeight.Bold)
        val inactiveStyle = TextStyle(color = INACTIVE_LABEL_COLOR, fontSize = fontSize, fontWeight = FontWeight.Bold)

        for (degree in 0 until 7) {
            val label = when (noteLabelMode) {
                NoteLabelMode.SOLFEGE -> SOLFEGE[degree]
                NoteLabelMode.LETTERS -> LETTERS[degree]
                NoteLabelMode.NUMBERS -> (degree + 1).toString()
                NoteLabelMode.NONE -> ""
            }
            if (label.isNotEmpty()) {
                active[degree] = textMeasurer.measure(text = label, style = activeStyle, maxLines = 1)
                inactive[degree] = textMeasurer.measure(text = label, style = inactiveStyle, maxLines = 1)
            }
        }
        return CachedNoteLabels(active, inactive)
    }

    /**
     * Renderiza una Tecla Blanca (Nota Natural) en el canvas.
     */
    fun DrawScope.drawWhiteKey(
        left: Float,
        whiteKeyWidth: Float,
        height: Float,
        isUserActive: Boolean,
        isSongActive: Boolean,
        isWrong: Boolean,
        userTrack: Int?,
        songTrack: Int?,
        pitch: Int,
        musicTheme: ResolvedMusicTheme,
        themeEffects: ThemeEffects,
        materialColors: ColorScheme
    ) {
        val topLeft = Offset(left, 0f)
        val rectSize = Size(whiteKeyWidth, height)
        when {
            isWrong -> drawRect(
                brush = Brush.verticalGradient(
                    listOf(musicTheme.wrongNote.copy(alpha = 0.45f), musicTheme.wrongNote)
                ),
                topLeft = topLeft,
                size = rectSize
            )
            isSongActive -> {
                val trackColor = HandColorResolver.color(musicTheme, pitch, songTrack)
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(trackColor.copy(alpha = themeEffects.pressedGlow.coerceIn(0.15f, 0.85f)), trackColor)
                    ),
                    topLeft = topLeft,
                    size = rectSize
                )
            }
            isUserActive -> {
                val latchedColor = userTrack?.let { HandColorResolver.color(musicTheme, pitch, it) }
                    ?: musicTheme.whiteKeyPressed
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(latchedColor.copy(alpha = themeEffects.pressedGlow.coerceIn(0.15f, 0.85f)), latchedColor)
                    ),
                    topLeft = topLeft,
                    size = rectSize
                )
            }
            else -> drawRect(
                color = musicTheme.whiteKey,
                topLeft = topLeft,
                size = rectSize
            )
        }

        drawRect(
            color = materialColors.outline.copy(alpha = 0.35f),
            topLeft = topLeft,
            size = rectSize,
            style = WHITE_KEY_STROKE
        )
    }

    /**
     * Renderiza una Tecla Negra (Sostenidos y Bemoles) en el canvas.
     */
    fun DrawScope.drawBlackKey(
        left: Float,
        blackKeyWidth: Float,
        blackKeyHeight: Float,
        isUserActive: Boolean,
        isSongActive: Boolean,
        isWrong: Boolean,
        musicTheme: ResolvedMusicTheme,
        themeEffects: ThemeEffects,
        materialColors: ColorScheme
    ) {
        val topLeft = Offset(left, 0f)
        val rectSize = Size(blackKeyWidth, blackKeyHeight)
        when {
            isWrong -> drawRect(
                brush = Brush.verticalGradient(
                    listOf(musicTheme.wrongNote, musicTheme.wrongNote.copy(alpha = 0.55f))
                ),
                topLeft = topLeft,
                size = rectSize
            )
            isSongActive || isUserActive -> {
                val latchedColor = musicTheme.blackKeyPressed
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(latchedColor, latchedColor.copy(alpha = themeEffects.pressedGlow.coerceIn(0.2f, 0.85f)))
                    ),
                    topLeft = topLeft,
                    size = rectSize
                )
            }
            else -> drawRect(
                color = musicTheme.blackKey,
                topLeft = topLeft,
                size = rectSize
            )
        }

        drawRect(
            color = materialColors.outline,
            topLeft = topLeft,
            size = rectSize,
            style = BLACK_KEY_STROKE
        )
    }

    /**
     * Renderiza las etiquetas solfeo/letras sobre las teclas blancas usando layout cacheado.
     */
    internal fun DrawScope.drawNoteLabels(
        layout: PianoKeyLayout,
        whiteKeyWidth: Float,
        height: Float,
        cachedLabels: CachedNoteLabels,
        userActiveKeys: Set<Int>,
        songActiveKeys: Map<Int, Int>,
        wrongUserKeys: Set<Int>
    ) {
        val whites = layout.whitePitches
        for (i in whites.indices) {
            val pitch = whites[i]
            val degree = DEGREE_BY_PITCH_CLASS[(pitch % 12 + 12) % 12]
            if (degree < 0) continue

            val isActive = pitch in userActiveKeys || pitch in songActiveKeys || pitch in wrongUserKeys
            val textLayout = if (isActive) cachedLabels.activeLayouts[degree] else cachedLabels.inactiveLayouts[degree]
                ?: continue
            if (textLayout == null) continue

            val left = layout.whiteKeyLeft(pitch, whiteKeyWidth)
            drawText(
                textLayoutResult = textLayout,
                topLeft = Offset(
                    left + (whiteKeyWidth - textLayout.size.width) * 0.5f,
                    height - textLayout.size.height - 6f
                )
            )
        }
    }
}
