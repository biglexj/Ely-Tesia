package com.biglexj.elytesia.midi

import android.content.Context
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiOutputPort
import android.media.midi.MidiManager
import android.media.midi.MidiReceiver
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.util.Log
import kotlin.concurrent.thread

private const val SYNTH_TAG = "ElyTesiaAudio"

private class AndroidSoftwareSynth {
    private val preferredRate: Int = runCatching {
        val native = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
        if (native in 22_050..96_000) native else 44_100
    }.getOrDefault(44_100)

    @Volatile private var running = true
    private var activeSampleRate = preferredRate
    private val audioTrack: AudioTrack? = createAudioTrack()
    private val engine = PolyphonicSynthEngine(activeSampleRate)

    private fun buildTrack(rate: Int, lowLatency: Boolean): AudioTrack? = runCatching {
        val minBuf = AudioTrack.getMinBufferSize(
            rate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) return@runCatching null
        val bufferSize = maxOf(minBuf, 4096)
        val builder = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(rate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
        if (Build.VERSION.SDK_INT >= 26) {
            builder.setPerformanceMode(
                if (lowLatency) AudioTrack.PERFORMANCE_MODE_LOW_LATENCY
                else AudioTrack.PERFORMANCE_MODE_NONE
            )
        }
        val track = builder.build()
        if (track.state != AudioTrack.STATE_INITIALIZED) {
            track.release()
            return@runCatching null
        }
        track.play()
        activeSampleRate = rate
        track
    }.onFailure { e ->
        Log.w(SYNTH_TAG, "AudioTrack stereo init failed (rate=$rate, lowLatency=$lowLatency): ${e.message}")
    }.getOrNull()

    private fun createAudioTrack(): AudioTrack? {
        return buildTrack(preferredRate, lowLatency = true)
            ?: buildTrack(preferredRate, lowLatency = false)
            ?: buildTrack(44_100, lowLatency = false)
            ?: buildTrack(48_000, lowLatency = false)
    }

    init {
        audioTrack?.let { track ->
            thread(isDaemon = true, name = "ElyTesiaAndroidSynth") {
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
                val frameCount = 256
                val buffer = ShortArray(frameCount * 2)
                while (running) {
                    synchronized(engine) {
                        engine.renderStereo(buffer, frameCount)
                    }
                    val written = runCatching {
                        track.write(buffer, 0, buffer.size, AudioTrack.WRITE_BLOCKING)
                    }.getOrDefault(-1)
                    if (written < 0) {
                        runCatching { Thread.sleep(16) }
                    }
                }
                runCatching {
                    track.pause()
                    track.flush()
                    track.release()
                }
            }
        } ?: Log.e(SYNTH_TAG, "No se pudo inicializar AudioTrack en ningún modo.")
    }

    fun noteOn(pitch: Int, velocity: Int, instrument: InstrumentType) = synchronized(engine) {
        engine.noteOn(pitch, velocity, instrument)
    }

    fun noteOff(pitch: Int) = synchronized(engine) {
        engine.noteOff(pitch)
    }

    fun setSustain(enabled: Boolean) = synchronized(engine) {
        engine.setSustain(enabled)
    }

    fun click() = synchronized(engine) {
        engine.playClick()
    }

    fun allOff() = synchronized(engine) {
        engine.allNotesOff()
    }

    fun releaseResources() {
        running = false
        allOff()
    }
}

class AndroidMidiDeviceManager(context: Context) : MidiDeviceManager {
    private val midiManager: MidiManager? = runCatching { context.getSystemService(MidiManager::class.java) }.getOrNull()
    private var openedDevice: MidiDevice? = null
    private var openedPort: MidiOutputPort? = null
    private val synth = AndroidSoftwareSynth()
    @Volatile private var internalSound = true
    @Volatile private var currentInstrument = InstrumentType.PIANO_ACUSTICO

    private data class DevicePort(val label: String, val info: MidiDeviceInfo, val portNumber: Int)

    private fun devicePorts(): List<DevicePort> {
        val manager = midiManager ?: return emptyList()
        val devices = if (Build.VERSION.SDK_INT >= 33) {
            manager.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
        } else {
            @Suppress("DEPRECATION") manager.devices.toSet()
        }
        return devices.flatMap { info ->
            val baseName = info.properties.getString(MidiDeviceInfo.PROPERTY_NAME)
                ?: info.properties.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
                ?: "Dispositivo MIDI ${info.id}"
            info.ports.filter { it.type == MidiDeviceInfo.PortInfo.TYPE_OUTPUT }.map { port ->
                val portName = port.name?.takeIf { it.isNotBlank() }
                DevicePort(if (portName == null) baseName else "$baseName · $portName", info, port.portNumber)
            }
        }
    }

    override fun getAvailableDevices(): List<String> = devicePorts().map { it.label }.distinct()

