package com.biglexj.elytesia

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import com.biglexj.elytesia.features.library.*
import com.biglexj.elytesia.midi.DesktopMidiParser
import com.biglexj.elytesia.midi.getPlatformMidiDeviceManager
import com.biglexj.elytesia.storage.DesktopLocalStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File


// ─── Persistencia de estado de ventana ───────────────────────────────────────
private fun computeDefault32WindowSize(minW: Int = 480, minH: Int = 520): Pair<Int, Int> {
    return runCatching {
        val gc = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
            .defaultScreenDevice.defaultConfiguration
        val b = gc.bounds
        val insets = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(gc)
        val sw = b.width.toDouble()
        val sh = b.height.toDouble()
        val aw = (b.width - insets.left - insets.right).coerceAtLeast(1).toDouble()
        val ah = (b.height - insets.top - insets.bottom).coerceAtLeast(1).toDouble()
        val refH = if (sw >= sh) sh * 2.0 / 3.0 else minOf(sw, sh) * 2.0 / 3.0
        val minH32 = maxOf(minH.toDouble(), minW.toDouble() * 2.0 / 3.0)
        val maxH32 = minOf(ah, aw * 2.0 / 3.0)
        if (minH32 <= maxH32) {
            val h = kotlin.math.round(refH.coerceIn(minH32, maxH32)).toInt()
                .coerceIn(minH, ah.toInt().coerceAtLeast(minH))
            val w = kotlin.math.round(h * 1.5).toInt()
                .coerceIn(minW, aw.toInt().coerceAtLeast(minW))
            w to h
        } else {
            val w = kotlin.math.round((refH * 1.5).coerceIn(minOf(minW.toDouble(), aw), aw)).toInt()
            val h = kotlin.math.round(refH.coerceIn(minOf(minH.toDouble(), ah), ah)).toInt()
            w to h
        }
    }.getOrDefault(1080 to 720)
}

private data class PersistentWindowState(
    val widthDp: Int = 1080,
    val heightDp: Int = 720,
    val positionXDp: Int? = null,
    val positionYDp: Int? = null,
    val isMaximized: Boolean = false
) {
    companion object {
        fun load(file: File): PersistentWindowState {
            val (defW, defH) = computeDefault32WindowSize(480, 520)
            val fallback = PersistentWindowState(defW, defH, null, null, false)
            return runCatching {
                if (!file.isFile) return fallback
                val lines = file.readLines().associate {
                    val parts = it.split("=", limit = 2)
                    if (parts.size == 2) parts[0].trim() to parts[1].trim() else "" to ""
                }
                val rawW = (lines["width"]?.toIntOrNull() ?: defW).coerceIn(480, 3840)
                val rawH = (lines["height"]?.toIntOrNull() ?: defH).coerceIn(520, 2160)
                val posX = lines["positionX"]?.toIntOrNull()
                val posY = lines["positionY"]?.toIntOrNull()
                val max = lines["isMaximized"]?.toBooleanStrictOrNull() ?: false
                if (posX != null && posY != null) {
                    val screens = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                        .screenDevices
                        .map { it.defaultConfiguration.bounds }
                    val rect = java.awt.Rectangle(posX, posY, rawW, rawH)
                    val targetScreen = screens.firstOrNull { scr ->
                        val inter = scr.intersection(rect)
                        !inter.isEmpty && inter.width >= 120 && inter.height >= 80 && posY >= scr.y
                    }
                    if (targetScreen != null) {
                        val w = rawW.coerceAtMost(targetScreen.width).coerceAtLeast(480)
                        val h = rawH.coerceAtMost(targetScreen.height).coerceAtLeast(520)
                        PersistentWindowState(w, h, posX, posY, max)
                    } else {
                        PersistentWindowState(defW, defH, null, null, max)
                    }
                } else {
                    PersistentWindowState(rawW, rawH, null, null, max)
                }
            }.getOrDefault(fallback)
        }

        fun save(file: File, state: WindowState) {
            runCatching {
                file.parentFile?.mkdirs()
                val isMax = state.placement == WindowPlacement.Maximized
                val prev = load(file)
                val newWidth: Int
                val newHeight: Int
                val newPosX: Int?
                val newPosY: Int?

                if (isMax) {
                    newWidth = prev.widthDp
                    newHeight = prev.heightDp
                    newPosX = prev.positionXDp
                    newPosY = prev.positionYDp
                } else {
                    newWidth = state.size.width.value.toInt().coerceIn(480, 3840)
                    newHeight = state.size.height.value.toInt().coerceIn(520, 2160)
                    val pos = state.position
                    if (pos is WindowPosition.Absolute) {
                        newPosX = pos.x.value.toInt()
                        newPosY = pos.y.value.toInt()
                    } else {
                        newPosX = prev.positionXDp
                        newPosY = prev.positionYDp
                    }
                }
                val sb = StringBuilder()
                sb.appendLine("width=$newWidth")
                sb.appendLine("height=$newHeight")
                if (newPosX != null && newPosY != null) {
                    sb.appendLine("positionX=$newPosX")
                    sb.appendLine("positionY=$newPosY")
                }
                sb.appendLine("isMaximized=$isMax")
                file.writeText(sb.toString())
            }
        }
    }
}

