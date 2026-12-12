package com.biglexj.elytesia.features.keyboard


import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.biglexj.elytesia.model.NoteEvent
import com.biglexj.elytesia.features.player.PlaybackLogic
import com.biglexj.elytesia.theme.*
import kotlin.random.Random

// Estructura para las partículas de brillo que salen al pulsar teclas
class NoteParticle(
    val pitch: Int,
    var y: Float,
    val speedY: Float,
    val color: Color,
    val size: Float,
    var alpha: Float,
    var life: Float, // 1.0f a 0.0f
    val xJitter: Int
)

private val NOTE_CORNER_RADIUS = CornerRadius(6f, 6f)
private val HEAD_GLOW_CORNER_RADIUS = CornerRadius(3f, 3f)
private val NOTE_BORDER_STROKE = Stroke(width = 1f)
private val GRID_LINE_COLOR = BorderGray.copy(alpha = 0.15f)
private val HEAD_GLOW_COLOR = Color.White.copy(alpha = 0.40f)

@Composable
fun PianoRollCanvas(
    notes: List<NoteEvent>,
    currentTimeMsProvider: () -> Float,
    activeKeys: Map<Int, Int>,
    activeTracks: Map<Int, Int> = emptyMap(),
    minPitch: Int = 21,
    maxPitch: Int = 108,
    modifier: Modifier = Modifier,
    timeWindowMs: Long = 2000L // Cuánto tiempo de notas cabe en la pantalla verticalmente
) {
    val particles = remember { ArrayList<NoteParticle>(MAX_PARTICLES) }
    val timeline = remember(notes) { PlaybackLogic.TimelineIndex(notes) }
    val keyLayout = remember(minPitch, maxPitch) { PianoKeyLayout(minPitch, maxPitch) }
    val musicTheme = LocalElyMusicTheme.current
    val themeEffects = LocalElyThemeEffects.current
    val trailAlpha = remember(themeEffects.noteTrail) { (themeEffects.noteTrail * 0.40f).coerceIn(0.12f, 0.70f) }
    val gradientColorCache = remember(musicTheme, trailAlpha) { HashMap<Color, List<Color>>(8) }

    // Generador de partículas desacoplado de la fase de composición mediante snapshotFlow.
    LaunchedEffect(activeKeys, musicTheme, themeEffects) {
        snapshotFlow { activeKeys.toMap() }.collect { snapshot ->
            if (snapshot.isNotEmpty()) {
                val intensity = themeEffects.particleIntensity.coerceAtLeast(0.1f)
                snapshot.forEach { (pitch, track) ->
                    if (particles.size >= MAX_PARTICLES) {
                        particles.removeAt(0)
                    }

                    val particleColor = HandColorResolver.color(musicTheme, pitch, track)

                    particles.add(
                        NoteParticle(
                            pitch = pitch,
                            y = 0f,
                            speedY = Random.nextFloat() * 4f + 2f,
                            color = particleColor,
                            size = (Random.nextFloat() * 6f + 4f) * intensity,
                            alpha = 1.0f,
                            life = 1.0f,
                            xJitter = Random.nextInt(-8, 8)
                        )
                    )
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val whiteKeyWidth = width / keyLayout.whiteKeyCount
        val blackKeyWidth = whiteKeyWidth * 0.58f
        val invTimeWindow = 1f / timeWindowMs.toFloat()

        // 1. Dibujar líneas de cuadrícula verticales sutiles (O(1) por tecla)
        val whitePitches = keyLayout.whitePitches
        for (i in whitePitches.indices) {
            val left = keyLayout.whiteKeyLeft(whitePitches[i], whiteKeyWidth)
            drawLine(
                color = GRID_LINE_COLOR,
                start = Offset(left, 0f),
                end = Offset(left, height),
                strokeWidth = 1f
            )
        }

        // 2. Dibujar Notas que Caen (Sub-pixel smooth, lookups O(1), mínimas asignaciones)
        val currentTime = currentTimeMsProvider()
        val currentLong = currentTime.toLong()

        timeline.forEachVisibleNote(currentLong, timeWindowMs) { note ->
            val x = keyLayout.keyLeft(note.pitch, whiteKeyWidth, blackKeyWidth)
            val noteWidth = keyLayout.keyWidth(note.pitch, whiteKeyWidth, blackKeyWidth)

            val yBottom = height * (1f - (note.startTimeMs - currentTime) * invTimeWindow)
            val yTop = height * (1f - ((note.startTimeMs + note.durationMs) - currentTime) * invTimeWindow)

            val drawY = yTop.coerceIn(0f, height)
            val drawBottom = yBottom.coerceIn(0f, height)
            val drawHeight = drawBottom - drawY

            if (drawHeight > 0f) {
                val baseColor = HandColorResolver.color(musicTheme, note.pitch, note.track)
                val gradientColors = gradientColorCache.getOrPut(baseColor) {
                    listOf(
                        baseColor.copy(alpha = trailAlpha),
                        baseColor.copy(alpha = 0.95f)
                    )
                }

                // 1. Estela y desenfoque de movimiento vertical (Motion Blur / Trail)
                val noteBrush = Brush.verticalGradient(
                    colors = gradientColors,
                    startY = drawY,
                    endY = drawBottom
                )

                val rectTopLeft = Offset(x + 2f, drawY)
                val rectSize = Size((noteWidth - 4f).coerceAtLeast(1f), drawHeight)

                drawRoundRect(
                    brush = noteBrush,
                    topLeft = rectTopLeft,
                    size = rectSize,
                    cornerRadius = NOTE_CORNER_RADIUS
                )

                // 2. Cabeza luminosa de impacto en el extremo inferior (Head Glow)
                if (drawHeight >= 6f) {
                    val headHeight = (noteWidth * 0.35f).coerceIn(2f, 8f).coerceAtMost(drawHeight * 0.45f)
                    drawRoundRect(
                        color = HEAD_GLOW_COLOR,
                        topLeft = Offset(x + 3f, drawBottom - headHeight),
                        size = Size((noteWidth - 6f).coerceAtLeast(1f), headHeight),
                        cornerRadius = HEAD_GLOW_CORNER_RADIUS
                    )
                }

                // 3. Contorno armónico suavizado
                drawRoundRect(
                    color = baseColor.copy(alpha = 0.55f),
                    topLeft = rectTopLeft,
                    size = rectSize,
                    cornerRadius = NOTE_CORNER_RADIUS,
                    style = NOTE_BORDER_STROKE
                )
            }
        }

        // 3. Actualizar física y dibujar partículas directamente en DrawScope (swap-remove O(1))
        if (particles.isNotEmpty()) {
            var i = particles.lastIndex
            while (i >= 0) {
                val p = particles[i]
                p.y += p.speedY
                p.life -= 0.04f
                p.alpha = p.life.coerceIn(0f, 1f)

                if (p.life <= 0f) {
                    val lastIndex = particles.lastIndex
                    if (i != lastIndex) {
                        particles[i] = particles[lastIndex]
                    }
                    particles.removeAt(lastIndex)
                } else {
                    val xOffset = keyLayout.keyLeft(p.pitch, whiteKeyWidth, blackKeyWidth)
                    val noteWidth = keyLayout.keyWidth(p.pitch, whiteKeyWidth, blackKeyWidth)
                    val centerX = xOffset + (noteWidth * 0.5f)
                    val drawY = height - p.y

                    if (drawY > 0f) {
                        drawCircle(
                            color = p.color.copy(alpha = p.alpha),
                            radius = p.size,
                            center = Offset(centerX + p.xJitter, drawY)
                        )
                    }
                }
                i--
            }
        }
    }
}

@Composable
fun PianoRollCanvas(
    notes: List<NoteEvent>,
    currentTimeMs: Long,
    activeKeys: Map<Int, Int>,
    activeTracks: Map<Int, Int> = emptyMap(),
    minPitch: Int = 21,
    maxPitch: Int = 108,
    modifier: Modifier = Modifier,
    timeWindowMs: Long = 2000L
) = PianoRollCanvas(
    notes = notes,
    currentTimeMsProvider = { currentTimeMs.toFloat() },
    activeKeys = activeKeys,
    activeTracks = activeTracks,
    minPitch = minPitch,
    maxPitch = maxPitch,
    modifier = modifier,
    timeWindowMs = timeWindowMs
)

private const val MAX_PARTICLES = 160
