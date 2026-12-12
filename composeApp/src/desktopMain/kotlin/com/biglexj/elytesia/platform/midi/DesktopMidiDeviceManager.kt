package com.biglexj.elytesia.midi

import javax.sound.midi.*
import javax.sound.sampled.*
import kotlin.concurrent.thread

// Sintetizador de Software Polifónico de baja latencia para OpenJDK / JBR respaldado por PolyphonicSynthEngine
class SimpleSoftwareSynth {
    private val SAMPLE_RATE = 44100f
    private val engine = PolyphonicSynthEngine(44_100)
    private val frameCount = 256
    private val stereoShortBuffer = ShortArray(frameCount * 2)
    @Volatile private var line: SourceDataLine? = null
    @Volatile private var running = true
    private var synthThread: Thread? = null
    private var selectedMixerName = "Sistema (Predeterminado)"

    init {
        synthThread = thread(start = true, isDaemon = true, name = "SoftwareSynthThread") {
            // Dormir 100ms para permitir que Compose Desktop complete la instanciación de la ventana AWT sin contención WASAPI
            try { Thread.sleep(100) } catch (_: Exception) {}
            try {
                val format = AudioFormat(SAMPLE_RATE, 16, 2, true, false)
                val info = DataLine.Info(SourceDataLine::class.java, format)
                val l = AudioSystem.getLine(info) as SourceDataLine
                l.open(format, 4096)
                l.start()
                line = l
            } catch (e: Exception) {
                println("Error al iniciar sintetizador de software: ${e.message}")
            }

            val buffer = ByteArray(frameCount * 4)
            while (running) {
                try {
                    generateSamples(buffer)
                    val currentLine = line
                    if (currentLine != null && currentLine.isOpen) {
                        currentLine.write(buffer, 0, buffer.size)
                    } else {
                        Thread.sleep(10)
                    }
                } catch (_: Exception) {
                    try { Thread.sleep(20) } catch (_: Exception) {}
                }
            }
        }
    }

    fun noteOn(pitch: Int, velocity: Int, instrument: InstrumentType) {
        synchronized(engine) {
            engine.noteOn(pitch, velocity, instrument)
        }
    }

    fun noteOff(pitch: Int) {
        synchronized(engine) {
            engine.noteOff(pitch)
        }
    }

    fun setSustain(enabled: Boolean) {
        synchronized(engine) {
            engine.setSustain(enabled)
        }
    }

    fun playClick() {
        synchronized(engine) {
            engine.playClick()
        }
    }

    fun allNotesOff() {
        synchronized(engine) {
            engine.allNotesOff()
        }
    }

    private fun generateSamples(buffer: ByteArray) {
        synchronized(engine) {
            engine.renderStereo(stereoShortBuffer, frameCount)
        }
        // Conversión a PCM de 16 bits en Little Endian (Estéreo real L/R)
        for (i in 0 until frameCount) {
            val l = stereoShortBuffer[i * 2].toInt()
            val r = stereoShortBuffer[i * 2 + 1].toInt()
            val base = i * 4
            buffer[base] = (l and 0xFF).toByte()
            buffer[base + 1] = ((l shr 8) and 0xFF).toByte()
            buffer[base + 2] = (r and 0xFF).toByte()
            buffer[base + 3] = ((r shr 8) and 0xFF).toByte()
        }
    }

    fun close() {
        running = false
        try {
            line?.drain()
            line?.close()
        } catch (e: Exception) {}
    }

    fun selectMixer(mixerName: String) {
        if (mixerName == selectedMixerName && line?.isOpen == true) return
        try {
            val format = AudioFormat(SAMPLE_RATE, 16, 2, true, false)
            val info = DataLine.Info(SourceDataLine::class.java, format)
            
            val newLine = if (mixerName == "Sistema (Predeterminado)") {
                AudioSystem.getLine(info) as SourceDataLine
            } else {
                val mixerInfo = AudioSystem.getMixerInfo().firstOrNull { it.name == mixerName }
                if (mixerInfo != null) {
                    AudioSystem.getMixer(mixerInfo).getLine(info) as SourceDataLine
                } else {
                    AudioSystem.getLine(info) as SourceDataLine
                }
            }
            
            newLine.open(format, 4096)
            newLine.start()
            
            val oldLine = line
            line = newLine
            
            oldLine?.stop()
            oldLine?.close()
            selectedMixerName = mixerName
            println("Salida de audio cambiada a: $mixerName")
        } catch (e: Exception) {
            println("Error al cambiar salida de audio: ${e.message}")
        }
    }
}