fun main() {
    println(">>> [ELY-TESIA] Iniciando secuencia de arranque de app desktop...")
    // Forzar que AWT use el hilo correcto desde el inicio en macOS/Windows
    System.setProperty("apple.awt.UIElement", "false")

    application {
        val appIcon = remember {
            runCatching {
                val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("elytesia-icon.png")
                stream?.use { loadImageBitmap(it) }?.let { BitmapPainter(it) }
            }.getOrNull()
        }
        val windowStateFile = File(
            System.getenv("APPDATA") ?: System.getProperty("user.home"),
            "Ely-Tesia/window_state.txt"
        )
        val savedWindowState = remember { PersistentWindowState.load(windowStateFile) }

        val windowState = remember {
            WindowState(
                size = DpSize(savedWindowState.widthDp.dp, savedWindowState.heightDp.dp),
                position = if (savedWindowState.positionXDp != null && savedWindowState.positionYDp != null) {
                    WindowPosition(savedWindowState.positionXDp.dp, savedWindowState.positionYDp.dp)
                } else {
                    WindowPosition(Alignment.Center)
                },
                placement = if (savedWindowState.isMaximized) WindowPlacement.Maximized else WindowPlacement.Floating
            )
        }

        Window(
            onCloseRequest = {
                PersistentWindowState.save(windowStateFile, windowState)
                exitApplication()
            },
            title = "Ely-Tesia - Visualizador MIDI",
            icon = appIcon,
            state = windowState
        ) {
            DisposableEffect(window) {
                runCatching {
                    val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("elytesia-icon.png")
                    stream?.use { javax.imageio.ImageIO.read(it) }?.let { window.iconImage = it }
                }
                onDispose {}
            }
            LaunchedEffect(Unit) {
                window.minimumSize = java.awt.Dimension(480, 520)
                if (savedWindowState.isMaximized) {
                    windowState.placement = WindowPlacement.Maximized
                }
                withContext(Dispatchers.IO) {
                    runCatching {
                        val demoFile = File("demo_escala.mid")
                        if (!demoFile.exists()) {
                            DesktopMidiParser.generateSampleMidiFile(demoFile)
                        }

                        val midiDemosDir = File("midi_demos")
                        if (midiDemosDir.exists() && midiDemosDir.isDirectory) {
                            val filesToCheck = listOf("bach_prelude.mid", "escala_do.mid", "bella_ciao.mid", "gymnopedie.mid")
                            val needsRecreation = filesToCheck.any {
                                val f = File(midiDemosDir, it)
                                !f.exists() || f.length() < 100
                            }
                            if (needsRecreation) {
                                DesktopMidiParser.writeMidiFile(generateDemoSong(), File(midiDemosDir, "bach_prelude.mid"))
                                DesktopMidiParser.writeMidiFile(generateScaleSong(), File(midiDemosDir, "escala_do.mid"))
                                DesktopMidiParser.writeMidiFile(generateBellaCiaoSong(), File(midiDemosDir, "bella_ciao.mid"))
                                DesktopMidiParser.writeMidiFile(generateGymnopedieSong(), File(midiDemosDir, "gymnopedie.mid"))
                            }
                        }
                    }
                }
                window.toFront()
                window.requestFocusInWindow()
            }

            val midiManager = remember { getPlatformMidiDeviceManager() }
            val localStorage = remember { DesktopLocalStorage() }
            var importedThemeJson by remember { mutableStateOf<String?>(null) }

            App(
                midiDeviceManager = midiManager,
                localStorage = localStorage,
                showProgressWhenIdle = false,
                simplifyPlaybackChrome = true,
                onParseMidiBytes = { bytes, name -> DesktopMidiParser.parseMidiBytes(bytes, name) },
                onLoadMidiFile = {
                    val fileDialog = FileDialog(null as Frame?, "Seleccionar Archivo MIDI", FileDialog.LOAD)
                    fileDialog.file = "*.mid;*.midi"
                    fileDialog.isVisible = true
                    if (fileDialog.directory != null && fileDialog.file != null) {
                        val file = File(fileDialog.directory, fileDialog.file)
                        try {
                            DesktopMidiParser.parseMidiFile(file)
                        } catch (e: Exception) {
                            println("Error al cargar archivo MIDI: ${e.message}")
                            null
                        }
                    } else {
                        null
                    }
                },
                onExportMidiFile = { song ->
                    val fileDialog = FileDialog(null as Frame?, "Exportar grabación MIDI", FileDialog.SAVE)
                    fileDialog.file = "${song.name.replace(" ", "_")}.mid"
                    fileDialog.isVisible = true
                    if (fileDialog.directory != null && fileDialog.file != null) {
                        runCatching {
                            val chosenName = fileDialog.file.let {
                                if (it.endsWith(".mid", ignoreCase = true)) it else "$it.mid"
                            }
                            DesktopMidiParser.writeMidiFile(song, File(fileDialog.directory, chosenName))
                        }.onFailure { println("Error al exportar MIDI: ${it.message}") }.isSuccess
                    } else false
                },
                onRequestThemeFile = {
                    val dialog = FileDialog(null as Frame?, "Importar tema Ely-Tesia", FileDialog.LOAD)
                    dialog.file = "*.elytheme.json;*.json"
                    dialog.isVisible = true
                    if (dialog.directory != null && dialog.file != null) {
                        runCatching { File(dialog.directory, dialog.file).readText() }
                            .onSuccess { importedThemeJson = it }
                            .onFailure { println("Error al importar tema: ${it.message}") }
                    }
                },
                importedThemeJson = importedThemeJson,
                onImportedThemeConsumed = { importedThemeJson = null },
                onRequestExportTheme = { fileName, json ->
                    val dialog = FileDialog(null as Frame?, "Exportar tema Ely-Tesia", FileDialog.SAVE)
                    dialog.file = fileName
                    dialog.isVisible = true
                    if (dialog.directory != null && dialog.file != null) {
                        val chosenName = if (dialog.file.endsWith(".json", true)) dialog.file else "${dialog.file}.elytheme.json"
                        runCatching { File(dialog.directory, chosenName).writeText(json) }
                            .onFailure { println("Error al exportar tema: ${it.message}") }
                    }
                }
            )
        }
    }
}
