package com.biglexj.elytesia.features.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.biglexj.elytesia.features.instrument.InstrumentSelectionPanel
import com.biglexj.elytesia.features.instrument.KeyboardConfigPanel
import com.biglexj.elytesia.features.keyboard.NoteLabelMode
import com.biglexj.elytesia.features.keyboard.PianoKeyboard
import com.biglexj.elytesia.features.keyboard.PianoRollCanvas
import com.biglexj.elytesia.features.library.DemoSongs
import com.biglexj.elytesia.features.library.LibraryPanel
import com.biglexj.elytesia.features.player.PlaybackControlBar
import com.biglexj.elytesia.features.player.HandMode
import com.biglexj.elytesia.features.player.PlaybackLogic
import com.biglexj.elytesia.features.theme.ThemeManagerPanel
import com.biglexj.elytesia.midi.InstrumentType
import com.biglexj.elytesia.midi.MidiDeviceManager
import com.biglexj.elytesia.midi.getPlatformMidiDeviceManager
import com.biglexj.elytesia.model.Song
import com.biglexj.elytesia.model.NoteEvent
import com.biglexj.elytesia.shared.components.ElyToast
import com.biglexj.elytesia.storage.AppStateCodec
import com.biglexj.elytesia.storage.LocalStorage
import com.biglexj.elytesia.storage.NoOpLocalStorage
import com.biglexj.elytesia.theme.*
import com.biglexj.elytesia.update.UpdateChecker
import com.biglexj.elytesia.update.UpdateModalDialog
import com.biglexj.elytesia.update.UpdateResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ElyTesiaAppContent(
    midiDeviceManager: MidiDeviceManager = remember { getPlatformMidiDeviceManager() },
    onLoadMidiFile: (() -> Song?)? = null,
    onRequestMidiFile: (() -> Unit)? = null,
    importedSong: Song? = null,
    onImportedSongConsumed: (() -> Unit)? = null,
    onExportMidiFile: ((Song) -> Boolean)? = null,
    onRequestExportMidiFile: ((Song) -> Unit)? = null,
    localStorage: LocalStorage = NoOpLocalStorage,
    onParseMidiBytes: ((ByteArray, String) -> Song)? = null,
    onPracticeActivityChanged: (Boolean) -> Unit = {},
    onRequestThemeFile: (() -> Unit)? = null,
    importedThemeJson: String? = null,
    onImportedThemeConsumed: (() -> Unit)? = null,
    onRequestExportTheme: ((String, String) -> Unit)? = null,
    showProgressWhenIdle: Boolean = true,
    simplifyPlaybackChrome: Boolean = false,
    centerPlaybackControls: Boolean = false
) {
    val restoredState = remember(localStorage) { AppStateCodec.decode(localStorage.read()) }
    val restoredThemes = remember(restoredState) {
        restoredState?.importedThemes.orEmpty().mapNotNull { ThemeJsonCodec.decode(it).getOrNull() }
    }
    val installedThemes = remember {
        mutableStateListOf<ElyThemeDefinition>().apply {
            addAll(ThemeDefaults.builtIns)
            restoredThemes.forEach { restored -> if (none { it.id == restored.id }) add(restored) }
        }
    }

    var selectedThemeId by remember {
        mutableStateOf(
            restoredState?.selectedThemeId?.let {
                if (it == "com.biglexj.high-contrast") ThemeDefaults.Aurora.id else it
            } ?: ThemeDefaults.Aurora.id
        )
    }
    var colorMode by remember { mutableStateOf(restoredState?.colorMode ?: ThemeMode.AUTO) }
    var useDynamicColor by remember { mutableStateOf(restoredState?.useDynamicColor ?: false) }
    val systemInDark = androidx.compose.foundation.isSystemInDarkTheme()
    val effectiveDark = when (colorMode) {
        ThemeMode.AUTO -> systemInDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val activeTheme = if (selectedThemeId == ThemeDefaults.Aurora.id || selectedThemeId == ThemeDefaults.Classic.id) {
        ThemeDefaults.resolve(selectedThemeId, effectiveDark)
    } else {
        installedThemes.firstOrNull { it.id == selectedThemeId } ?: ThemeDefaults.resolve(ThemeDefaults.Aurora.id, effectiveDark)
    }
    val platformColorScheme = rememberPlatformColorScheme(enabled = useDynamicColor, darkTheme = effectiveDark)

    var isSidebarVisible by remember { mutableStateOf(true) }
    var activeSidebar by remember { mutableStateOf<SidebarMode?>(SidebarMode.BIBLIOTECA) }
    val closeAllMenus = {
        isSidebarVisible = false
        activeSidebar = null
    }
    val onSidebarModeClick: (SidebarMode) -> Unit = { mode ->
        activeSidebar = if (activeSidebar == mode) null else mode
    }
    val demoSongs = remember { DemoSongs.all }
    val customSongs = remember {
        mutableStateListOf<Song>().apply {
            // Restaurar canciones importadas guardadas en sesiones anteriores
            restoredState?.songs
                ?.filter { saved -> demoSongs.none { demo -> demo.name == saved.name } }
                ?.let { addAll(it) }
        }
    }
    val allSongs = remember(customSongs.size) { demoSongs + customSongs }

    var loadedSongName by rememberSaveable { mutableStateOf<String?>(demoSongs.firstOrNull()?.name) }
    var loadedSong by remember { mutableStateOf<Song?>(demoSongs.firstOrNull()) }
    var currentTimeMs by remember { mutableStateOf(0L) }
    var currentTimeFractionalMs by remember { mutableFloatStateOf(0f) }
    var isPlaying by remember { mutableStateOf(false) }

    var toastMessage by remember { mutableStateOf<String?>(null) }
    var updateModalResult by remember { mutableStateOf<UpdateResult?>(null) }

    // Verificación silenciosa de actualizaciones al iniciar la aplicación
    LaunchedEffect(Unit) {
        runCatching {
            val result = kotlinx.coroutines.withTimeoutOrNull(4000L) {
                UpdateChecker.checkForUpdates()
            }
            if (result != null && result.isUpdateAvailable && result.error == null) {
                updateModalResult = result
            }
        }
    }

    val effectiveRequestMidi = onRequestMidiFile ?: if (onLoadMidiFile != null) {
        {
            val song = onLoadMidiFile()
            if (song != null) {
                if (customSongs.none { it.name == song.name }) {
                    customSongs.add(song)
                }
                loadedSong = song
                loadedSongName = song.name
                currentTimeMs = 0L
                currentTimeFractionalMs = 0f
                isPlaying = false
                closeAllMenus()
            }
        }
    } else null

    LaunchedEffect(importedSong) {
        val s = importedSong
        if (s != null) {
            if (customSongs.none { it.name == s.name }) {
                customSongs.add(s)
            }
            loadedSong = s
            loadedSongName = s.name
            currentTimeMs = 0L
            currentTimeFractionalMs = 0f
            isPlaying = false
            onImportedSongConsumed?.invoke()
        }
    }
    var waitMode by rememberSaveable { mutableStateOf(false) }
    var loopEnabled by rememberSaveable { mutableStateOf(false) }
    var handMode by rememberSaveable { mutableStateOf(HandMode.AMBAS) }
    var loopStartMs by rememberSaveable { mutableStateOf<Long?>(null) }
    var loopEndMs by rememberSaveable { mutableStateOf<Long?>(null) }
    var speedMultiplier by rememberSaveable { mutableStateOf(1.0f) }
    var transposeSemitones by rememberSaveable { mutableStateOf(0) }
    var metronomeEnabled by rememberSaveable { mutableStateOf(false) }
    var internalSoundEnabled by rememberSaveable { mutableStateOf(restoredState?.internalSoundEnabled ?: true) }
    var noteLabelMode by rememberSaveable { mutableStateOf(NoteLabelMode.NONE) }

    var availableDevices by remember { mutableStateOf(emptyList<String>()) }
    var selectedDevice by remember { mutableStateOf("") }
    var availableAudioOutputs by remember { mutableStateOf(listOf("Sistema (Predeterminado)")) }
    var selectedAudioOutput by remember { mutableStateOf("Sistema (Predeterminado)") }
    var selectedInstrument by remember { mutableStateOf(InstrumentType.PIANO_ACUSTICO) }

    var minPitch by remember { mutableStateOf(21) }
    var maxPitch by remember { mutableStateOf(108) }
    var mappingMode by remember { mutableStateOf(false) }
    var mappingStep by remember { mutableStateOf(0) }

    var loopCountdown by remember { mutableStateOf<Int?>(null) }
    var isLoopWaitingForMidi by remember { mutableStateOf(false) }

    var correctNotesCount by remember { mutableStateOf(0) }
    var wrongNotesCount by remember { mutableStateOf(0) }
    var currentStreak by remember { mutableStateOf(0) }
    var lastEvaluatedPitch by remember { mutableStateOf<Int?>(null) }

    val activeKeys = remember { mutableStateMapOf<Int, Int>() }
    var userActiveKeys by remember { mutableStateOf(emptySet<Int>()) }
    var wrongUserKeys by remember { mutableStateOf(emptySet<Int>()) }

    // Estos valores pueden cambiar mientras el reloj sigue activo. Se actualizan sin
    // reiniciar la corrutina de reproducción en cada ajuste de práctica.
    val currentWaitMode by rememberUpdatedState(waitMode)
    val currentLoopEnabled by rememberUpdatedState(loopEnabled)
    val currentLoopStartMs by rememberUpdatedState(loopStartMs)
    val currentLoopEndMs by rememberUpdatedState(loopEndMs)
    val currentLoopCountdown by rememberUpdatedState(loopCountdown)
    val currentLoopWaitingForMidi by rememberUpdatedState(isLoopWaitingForMidi)
    val currentSelectedDevice by rememberUpdatedState(selectedDevice)
    val currentHandMode by rememberUpdatedState(handMode)
    val currentInternalSoundEnabled by rememberUpdatedState(internalSoundEnabled)
    val currentSpeedMultiplier by rememberUpdatedState(speedMultiplier)

    // Persistencia automática de estado en segundo plano (sin bloquear el hilo de UI)
    LaunchedEffect(localStorage) {
        snapshotFlow {
            // Captura todos los estados observables que deben persistirse
            listOf(
                customSongs.size,
                installedThemes.size,
                selectedThemeId.hashCode(),
                colorMode.ordinal,
                useDynamicColor.hashCode(),
                internalSoundEnabled.hashCode(),
                minPitch,
                maxPitch
            )
        }.drop(1).collect {
            val state = com.biglexj.elytesia.storage.SavedAppState(
                minPitch = minPitch,
                maxPitch = maxPitch,
                internalSoundEnabled = internalSoundEnabled,
                noteLabelMode = noteLabelMode.name,
                selectedAudioDevice = selectedAudioOutput,
                selectedSongName = loadedSong?.name,
                selectedInstrument = selectedInstrument.name,
                selectedThemeId = selectedThemeId,
                colorMode = colorMode,
                useDynamicColor = useDynamicColor,
                importedThemes = installedThemes
                    .filter { !it.builtIn }
                    .mapNotNull { runCatching { ThemeJsonCodec.encode(it) }.getOrNull() },
                songs = customSongs.toList()
            )
            withContext(Dispatchers.IO) {
                localStorage.write(AppStateCodec.encode(state))
            }
        }
    }

    // Sincronización automática de canción al rotar o cambiar orientación
    LaunchedEffect(loadedSongName) {
        if (loadedSongName != null && loadedSong?.name != loadedSongName) {
            val found = demoSongs.firstOrNull { it.name == loadedSongName }
            if (found != null) {
                loadedSong = found
            }
        }
    }

    // Canción efectiva adaptada con la transposición (desplazamiento de semitonos)
    val effectiveSong = remember(loadedSong, transposeSemitones) {
        if (loadedSong == null || transposeSemitones == 0) loadedSong
        else {
            loadedSong!!.copy(
                notes = loadedSong!!.notes.map { note ->
                    note.copy(pitch = (note.pitch + transposeSemitones).coerceIn(21, 108))
                }
            )
        }
    }
    val songTimeline = remember(effectiveSong) {
        effectiveSong?.let { PlaybackLogic.TimelineIndex(it.notes) }
    }

    // Inicialización del motor de audio y MIDI
    LaunchedEffect(Unit) {
        runCatching {
            availableDevices = midiDeviceManager.getAvailableDevices()
        }
        // Aplicar instrumento inicial al sintetizador interno
        midiDeviceManager.selectInstrument(selectedInstrument)
    }

    // Propagar cambio de instrumento al sintetizador en tiempo real
    LaunchedEffect(selectedInstrument) {
        midiDeviceManager.selectInstrument(selectedInstrument)
    }

    // Sincronizar salida de sonido virtual con el motor MIDI de plataforma
    LaunchedEffect(internalSoundEnabled) {
        midiDeviceManager.setInternalSoundEnabled(internalSoundEnabled)
    }

    // Abrir y conectar el dispositivo MIDI seleccionado
    LaunchedEffect(selectedDevice) {
        if (selectedDevice.isNotBlank()) {
            midiDeviceManager.openDevice(
                deviceName = selectedDevice,
                onNoteOn = { _, velocity ->
                    if (velocity > 0) {
                        isLoopWaitingForMidi = false
                    }
                },
                onNoteOff = { _ -> },
                onControlChange = { _, _, _ -> }
            )
        }
    }


    // Playback Loop Clock (sin asignaciones por fotograma y sin reiniciar al ajustar BPM)
    LaunchedEffect(isPlaying, effectiveSong, songTimeline) {
        val song = effectiveSong
        val timeline = songTimeline
        if (!isPlaying || song == null || timeline == null) return@LaunchedEffect

        var lastTime = withFrameNanos { it }
        val playingNotes = HashMap<Int, NoteEvent>(16)
        val activeNotesByPitch = HashMap<Int, NoteEvent>(16)
        val nextActiveKeys = HashMap<Int, Int>(16)
        val previousActiveKeys = HashMap<Int, Int>(16)
        val stoppedPitches = ArrayList<Int>(16)

        try {
            while (isPlaying) {
                val now = withFrameNanos { it }
                val deltaMs = ((now - lastTime) / 1_000_000.0 * currentSpeedMultiplier).toFloat()
                lastTime = now

                if (!currentWaitMode && !currentLoopWaitingForMidi && currentLoopCountdown == null) {
                    currentTimeFractionalMs += deltaMs
                    val currentMs = currentTimeFractionalMs.toLong()
                    // Actualizar el reloj del encabezado solo al cambiar de segundo (1 Hz en vez de 60+ Hz)
                    if (currentMs / 1000L != currentTimeMs / 1000L) {
                        currentTimeMs = currentMs
                    }

                    // Verificación de Bucle de Sección A-B activa
                    if (currentLoopEndMs != null && currentTimeFractionalMs >= currentLoopEndMs!!) {
                        val targetStart = (currentLoopStartMs ?: 0L).toFloat()
                        currentTimeFractionalMs = targetStart
                        currentTimeMs = targetStart.toLong()
                        playingNotes.keys.forEach { midiDeviceManager.playNoteDirect(it, 0) }
                        playingNotes.clear()
                        activeKeys.clear()
                        previousActiveKeys.clear()
                        lastTime = withFrameNanos { it }
                    } else if (currentTimeFractionalMs >= song.durationMs) {
                        if (currentLoopEnabled) {
                            val targetStart = (currentLoopStartMs ?: 0L).toFloat()
                            currentTimeFractionalMs = targetStart
                            currentTimeMs = targetStart.toLong()
                            playingNotes.keys.forEach { midiDeviceManager.playNoteDirect(it, 0) }
                            playingNotes.clear()
                            activeKeys.clear()
                            previousActiveKeys.clear()

                            // Conteo regresivo (3, 2, 1) antes de reiniciar bucle
                            loopCountdown = 3
                            delay(1000)
                            loopCountdown = 2
                            delay(1000)
                            loopCountdown = 1
                            delay(1000)
                            loopCountdown = null

                            // Si hay teclado MIDI conectado, entrar en modo espera hasta tocar primera tecla
                            if (currentSelectedDevice.isNotBlank()) {
                                isLoopWaitingForMidi = true
                                while (currentLoopWaitingForMidi && isPlaying && currentLoopEnabled) {
                                    delay(50)
                                }
                            }

                            // Sincronizar el reloj de fotogramas justo cuando arranca la canción
                            lastTime = withFrameNanos { it }
                            currentTimeFractionalMs = targetStart
                            currentTimeMs = targetStart.toLong()
                        } else {
                            isPlaying = false
                            currentTimeFractionalMs = 0f
                            currentTimeMs = 0L
                            activeKeys.clear()
                            previousActiveKeys.clear()
                            break
                        }
                    }
                }

                val currentMs = currentTimeFractionalMs.toLong()
                val handFilter = currentHandMode
                val soundEnabled = currentInternalSoundEnabled
                nextActiveKeys.clear()
                activeNotesByPitch.clear()

                timeline.forEachActiveNote(currentMs) { note ->
                    val matchesHand = when (handFilter) {
                        HandMode.MANO_IZQUIERDA -> HandColorResolver.isLeftHand(note.pitch, note.track)
                        HandMode.MANO_DERECHA -> !HandColorResolver.isLeftHand(note.pitch, note.track)
                        HandMode.AMBAS -> true
                    }
                    if (matchesHand) {
                        nextActiveKeys[note.pitch] = note.track
                    }
                    if (soundEnabled) {
                        val existing = activeNotesByPitch[note.pitch]
                        if (existing == null || note.startTimeMs > existing.startTimeMs) {
                            activeNotesByPitch[note.pitch] = note
                        }
                    }
                }

                if (nextActiveKeys != previousActiveKeys) {
                    activeKeys.clear()
                    activeKeys.putAll(nextActiveKeys)
                    previousActiveKeys.clear()
                    previousActiveKeys.putAll(nextActiveKeys)
                }

                if (soundEnabled) {
                    // 1. Apagar notas que finalizaron
                    stoppedPitches.clear()
                    for (pitch in playingNotes.keys) {
                        if (!activeNotesByPitch.containsKey(pitch)) {
                            stoppedPitches.add(pitch)
                        }
                    }
                    for (i in stoppedPitches.indices) {
                        val pitch = stoppedPitches[i]
                        midiDeviceManager.playNoteDirect(pitch, 0)
                        playingNotes.remove(pitch)
                    }

                    // 2. Iniciar notas nuevas o re-disparar notas repetidas consecutivas en la misma tecla
                    for ((pitch, activeNote) in activeNotesByPitch) {
                        val previousNote = playingNotes[pitch]
                        if (previousNote == null) {
                            midiDeviceManager.playNoteDirect(pitch, activeNote.velocity)
                            playingNotes[pitch] = activeNote
                        } else if (previousNote != activeNote) {
                            midiDeviceManager.playNoteDirect(pitch, 0)
                            midiDeviceManager.playNoteDirect(pitch, activeNote.velocity)
                            playingNotes[pitch] = activeNote
                        }
                    }
                } else if (playingNotes.isNotEmpty()) {
                    playingNotes.keys.forEach { midiDeviceManager.playNoteDirect(it, 0) }
                    playingNotes.clear()
                }
            }
        } catch (e: Exception) {
            println("Aviso en bucle de reproducción: ${e.message}")
        } finally {
            midiDeviceManager.stopAllNotes()
        }
    }

    ElyTesiaTheme(
        theme = activeTheme,
        platformColorScheme = platformColorScheme,
        useDynamicColor = useDynamicColor
    ) {
        val colors = MaterialTheme.colorScheme

        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
            ) {
                val isCompact = maxWidth < 600.dp
                val isCompactHeight = maxHeight < 480.dp

                Row(modifier = Modifier.fillMaxSize().background(colors.background)) {
                    // Navigation Sidebar + Panel: En Desktop (side-by-side)
                    if (!isCompact && isSidebarVisible) {
                        SidebarNavigation(
                            selectedMode = activeSidebar,
                            onModeSelected = onSidebarModeClick,
                            onShowToast = { toastMessage = it },
                            onShowUpdateModal = { updateModalResult = it }
                        )
                        // Panel de contenido del submenú seleccionado (se cierra al pulsar de nuevo el mismo botón)
                        if (activeSidebar != null) {
                            Box(
                                modifier = Modifier
                                    .width(320.dp)
                                    .fillMaxHeight()
                                    .background(colors.surface)
                            ) {
                                SidebarContentPanel(
                                    activeSidebar = activeSidebar,
                                    demoSongs = allSongs,
                                    loadedSong = loadedSong,
                                    selectedInstrument = selectedInstrument,
                                    availableDevices = availableDevices,
                                    selectedDevice = selectedDevice,
                                    internalSoundEnabled = internalSoundEnabled,
                                    installedThemes = installedThemes,
                                    selectedThemeId = selectedThemeId,
                                    colorMode = colorMode,
                                    useDynamicColor = useDynamicColor,
                                    onRequestMidiFile = effectiveRequestMidi,
                                    onRequestThemeFile = onRequestThemeFile,
                                    onRequestExportTheme = onRequestExportTheme,
                                    onSelectSong = { song ->
                                        loadedSong = song
                                        loadedSongName = song.name
                                        currentTimeMs = 0L
                                        isPlaying = false
                                        closeAllMenus()
                                    },
                                    onSelectInstrument = { selectedInstrument = it },
                                    onSelectMidiDevice = { selectedDevice = it },
                                    onRefreshMidiDevices = { availableDevices = midiDeviceManager.getAvailableDevices() },
                                    onToggleInternalSound = { internalSoundEnabled = it },
                                    onStartMappingMode = { mappingMode = true; mappingStep = 0 },
                                    onSelectTheme = { selectedThemeId = it },
                                    onSelectColorMode = { colorMode = it },
                                    onToggleDynamicColor = { useDynamicColor = it }
                                )
                            }
                        }
                    }

                    // Center Content Workspace & Piano Canvas (Ocupa el 100% de la pantalla)
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Header Control Bar
                        TopHeaderControlBar(
                            loadedSong = loadedSong,
                            currentTimeMsProvider = { currentTimeMs },
                            activeTheme = activeTheme,
                            isSidebarOpen = isSidebarVisible,
                            onToggleSidebar = {
                                if (isSidebarVisible) {
                                    closeAllMenus()
                                } else {
                                    isSidebarVisible = true
                                    activeSidebar = SidebarMode.BIBLIOTECA
                                }
                            }
                        )

                        // Main Content Workspace
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            // Piano View Workspace
                            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                // Piano Roll Cascade Canvas con Overlay de Bucle
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            if (isSidebarVisible) {
                                                closeAllMenus()
                                            } else {
                                                isPlaying = !isPlaying
                                            }
                                        }
                                ) {
                                    PianoRollCanvas(
                                        notes = effectiveSong?.notes.orEmpty(),
                                        currentTimeMsProvider = { currentTimeFractionalMs },
                                        activeKeys = activeKeys,
                                        minPitch = minPitch,
                                        maxPitch = maxPitch,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Overlay de Conteo e Indicación de Modo Bucle
                                    if (loopCountdown != null || isLoopWaitingForMidi) {
                                        val bannerText = when {
                                            loopCountdown != null -> "🔄 Reiniciando bucle en $loopCountdown..."
                                            isLoopWaitingForMidi -> "🎹 Modo Bucle: Toca la primera tecla MIDI para iniciar"
                                            else -> ""
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .padding(top = 12.dp)
                                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                                                .background(colors.primaryContainer.copy(alpha = 0.92f))
                                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = bannerText,
                                                color = colors.onPrimaryContainer,
                                                fontSize = 12.sp,
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Practice Statistics Summary Bar (oculta en modo horizontal ultra compacto para dar espacio a la cascada)
                                if (!isCompactHeight) {
                                    PracticeStatsCard(
                                        correctNotesCount = correctNotesCount,
                                        wrongNotesCount = wrongNotesCount,
                                        currentStreak = currentStreak,
                                        lastEvaluatedPitch = lastEvaluatedPitch,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }

                                // Interactive Piano Keyboard
                                PianoKeyboard(
                                    songActiveKeys = activeKeys,
                                    userActiveKeys = userActiveKeys,
                                    wrongUserKeys = wrongUserKeys,
                                    onKeyAction = { pitch, isPressed ->
                                        if (isPressed) {
                                            isLoopWaitingForMidi = false
                                            userActiveKeys = userActiveKeys + pitch
                                            lastEvaluatedPitch = pitch
                                            midiDeviceManager.playNoteDirect(pitch, 90)
                                            if (activeKeys.containsKey(pitch)) {
                                                correctNotesCount++
                                                currentStreak++
                                            } else {
                                                wrongNotesCount++
                                                currentStreak = 0
                                                wrongUserKeys = wrongUserKeys + pitch
                                            }
                                        } else {
                                            userActiveKeys = userActiveKeys - pitch
                                            wrongUserKeys = wrongUserKeys - pitch
                                            midiDeviceManager.playNoteDirect(pitch, 0)
                                        }
                                    },
                                    minPitch = minPitch,
                                    maxPitch = maxPitch,
                                    noteLabelMode = noteLabelMode,
                                    modifier = Modifier.fillMaxWidth().height(if (isCompactHeight) 95.dp else 130.dp)
                                )
                            }
                        }

                        // Bottom Playback Control Bar
                        PlaybackControlBar(
                            isPlaying = isPlaying,
                            onPlayToggle = {
                                isPlaying = !isPlaying
                                if (isPlaying) {
                                    closeAllMenus() // Cierra todo el sidebar al reproducir
                                }
                            },
                            onStop = {
                                isPlaying = false
                                currentTimeMs = 0L
                                currentTimeFractionalMs = 0f
                                loopCountdown = null
                                isLoopWaitingForMidi = false
                                activeKeys.clear()
                                midiDeviceManager.stopAllNotes()
                            },
                            currentTimeMsProvider = { currentTimeFractionalMs },
                            durationMs = loadedSong?.durationMs ?: 0L,
                            onSeek = { 
                                currentTimeMs = it
                                currentTimeFractionalMs = it.toFloat()
                            },
                            speedMultiplier = speedMultiplier,
                            onSpeedChange = { speedMultiplier = it },
                            baseBpm = loadedSong?.bpm ?: 120.0,
                            transposeSemitones = transposeSemitones,
                            onTransposeChange = { transposeSemitones = it },
                            metronomeEnabled = metronomeEnabled,
                            onMetronomeToggle = { metronomeEnabled = !metronomeEnabled },
                            waitMode = waitMode,
                            onWaitModeToggle = { waitMode = !waitMode },
                            loopEnabled = loopEnabled,
                            onLoopToggle = { loopEnabled = !loopEnabled },
                            handMode = handMode,
                            onCycleHandMode = { handMode = handMode.next() },
                            noteLabelMode = noteLabelMode,
                            onCycleNoteLabelMode = { noteLabelMode = noteLabelMode.next() },
                            loopStartMs = loopStartMs,
                            loopEndMs = loopEndMs,
                            onSetLoopStart = { loopStartMs = currentTimeFractionalMs.toLong() },
                            onSetLoopEnd = { loopEndMs = currentTimeFractionalMs.toLong() },
                            onClearLoopAB = {
                                loopStartMs = null
                                loopEndMs = null
                            },
                            isCompactHeight = isCompactHeight
                        )
                    }
                }

                // Overlay Drawer flotante para pantallas móviles (isCompact == true)
                if (isCompact && isSidebarVisible) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { closeAllMenus() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .then(
                                    if (activeSidebar != null) Modifier.fillMaxWidth(0.92f)
                                    else Modifier.wrapContentWidth()
                                )
                                .background(colors.surface)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { /* Evitar cerrar al hacer clic dentro del panel */ }
                        ) {
                            SidebarNavigation(
                                selectedMode = activeSidebar,
                                onModeSelected = onSidebarModeClick,
                                onShowToast = { toastMessage = it },
                                onShowUpdateModal = { updateModalResult = it }
                            )
                            if (activeSidebar != null) {
                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    SidebarContentPanel(
                                        activeSidebar = activeSidebar,
                                        demoSongs = allSongs,
                                        loadedSong = loadedSong,
                                        selectedInstrument = selectedInstrument,
                                        availableDevices = availableDevices,
                                        selectedDevice = selectedDevice,
                                        internalSoundEnabled = internalSoundEnabled,
                                        installedThemes = installedThemes,
                                        selectedThemeId = selectedThemeId,
                                        colorMode = colorMode,
                                        useDynamicColor = useDynamicColor,
                                        onRequestMidiFile = effectiveRequestMidi,
                                        onRequestThemeFile = onRequestThemeFile,
                                        onRequestExportTheme = onRequestExportTheme,
                                        onSelectSong = { song ->
                                            loadedSong = song
                                            loadedSongName = song.name
                                            currentTimeMs = 0L
                                            isPlaying = false
                                            closeAllMenus()
                                        },
                                        onSelectInstrument = { selectedInstrument = it },
                                        onSelectMidiDevice = { selectedDevice = it },
                                        onRefreshMidiDevices = { availableDevices = midiDeviceManager.getAvailableDevices() },
                                        onToggleInternalSound = { internalSoundEnabled = it },
                                        onStartMappingMode = { mappingMode = true; mappingStep = 0 },
                                        onSelectTheme = { selectedThemeId = it },
                                        onSelectColorMode = { colorMode = it },
                                        onToggleDynamicColor = { useDynamicColor = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Modal Mapping Dialog Overlay
            if (mappingMode) {
                MidiMappingDialog(
                    mappingStep = mappingStep,
                    onCancel = { mappingMode = false },
                    onResetDefaults = {
                        minPitch = 21
                        maxPitch = 108
                        mappingMode = false
                    }
                )
            }

            // Update Modal Dialog Overlay (Ancho 80%)
            if (updateModalResult != null) {
                UpdateModalDialog(
                    updateResult = updateModalResult!!,
                    onDismissRequest = { updateModalResult = null }
                )
            }

            // Toast Flotante Global Centrado en la parte superior
            ElyToast(
                message = toastMessage,
                onDismiss = { toastMessage = null }
            )
        }
    }
}

@Composable
internal fun SidebarContentPanel(
    activeSidebar: SidebarMode?,
    demoSongs: List<Song>,
    loadedSong: Song?,
    selectedInstrument: InstrumentType,
    availableDevices: List<String>,
    selectedDevice: String,
    internalSoundEnabled: Boolean,
    installedThemes: List<ElyThemeDefinition>,
    selectedThemeId: String,
    colorMode: ThemeMode,
    useDynamicColor: Boolean,
    onRequestMidiFile: (() -> Unit)?,
    onRequestThemeFile: (() -> Unit)?,
    onRequestExportTheme: ((String, String) -> Unit)?,
    onSelectSong: (Song) -> Unit,
    onSelectInstrument: (InstrumentType) -> Unit,
    onSelectMidiDevice: (String) -> Unit,
    onRefreshMidiDevices: () -> Unit,
    onToggleInternalSound: (Boolean) -> Unit,
    onStartMappingMode: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onSelectColorMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit
) {
    when (activeSidebar) {
        SidebarMode.BIBLIOTECA -> LibraryPanel(
            songsList = demoSongs,
            selectedSong = loadedSong,
            onSelectSong = onSelectSong,
            onRequestMidiFile = onRequestMidiFile
        )
        SidebarMode.INSTRUMENTOS -> InstrumentSelectionPanel(
            selectedInstrument = selectedInstrument,
            onSelectInstrument = onSelectInstrument
        )
        SidebarMode.CONFIGURACION -> KeyboardConfigPanel(
            availableMidiDevices = availableDevices,
            selectedMidiDevice = selectedDevice,
            onSelectMidiDevice = onSelectMidiDevice,
            onRefreshMidiDevices = onRefreshMidiDevices,
            internalSoundEnabled = internalSoundEnabled,
            onToggleInternalSound = onToggleInternalSound,
            onStartMappingMode = onStartMappingMode
        )
        SidebarMode.TEMAS -> ThemeManagerPanel(
            themes = installedThemes,
            selectedThemeId = selectedThemeId,
            colorMode = colorMode,
            useDynamicColor = useDynamicColor,
            canImport = onRequestThemeFile != null,
            canExport = onRequestExportTheme != null,
            onSelect = onSelectTheme,
            onSelectColorMode = onSelectColorMode,
            onToggleDynamicColor = onToggleDynamicColor,
            onImport = { onRequestThemeFile?.invoke() },
            onExport = { themeDef -> onRequestExportTheme?.invoke(themeDef.id, "") },
            onDelete = { themeDef -> (installedThemes as? MutableList<ElyThemeDefinition>)?.remove(themeDef) }
        )
        null -> {}
    }
}