class DesktopMidiDeviceManager : MidiDeviceManager {
    private var activeDevice: MidiDevice? = null
    // Dispositivo de salida del teclado físico, usado para alternar Local Control
    private var activeOutputDevice: MidiDevice? = null
    private val softwareSynth = SimpleSoftwareSynth()
    @Volatile private var internalSoundEnabled = true
    private var currentInstrument = InstrumentType.PIANO_ACUSTICO

    override fun getAvailableDevices(): List<String> {
        val infos = MidiSystem.getMidiDeviceInfo()
        val devices = mutableListOf<String>()
        for (info in infos) {
            try {
                val dev = MidiSystem.getMidiDevice(info)
                val name = info.name
                if (name.contains("Sequencer", ignoreCase = true) || 
                    name.contains("Mapper", ignoreCase = true) || 
                    name.contains("Synth", ignoreCase = true)) {
                    continue
                }
                if (dev.maxTransmitters != 0) {
                    devices.add(name)
                }
            } catch (e: Exception) {}
        }
        return devices
    }

    override fun openDevice(
        deviceName: String,
        onNoteOn: (pitch: Int, velocity: Int) -> Unit,
        onNoteOff: (pitch: Int) -> Unit,
        onControlChange: (controller: Int, value: Int, channel: Int) -> Unit
    ) {
        closeDevice()
        
        val infos = MidiSystem.getMidiDeviceInfo()
        val info = infos.firstOrNull { 
            it.name == deviceName && 
            try { MidiSystem.getMidiDevice(it).maxTransmitters != 0 } catch(e: Exception) { false }
        } ?: return
        
        try {
            val dev = MidiSystem.getMidiDevice(info)
            dev.open()
            activeDevice = dev
            
            val transmitter = dev.transmitter
            transmitter.receiver = object : Receiver {
                override fun send(message: MidiMessage, timeStamp: Long) {
                    if (message is ShortMessage) {
                        val pitch = message.data1
                        val velocity = message.data2
                        when (message.command) {
                            ShortMessage.NOTE_ON -> {
                                if (velocity > 0) {
                                    onNoteOn(pitch, velocity)
                                    playNoteDirect(pitch, velocity)
                                } else {
                                    onNoteOff(pitch)
                                    playNoteDirect(pitch, 0)
                                }
                            }
                            ShortMessage.NOTE_OFF -> {
                                onNoteOff(pitch)
                                playNoteDirect(pitch, 0)
                            }
                            ShortMessage.CONTROL_CHANGE -> {
                                onControlChange(message.data1, message.data2, message.channel)
                                playControlChange(message.data1, message.data2)
                            }
                        }
                    }
                }
                override fun close() {}
            }
            println("Teclado MIDI '$deviceName' conectado con éxito.")
        } catch (e: Exception) {
            println("Error al conectar teclado MIDI: ${e.message}")
        }
    }

    override fun closeDevice() {
        activeOutputDevice?.close()
        activeOutputDevice = null
        activeDevice?.close()
        activeDevice = null
    }

    override fun playNoteDirect(pitch: Int, velocity: Int) {
        if (!internalSoundEnabled) return
        if (velocity > 0) {
            softwareSynth.noteOn(pitch, velocity, currentInstrument)
        } else {
            softwareSynth.noteOff(pitch)
        }
    }

    override fun playControlChange(controller: Int, value: Int) {
        if (controller == 64) softwareSynth.setSustain(value >= 64)
    }

    override fun playMetronomeClick() {
        if (internalSoundEnabled) softwareSynth.playClick()
    }

    override fun stopAllNotes() {
        softwareSynth.allNotesOff()
    }

    override fun setInternalSoundEnabled(enabled: Boolean) {
        internalSoundEnabled = enabled
        if (!enabled) softwareSynth.allNotesOff()
    }

    override fun getAudioOutputs(): List<String> {
        val mixers = AudioSystem.getMixerInfo()
        val outputs = mutableListOf<String>()
        outputs.add("Sistema (Predeterminado)")
        for (info in mixers) {
            try {
                val mixer = AudioSystem.getMixer(info)
                val lineInfo = Line.Info(SourceDataLine::class.java)
                if (mixer.isLineSupported(lineInfo) || mixer.sourceLineInfo.isNotEmpty()) {
                    val name = info.name
                    if (!name.contains("Port", ignoreCase = true) && name.isNotBlank()) {
                        outputs.add(name)
                    }
                }
            } catch (e: Exception) {}
        }
        return outputs.distinct()
    }

    override fun selectAudioOutput(name: String) {
        softwareSynth.selectMixer(name)
    }

    override fun selectInstrument(instrument: InstrumentType) {
        currentInstrument = instrument
    }

    override fun getInstrument(): InstrumentType = currentInstrument
}

actual fun getPlatformMidiDeviceManager(): MidiDeviceManager {
    return DesktopMidiDeviceManager()
}