    override fun openDevice(
        deviceName: String,
        onNoteOn: (pitch: Int, velocity: Int) -> Unit,
        onNoteOff: (pitch: Int) -> Unit,
        onControlChange: (controller: Int, value: Int, channel: Int) -> Unit
    ) {
        closeDevice()
        val manager = midiManager ?: return
        val target = devicePorts().firstOrNull { it.label == deviceName } ?: return
        manager.openDevice(target.info, { device ->
            if (device == null) return@openDevice
            openedDevice = device
            val port = device.openOutputPort(target.portNumber) ?: return@openDevice
            val receiver = AndroidNoteReceiver(
                onNoteOn = { pitch, velocity -> onNoteOn(pitch, velocity); playNoteDirect(pitch, velocity) },
                onNoteOff = { pitch -> onNoteOff(pitch); playNoteDirect(pitch, 0) },
                onControlChange = { controller, value, channel ->
                    onControlChange(controller, value, channel)
                    playControlChange(controller, value)
                }
            )
            port.connect(receiver)
            openedPort = port
        }, Handler(Looper.getMainLooper()))
    }

    override fun closeDevice() {
        runCatching { openedPort?.close() }
        runCatching { openedDevice?.close() }
        openedPort = null
        openedDevice = null
    }

    fun release() {
        closeDevice()
        synth.releaseResources()
    }

    override fun playNoteDirect(pitch: Int, velocity: Int) {
        if (!internalSound) return
        if (velocity > 0) synth.noteOn(pitch, velocity, currentInstrument) else synth.noteOff(pitch)
    }
    override fun playControlChange(controller: Int, value: Int) { if (controller == 64) synth.setSustain(value >= 64) }
    override fun playMetronomeClick() { if (internalSound) synth.click() }
    override fun stopAllNotes() = synth.allOff()
    override fun setInternalSoundEnabled(enabled: Boolean) { internalSound = enabled; if (!enabled) synth.allOff() }
    override fun getAudioOutputs(): List<String> = listOf("Sistema (Android)")
    override fun selectAudioOutput(name: String) = Unit

    override fun selectInstrument(instrument: InstrumentType) {
        currentInstrument = instrument
    }

    override fun getInstrument(): InstrumentType = currentInstrument

    private class AndroidNoteReceiver(
        private val onNoteOn: (Int, Int) -> Unit,
        private val onNoteOff: (Int) -> Unit,
        private val onControlChange: (Int, Int, Int) -> Unit
    ) : MidiReceiver() {
        private var runningStatus = 0
        private var expectedData = 0
        private val data = ArrayList<Int>(2)

        override fun onSend(message: ByteArray, offset: Int, count: Int, timestamp: Long) {
            for (index in offset until offset + count) feed(message[index].toInt() and 0xFF)
        }

        private fun feed(value: Int) {
            if (value >= 0xF8) return // Mensajes realtime intercalables
            if (value >= 0x80) {
                data.clear()
                if (value < 0xF0) {
                    runningStatus = value
                    val command = value and 0xF0
                    expectedData = if (command == 0xC0 || command == 0xD0) 1 else 2
                } else {
                    runningStatus = 0
                    expectedData = 0
                }
                return
            }
            if (runningStatus == 0 || expectedData == 0) return
            data += value
            if (data.size < expectedData) return

            val command = runningStatus and 0xF0
            if (expectedData == 2) {
                val pitch = data[0]
                val velocity = data[1]
                when {
                    command == 0x90 && velocity > 0 -> onNoteOn(pitch, velocity)
                    command == 0x80 || (command == 0x90 && velocity == 0) -> onNoteOff(pitch)
                    command == 0xB0 -> onControlChange(pitch, velocity, runningStatus and 0x0F)
                }
            }
            data.clear()
        }
    }
}

private class UnavailableAndroidMidiDeviceManager : MidiDeviceManager {
    override fun getAvailableDevices() = emptyList<String>()
    override fun openDevice(deviceName: String, onNoteOn: (Int, Int) -> Unit, onNoteOff: (Int) -> Unit, onControlChange: (Int, Int, Int) -> Unit) = Unit
    override fun closeDevice() = Unit
    override fun playNoteDirect(pitch: Int, velocity: Int) = Unit
    override fun playControlChange(controller: Int, value: Int) = Unit
    override fun playMetronomeClick() = Unit
    override fun stopAllNotes() = Unit
    override fun setInternalSoundEnabled(enabled: Boolean) = Unit
    override fun getAudioOutputs() = emptyList<String>()
    override fun selectAudioOutput(name: String) = Unit
    override fun selectInstrument(instrument: InstrumentType) = Unit
    override fun getInstrument(): InstrumentType = InstrumentType.PIANO_ACUSTICO
}

actual fun getPlatformMidiDeviceManager(): MidiDeviceManager = UnavailableAndroidMidiDeviceManager()
