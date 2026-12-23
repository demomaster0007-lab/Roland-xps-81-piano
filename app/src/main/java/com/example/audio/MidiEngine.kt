package com.example.audio

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiInputPort
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MidiEventRecord(
    val timestampMs: Long,
    val type: Int,      // 0x90 noteOn, 0x80 noteOff, 0xB0 CC, 0xE0 pitchBend
    val data1: Int,
    val data2: Int,
    val channel: Int = 0
)

data class MidiDeviceUi(
    val id: Int,
    val name: String,
    val manufacturer: String,
    val inputPorts: Int,
    val outputPorts: Int,
    val isConnected: Boolean
)

/**
 * Handles real Android MidiManager USB/Bluetooth MIDI I/O, MIDI monitor logging,
 * MIDI Learn CC mapping, and Standard MIDI File (.mid) export/import.
 */
class MidiEngine(
    private val context: Context,
    private val onNoteOn: (note: Int, velocity: Float, channel: Int) -> Unit,
    private val onNoteOff: (note: Int, channel: Int) -> Unit,
    private val onControlChange: (cc: Int, value: Float) -> Unit,
    private val onPitchBend: (normalized: Float) -> Unit
) {
    private val midiSupported = context.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)
    private val midiManager: MidiManager? = if (midiSupported) {
        context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    } else null

    private val handler = Handler(Looper.getMainLooper())
    private var openDevice: MidiDevice? = null
    private var outputPort: MidiOutputPort? = null
    private var inputPort: MidiInputPort? = null
    private var connectedDeviceId: Int? = null

    private val _devices = MutableStateFlow<List<MidiDeviceUi>>(emptyList())
    val devices: StateFlow<List<MidiDeviceUi>> = _devices.asStateFlow()

    private val _status = MutableStateFlow(if (midiSupported) "Ready" else "No MIDI Hardware")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _monitorLog = MutableStateFlow<List<String>>(emptyList())
    val monitorLog: StateFlow<List<String>> = _monitorLog.asStateFlow()

    private val _lastCcReceived = MutableStateFlow<Int?>(null)
    val lastCcReceived: StateFlow<Int?> = _lastCcReceived.asStateFlow()

    @Volatile var midiChannelFilter: Int = -1 // -1 = Omni, 0..15 = specific channel
    @Volatile var midiOutputChannel: Int = 0  // 0..15 = outgoing TX channel

    private val deviceCallback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo) = refreshDevices()
        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            if (device.id == connectedDeviceId) disconnect()
            refreshDevices()
        }
    }

    init {
        midiManager?.registerDeviceCallback(deviceCallback, handler)
        refreshDevices()
    }

    fun refreshDevices() {
        val mgr = midiManager ?: return
        val allInfos = collectUniqueMidiDeviceInfos(mgr)
        val list = allInfos.map { info ->
            val props = info.properties
            MidiDeviceUi(
                id = info.id,
                name = props.getString(MidiDeviceInfo.PROPERTY_NAME) ?: "MIDI Device ${info.id}",
                manufacturer = props.getString(MidiDeviceInfo.PROPERTY_MANUFACTURER) ?: "Unknown",
                inputPorts = info.inputPortCount,
                outputPorts = info.outputPortCount,
                isConnected = info.id == connectedDeviceId
            )
        }
        _devices.value = list
    }

    @Suppress("DEPRECATION")
    private fun collectUniqueMidiDeviceInfos(mgr: MidiManager): List<MidiDeviceInfo> {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val byteStream = mgr.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
            val ump = mgr.getDevicesForTransport(MidiManager.TRANSPORT_UNIVERSAL_MIDI_PACKETS)
            (byteStream + ump).distinctBy { it.id }
        } else {
            mgr.devices.toList()
        }
    }

    fun scanAllMidiDevices(): String {
        val mgr = midiManager ?: return "MIDI service unavailable on this device."
        refreshDevices()
        val infos = collectUniqueMidiDeviceInfos(mgr)
        val usbCount = infos.count { it.type == MidiDeviceInfo.TYPE_USB }
        val bleCount = infos.count { it.type == MidiDeviceInfo.TYPE_BLUETOOTH }
        val virtualCount = infos.count { it.type == MidiDeviceInfo.TYPE_VIRTUAL }
        return if (infos.isEmpty()) {
            "0 USB / 0 BLE MIDI devices detected. Connect a USB-MIDI keyboard or pair a BLE-MIDI device in Android Bluetooth Settings."
        } else {
            "Found ${infos.size} MIDI device(s): $usbCount USB, $bleCount BLE, $virtualCount Virtual."
        }
    }

    fun connect(deviceId: Int) {
        val mgr = midiManager ?: return
        val info = mgr.devices.firstOrNull { it.id == deviceId } ?: return
        disconnect()
        _status.value = "Connecting..."
        mgr.openDevice(info, { device ->
            if (device == null) {
                _status.value = "Failed to open"
                return@openDevice
            }
            openDevice = device
            connectedDeviceId = deviceId
            if (info.outputPortCount > 0) {
                outputPort = device.openOutputPort(0)
                outputPort?.connect(midiReceiver)
            }
            if (info.inputPortCount > 0) {
                inputPort = device.openInputPort(0)
            }
            val name = info.properties.getString(MidiDeviceInfo.PROPERTY_NAME) ?: "MIDI"
            _status.value = "Connected: $name"
            appendLog("CONNECTED → $name")
            refreshDevices()
        }, handler)
    }

    fun disconnect() {
        try {
            outputPort?.disconnect(midiReceiver)
            outputPort?.close()
            inputPort?.close()
            openDevice?.close()
        } catch (_: Exception) {
        }
        outputPort = null
        inputPort = null
        openDevice = null
        connectedDeviceId = null
        if (midiSupported) _status.value = "Ready"
        refreshDevices()
    }

    fun sendNoteOn(note: Int, velocity: Int, channel: Int = midiOutputChannel) {
        val port = inputPort ?: return
        val msg = byteArrayOf(
            (0x90 or (channel and 0x0F)).toByte(),
            (note and 0x7F).toByte(),
            (velocity and 0x7F).toByte()
        )
        try {
            port.send(msg, 0, msg.size)
        } catch (_: Exception) {
        }
    }

    fun sendNoteOff(note: Int, channel: Int = midiOutputChannel) {
        val port = inputPort ?: return
        val msg = byteArrayOf(
            (0x80 or (channel and 0x0F)).toByte(),
            (note and 0x7F).toByte(),
            0
        )
        try {
            port.send(msg, 0, msg.size)
        } catch (_: Exception) {
        }
    }

    fun sendControlChange(cc: Int, value: Int, channel: Int = midiOutputChannel) {
        val port = inputPort ?: return
        val clamped = value.coerceIn(0, 127)
        val msg = byteArrayOf(
            (0xB0 or (channel and 0x0F)).toByte(),
            (cc and 0x7F).toByte(),
            clamped.toByte()
        )
        try {
            port.send(msg, 0, msg.size)
            appendLog("TX CC#$cc CH${(channel and 0x0F) + 1} val=$clamped")
        } catch (_: Exception) {
        }
    }

    fun sendPitchBend(normalized: Float, channel: Int = midiOutputChannel) {
        val port = inputPort ?: return
        val value14 = ((normalized.coerceIn(-1f, 1f) + 1f) * 8191.5f).toInt().coerceIn(0, 16383)
        val lsb = value14 and 0x7F
        val msb = (value14 ushr 7) and 0x7F
        val msg = byteArrayOf(
            (0xE0 or (channel and 0x0F)).toByte(),
            lsb.toByte(),
            msb.toByte()
        )
        try {
            port.send(msg, 0, msg.size)
        } catch (_: Exception) {
        }
    }

    fun release() {
        disconnect()
        midiManager?.unregisterDeviceCallback(deviceCallback)
    }

    private val midiReceiver = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            if (count < 2) return
            val statusByte = msg[offset].toInt() and 0xFF
            val type = statusByte and 0xF0
            val channel = statusByte and 0x0F
            if (midiChannelFilter != -1 && channel != midiChannelFilter) return
            val d1 = msg[offset + 1].toInt() and 0x7F
            val d2 = if (count >= 3) msg[offset + 2].toInt() and 0x7F else 0

            when (type) {
                0x90 -> {
                    if (d2 > 0) {
                        onNoteOn(d1, d2 / 127f, channel)
                        appendLog("NOTE ON  CH${channel + 1} ${MusicTheory.noteName(d1)} v=$d2")
                    } else {
                        onNoteOff(d1, channel)
                        appendLog("NOTE OFF CH${channel + 1} ${MusicTheory.noteName(d1)}")
                    }
                }
                0x80 -> {
                    onNoteOff(d1, channel)
                    appendLog("NOTE OFF CH${channel + 1} ${MusicTheory.noteName(d1)}")
                }
                0xB0 -> {
                    _lastCcReceived.value = d1
                    onControlChange(d1, d2 / 127f)
                    appendLog("CC#$d1 CH${channel + 1} val=$d2")
                }
                0xE0 -> {
                    val bend = ((d2 shl 7) or d1) - 8192
                    onPitchBend((bend / 8192f).coerceIn(-1f, 1f))
                    appendLog("PITCH BEND ${"%.2f".format(bend / 8192f)}")
                }
            }
        }
    }

    private fun appendLog(line: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val current = _monitorLog.value
        _monitorLog.value = (listOf("[$ts] $line") + current).take(30)
    }

    fun exportStandardMidiBytes(events: List<MidiEventRecord>, bpm: Int): ByteArray {
        val tpq = 480
        val trackStream = ByteArrayOutputStream()
        val trackOut = DataOutputStream(trackStream)

        // Tempo meta event
        val safeBpm = bpm.coerceIn(40, 240)
        val usPerQuarter = 60_000_000 / safeBpm
        writeVarLen(trackOut, 0)
        trackOut.writeByte(0xFF)
        trackOut.writeByte(0x51)
        trackOut.writeByte(0x03)
        trackOut.writeByte((usPerQuarter ushr 16) and 0xFF)
        trackOut.writeByte((usPerQuarter ushr 8) and 0xFF)
        trackOut.writeByte(usPerQuarter and 0xFF)

        var lastTick = 0
        for (ev in events.sortedBy { it.timestampMs }) {
            val tick = ((ev.timestampMs * tpq * safeBpm) / 60_000L).toInt().coerceAtLeast(lastTick)
            val delta = tick - lastTick
            lastTick = tick
            writeVarLen(trackOut, delta)
            trackOut.writeByte((ev.type and 0xF0) or (ev.channel and 0x0F))
            trackOut.writeByte(ev.data1 and 0x7F)
            trackOut.writeByte(ev.data2 and 0x7F)
        }
        // End of track
        writeVarLen(trackOut, 0)
        trackOut.writeByte(0xFF)
        trackOut.writeByte(0x2F)
        trackOut.writeByte(0x00)
        val trackBytes = trackStream.toByteArray()

        val smfOut = ByteArrayOutputStream()
        val dos = DataOutputStream(smfOut)
        dos.writeBytes("MThd")
        dos.writeInt(6)
        dos.writeShort(0)
        dos.writeShort(1)
        dos.writeShort(tpq)
        dos.writeBytes("MTrk")
        dos.writeInt(trackBytes.size)
        dos.write(trackBytes)
        return smfOut.toByteArray()
    }

    fun exportStandardMidiFile(events: List<MidiEventRecord>, bpm: Int, outFile: File) {
        val bytes = exportStandardMidiBytes(events, bpm)
        FileOutputStream(outFile).use { fos -> fos.write(bytes) }
    }

    fun parseSimpleMidiFile(bytes: ByteArray): List<MidiEventRecord> {
        val results = mutableListOf<MidiEventRecord>()
        if (bytes.size < 14 || String(bytes, 0, 4) != "MThd") return results
        val tpq = (((bytes[12].toInt() and 0xFF) shl 8) or (bytes[13].toInt() and 0xFF)).coerceAtLeast(96)
        var pos = 14
        while (pos + 8 < bytes.size) {
            val chunkId = String(bytes, pos, 4)
            val len = ((bytes[pos + 4].toInt() and 0xFF) shl 24) or
                ((bytes[pos + 5].toInt() and 0xFF) shl 16) or
                ((bytes[pos + 6].toInt() and 0xFF) shl 8) or
                (bytes[pos + 7].toInt() and 0xFF)
            pos += 8
            if (chunkId == "MTrk") {
                val end = (pos + len).coerceAtMost(bytes.size)
                var tick = 0L
                var runningStatus = 0
                while (pos < end) {
                    val deltaResult = readVarLen(bytes, pos, end)
                    tick += deltaResult.first
                    pos = deltaResult.second
                    if (pos >= end) break
                    var status = bytes[pos].toInt() and 0xFF
                    if (status < 0x80) {
                        status = runningStatus
                    } else {
                        pos++
                        if (status < 0xF0) runningStatus = status
                    }
                    when {
                        status == 0xFF -> {
                            pos++ // meta type
                            val metaLen = readVarLen(bytes, pos, end)
                            pos = (metaLen.second + metaLen.first).coerceAtMost(end)
                        }
                        status == 0xF0 || status == 0xF7 -> {
                            val sxLen = readVarLen(bytes, pos, end)
                            pos = (sxLen.second + sxLen.first).coerceAtMost(end)
                        }
                        else -> {
                            val type = status and 0xF0
                            val ch = status and 0x0F
                            val d1 = if (pos < end) bytes[pos++].toInt() and 0x7F else 0
                            val d2 = if (type != 0xC0 && type != 0xD0 && pos < end) bytes[pos++].toInt() and 0x7F else 0
                            if (type == 0x90 || type == 0x80 || type == 0xB0) {
                                val ms = (tick * 500L) / tpq // ~120 BPM estimate
                                results.add(MidiEventRecord(ms, type, d1, d2, ch))
                            }
                        }
                    }
                }
                break
            } else {
                pos += len
            }
        }
        return results
    }

    private fun writeVarLen(out: DataOutputStream, value: Int) {
        var v = value.coerceAtLeast(0)
        var buffer = v and 0x7F
        while ((v ushr 7) > 0) {
            v = v ushr 7
            buffer = (buffer shl 8) or 0x80 or (v and 0x7F)
        }
        while (true) {
            out.writeByte(buffer and 0xFF)
            if ((buffer and 0x80) != 0) buffer = buffer ushr 8 else break
        }
    }

    private fun readVarLen(data: ByteArray, start: Int, end: Int): Pair<Int, Int> {
        var value = 0
        var idx = start
        while (idx < end) {
            val b = data[idx++].toInt() and 0xFF
            value = (value shl 7) or (b and 0x7F)
            if ((b and 0x80) == 0) break
        }
        return value to idx
    }
}
