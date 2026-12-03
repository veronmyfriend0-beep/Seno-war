package com.example.engine

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Base64
import android.util.Log
import com.example.model.RoomVoicePacket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.sqrt

/**
 * Real-time PUBG-style Voice Chat Audio Engine for SENO Rooms and Live Combat.
 *
 * Uses Android AudioRecord (8 kHz mono 16-bit PCM with hardware AEC & NoiseSuppressor when available)
 * compressed with G.711 Mu-Law (2:1) into compact ~200ms frames, plus an AudioTrack voice-comm
 * stream mixer supporting per-speaker incoming mutes and per-listener outgoing blocks.
 */
class SenoVoiceEngine(
    private val localUid: String,
    private val onLocalVoiceFrame: (speaking: Boolean, audioB64: String, seq: Long) -> Unit,
    private val onCaptureError: ((String) -> Unit)? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var captureJob: Job? = null

    @Volatile
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var speakerMuted: Boolean = false

    @Volatile
    private var micActive: Boolean = false

    private val sequenceCounter = AtomicLong(0L)

    fun nextSequence(): Long = sequenceCounter.incrementAndGet()

    private val trackLock = Any()
    private val lastPlayedSeqByUid = mutableMapOf<String, Long>()

    @SuppressLint("MissingPermission")
    fun startMicrophoneCapture() {
        if (micActive && captureJob?.isActive == true) return
        micActive = true
        captureJob?.cancel()
        captureJob = scope.launch {
            var recorder: AudioRecord? = null
            var aec: AcousticEchoCanceler? = null
            var ns: NoiseSuppressor? = null
            try {
                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) {
                    Log.w("SenoVoiceEngine", "AudioRecord buffer unavailable: $minBuf")
                    micActive = false
                    onCaptureError?.invoke("Microphone hardware unavailable")
                    onLocalVoiceFrame(false, "", nextSequence())
                    return@launch
                }
                val bufferBytes = maxOf(minBuf * 2, FRAME_SAMPLES * 4)
                val source = MediaRecorder.AudioSource.VOICE_COMMUNICATION
                recorder = AudioRecord(
                    source,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    recorder.release()
                    recorder = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bufferBytes
                    )
                }
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    Log.w("SenoVoiceEngine", "AudioRecord failed to initialize")
                    micActive = false
                    onCaptureError?.invoke("Microphone initialization failed")
                    onLocalVoiceFrame(false, "", nextSequence())
                    return@launch
                }

                val sessionId = recorder.audioSessionId
                if (AcousticEchoCanceler.isAvailable()) {
                    runCatching {
                        aec = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
                    }
                }
                if (NoiseSuppressor.isAvailable()) {
                    runCatching {
                        ns = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
                    }
                }

                val pcmChunk = ShortArray(FRAME_SAMPLES)
                val ulawChunk = ByteArray(FRAME_SAMPLES)
                var hangoverFrames = 0
                var wasSpeaking = false

                recorder.startRecording()

                while (isActive && micActive) {
                    var offset = 0
                    while (offset < FRAME_SAMPLES && isActive && micActive) {
                        val read = recorder.read(pcmChunk, offset, FRAME_SAMPLES - offset)
                        if (read <= 0) break
                        offset += read
                    }
                    if (!isActive || !micActive || offset <= 0) break

                    // Compute RMS voice energy for lightweight Voice Activity Detection (VAD)
                    var sumSq = 0.0
                    for (i in 0 until offset) {
                        val s = pcmChunk[i].toDouble()
                        sumSq += s * s
                    }
                    val rms = sqrt(sumSq / offset)
                    if (rms >= VAD_RMS_THRESHOLD) {
                        hangoverFrames = HANGOVER_FRAMES_COUNT
                    } else if (hangoverFrames > 0) {
                        hangoverFrames--
                    }

                    val speakingNow = hangoverFrames > 0
                    if (speakingNow) {
                        for (i in 0 until offset) {
                            ulawChunk[i] = linearToMuLaw(pcmChunk[i])
                        }
                        val b64 = Base64.encodeToString(ulawChunk, 0, offset, Base64.NO_WRAP)
                        wasSpeaking = true
                        onLocalVoiceFrame(true, b64, nextSequence())
                    } else if (wasSpeaking) {
                        wasSpeaking = false
                        onLocalVoiceFrame(false, "", nextSequence())
                    }
                }
            } catch (t: Throwable) {
                Log.w("SenoVoiceEngine", "Voice capture stopped: ${t.message}")
                if (micActive) {
                    micActive = false
                    onCaptureError?.invoke(t.localizedMessage ?: "Voice capture interrupted")
                }
            } finally {
                runCatching { aec?.release() }
                runCatching { ns?.release() }
                runCatching {
                    if (recorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        recorder.stop()
                    }
                }
                runCatching { recorder?.release() }
            }
        }
    }

    fun stopMicrophoneCapture() {
        micActive = false
        captureJob?.cancel()
        captureJob = null
    }

    fun setSpeakerMuted(muted: Boolean) {
        speakerMuted = muted
        if (muted) {
            synchronized(trackLock) {
                runCatching {
                    audioTrack?.pause()
                    audioTrack?.flush()
                }
            }
        } else {
            synchronized(trackLock) {
                runCatching { audioTrack?.play() }
            }
        }
    }

    fun playIncomingPackets(
        packets: List<RoomVoicePacket>,
        mutedSpeakerUids: Set<String>
    ) {
        if (speakerMuted || packets.isEmpty()) return

        val readyFrames = mutableListOf<ShortArray>()
        for (pkt in packets) {
            if (pkt.speakerUid == localUid) continue
            if (pkt.micMuted || !pkt.speaking || pkt.audioB64.isBlank()) continue
            if (pkt.speakerUid in mutedSpeakerUids) continue
            if (localUid in pkt.blockedListenerUids) continue

            val lastSeq = lastPlayedSeqByUid[pkt.speakerUid] ?: -1L
            // Ignore stale/duplicate frames, but accept stream restarts where seq jumps back sharply (> 50)
            if (pkt.seq <= lastSeq && (lastSeq - pkt.seq) <= 50L) continue
            lastPlayedSeqByUid[pkt.speakerUid] = pkt.seq

            val ulaw = runCatching { Base64.decode(pkt.audioB64, Base64.DEFAULT) }.getOrNull() ?: continue
            if (ulaw.isEmpty()) continue
            val pcm = ShortArray(ulaw.size)
            for (i in ulaw.indices) {
                pcm[i] = muLawToLinear(ulaw[i])
            }
            readyFrames += pcm
        }

        if (readyFrames.isEmpty()) return

        val maxLen = readyFrames.maxOf { it.size }
        val mixed = ShortArray(maxLen)
        if (readyFrames.size == 1) {
            readyFrames[0].copyInto(mixed)
        } else {
            for (i in 0 until maxLen) {
                var sum = 0
                for (frame in readyFrames) {
                    if (i < frame.size) sum += frame[i]
                }
                mixed[i] = sum.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        scope.launch {
            if (speakerMuted) return@launch
            synchronized(trackLock) {
                if (speakerMuted) return@launch
                val track = ensureAudioTrack() ?: return@synchronized
                runCatching {
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        track.play()
                    }
                    track.write(mixed, 0, mixed.size, AudioTrack.WRITE_BLOCKING)
                }
            }
        }
    }

    fun resetPlaybackHistory() {
        lastPlayedSeqByUid.clear()
        synchronized(trackLock) {
            runCatching {
                audioTrack?.pause()
                audioTrack?.flush()
            }
        }
    }

    fun release() {
        stopMicrophoneCapture()
        synchronized(trackLock) {
            runCatching {
                audioTrack?.stop()
                audioTrack?.release()
            }
            audioTrack = null
        }
        scope.cancel()
    }

    private fun ensureAudioTrack(): AudioTrack? {
        audioTrack?.let { if (it.state == AudioTrack.STATE_INITIALIZED) return it }
        val minBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBytes <= 0) return null
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBytes * 2, FRAME_SAMPLES * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return null
        if (track.state != AudioTrack.STATE_INITIALIZED) {
            track.release()
            return null
        }
        audioTrack = track
        return track
    }

    companion object {
        const val SAMPLE_RATE = 8000
        const val FRAME_SAMPLES = 1600 // 200ms frame @ 8kHz = 1600 mu-law bytes (~2136 b64 chars)
        private const val VAD_RMS_THRESHOLD = 260.0
        private const val HANGOVER_FRAMES_COUNT = 3 // ~600ms speech tail smoothing
        private const val BIAS = 0x84
        private const val CLIP = 32635

        internal fun linearToMuLaw(sample: Short): Byte {
            var pcm = sample.toInt()
            val sign = if (pcm < 0) {
                pcm = -pcm
                0x80
            } else {
                0x00
            }
            if (pcm > CLIP) pcm = CLIP
            pcm += BIAS

            var exponent = 7
            var mask = 0x4000
            while (exponent > 0 && (pcm and mask) == 0) {
                exponent--
                mask = mask shr 1
            }
            val mantissa = (pcm shr (exponent + 3)) and 0x0F
            val muLawByte = (sign or (exponent shl 4) or mantissa).inv()
            return (muLawByte and 0xFF).toByte()
        }

        internal fun muLawToLinear(muLawByte: Byte): Short {
            val inv = muLawByte.toInt().inv() and 0xFF
            val sign = inv and 0x80
            val exponent = (inv and 0x70) shr 4
            val mantissa = inv and 0x0F
            var sample = ((mantissa shl 3) + BIAS) shl exponent
            sample -= BIAS
            return (if (sign != 0) -sample else sample).toShort()
        }
    }
}
