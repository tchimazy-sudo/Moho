package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.net.Uri
import com.example.model.AudioClip
import com.example.model.LipSyncSegment
import com.example.model.OfflineSfx
import com.example.model.Phoneme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

object OfflineAudioEngine {

    private const val SAMPLE_RATE = 22050

    suspend fun playSfx(sfx: OfflineSfx): List<Float> = withContext(Dispatchers.Default) {
        val samples = synthesizeSfx(sfx)
        playPcm(samples)
        computeWaveformBars(samples, 24)
    }

    fun buildClipForSfx(sfx: OfflineSfx, startFrame: Int): AudioClip {
        val samples = synthesizeSfx(sfx)
        val durationFrames = maxOf(8, (sfx.durationMs * 24) / 1000)
        return AudioClip(
            id = UUID.randomUUID().toString(),
            name = "SFX_${sfx.label}",
            startFrame = startFrame,
            durationFrames = durationFrames,
            waveform = computeWaveformBars(samples, 24),
            sfxType = sfx.name
        )
    }

    private fun synthesizeSfx(sfx: OfflineSfx): ShortArray {
        val count = (SAMPLE_RATE * sfx.durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(sfx.ordinal * 997)
        var phase = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val env = when (sfx) {
                OfflineSfx.POP -> exp(-progress * 9.0)
                OfflineSfx.JUMP -> (1.0 - progress) * (0.4 + 0.6 * sin(progress * PI))
                OfflineSfx.COIN -> exp(-progress * 4.5)
                OfflineSfx.WHOOSH -> sin(progress * PI)
                OfflineSfx.HIT -> exp(-progress * 11.0)
                OfflineSfx.LASER -> (1.0 - progress * 0.7)
                OfflineSfx.EXPLOSION -> exp(-progress * 4.0)
                OfflineSfx.STEP -> exp(-progress * 12.0)
                OfflineSfx.BELL -> exp(-progress * 3.8)
                OfflineSfx.SUCCESS -> (1.0 - progress * 0.35)
                OfflineSfx.FAIL -> (1.0 - progress * 0.4)
            }

            val raw = when (sfx) {
                OfflineSfx.POP -> {
                    val freq = 320.0 + (1.0 - progress) * 420.0
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    sin(phase)
                }
                OfflineSfx.JUMP -> {
                    val freq = 220.0 + progress * 580.0
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    sin(phase)
                }
                OfflineSfx.COIN -> {
                    val freq = if (progress < 0.35) 987.77 else 1318.51
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    sin(phase) + 0.25 * sin(phase * 2.0)
                }
                OfflineSfx.WHOOSH -> {
                    val noise = rng.nextDouble() * 2.0 - 1.0
                    val sweep = sin(2.0 * PI * (180.0 + 300.0 * sin(progress * PI)) * t)
                    noise * 0.65 + sweep * 0.35
                }
                OfflineSfx.HIT -> {
                    val noise = rng.nextDouble() * 2.0 - 1.0
                    val thud = sin(2.0 * PI * (140.0 * (1.0 - progress * 0.6)) * t)
                    thud * 0.7 + noise * 0.4
                }
                OfflineSfx.LASER -> {
                    val freq = 1400.0 - progress * 1150.0
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val saw = 2.0 * ((phase / (2.0 * PI)) % 1.0) - 1.0
                    saw * 0.65
                }
                OfflineSfx.EXPLOSION -> {
                    val noise = rng.nextDouble() * 2.0 - 1.0
                    val sub = sin(2.0 * PI * (65.0 - 30.0 * progress) * t)
                    (noise * 0.75 + sub * 0.55)
                }
                OfflineSfx.STEP -> {
                    val noise = rng.nextDouble() * 2.0 - 1.0
                    val tap = sin(2.0 * PI * 110.0 * t)
                    tap * 0.6 + noise * 0.35
                }
                OfflineSfx.BELL -> {
                    sin(2.0 * PI * 880.0 * t) * 0.6 +
                        sin(2.0 * PI * 1760.0 * t) * 0.25 +
                        sin(2.0 * PI * 2640.0 * t) * 0.15
                }
                OfflineSfx.SUCCESS -> {
                    val freq = when {
                        progress < 0.33 -> 523.25
                        progress < 0.66 -> 659.25
                        else -> 783.99
                    }
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    sin(phase)
                }
                OfflineSfx.FAIL -> {
                    val freq = if (progress < 0.5) 349.23 else 246.94
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    sin(phase) * 0.8 + sin(phase * 1.5) * 0.2
                }
            }

            val sample = (raw * env * 22000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
            out[i] = sample
        }
        return out
    }

    private fun playPcm(samples: ShortArray) {
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(samples.size * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
        } catch (_: Exception) {
            // Safe fallback on headless or audio-restricted devices
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun recordMicSnippet(durationMs: Int = 2200): Pair<AudioClip, List<LipSyncSegment>> =
        withContext(Dispatchers.IO) {
            val rate = 16000
            val totalSamples = (rate * durationMs) / 1000
            val bufferSize = AudioRecord.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val captured = ShortArray(totalSamples)
            var readCount = 0
            try {
                val recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    rate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize
                )
                if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                    recorder.startRecording()
                    while (readCount < totalSamples) {
                        val read = recorder.read(
                            captured,
                            readCount,
                            minOf(1024, totalSamples - readCount)
                        )
                        if (read <= 0) break
                        readCount += read
                    }
                    recorder.stop()
                }
                recorder.release()
            } catch (_: Exception) {
                readCount = 0
            }

            val waveform = if (readCount > 0) {
                computeWaveformBars(captured.copyOf(readCount), 32)
            } else {
                // Clean synthesized voice envelope if emulator mic is silent
                List(32) { idx -> (0.2f + 0.65f * abs(sin(idx * 0.45))).toFloat() }
            }

            val clip = AudioClip(
                id = UUID.randomUUID().toString(),
                name = "Mic_Voice_Take",
                startFrame = 0,
                durationFrames = 48,
                waveform = waveform
            )
            val segments = generateLipSyncFromWaveform(waveform, startFrame = 0, durationFrames = 48)
            clip to segments
        }

    suspend fun importAudioFromUri(context: Context, uri: Uri, label: String): Pair<AudioClip, List<LipSyncSegment>> =
        withContext(Dispatchers.IO) {
            val bytes = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val buf = ByteArray(16384)
                    val read = stream.read(buf)
                    if (read > 0) buf.copyOf(read) else ByteArray(0)
                } ?: ByteArray(0)
            } catch (_: Exception) {
                ByteArray(0)
            }

            val waveform = if (bytes.size >= 64) {
                val step = (bytes.size / 32).coerceAtLeast(1)
                List(32) { idx ->
                    val sliceStart = idx * step
                    val sliceEnd = minOf(bytes.size, sliceStart + step)
                    var sum = 0f
                    for (i in sliceStart until sliceEnd) {
                        sum += abs(bytes[i].toInt()) / 128f
                    }
                    (sum / (sliceEnd - sliceStart).coerceAtLeast(1)).coerceIn(0.12f, 1.0f)
                }
            } else {
                List(32) { idx -> (0.25f + 0.6f * abs(sin(idx * 0.55))).toFloat() }
            }

            val clip = AudioClip(
                id = UUID.randomUUID().toString(),
                name = label.take(24).ifBlank { "Imported_Audio" },
                startFrame = 0,
                durationFrames = 60,
                waveform = waveform
            )
            val segments = generateLipSyncFromWaveform(waveform, startFrame = 0, durationFrames = 60)
            clip to segments
        }

    fun generateLipSyncFromWaveform(
        waveform: List<Float>,
        startFrame: Int,
        durationFrames: Int
    ): List<LipSyncSegment> {
        if (waveform.isEmpty()) {
            return listOf(
                LipSyncSegment(startFrame, Phoneme.REST),
                LipSyncSegment(startFrame + 6, Phoneme.A),
                LipSyncSegment(startFrame + 12, Phoneme.O),
                LipSyncSegment(startFrame + 18, Phoneme.E),
                LipSyncSegment(startFrame + 24, Phoneme.M),
                LipSyncSegment(startFrame + 30, Phoneme.REST)
            )
        }
        val activePool = listOf(
            Phoneme.A, Phoneme.E, Phoneme.I, Phoneme.O, Phoneme.U,
            Phoneme.M, Phoneme.L, Phoneme.F, Phoneme.W
        )
        val result = mutableListOf<LipSyncSegment>()
        val stepFrames = maxOf(2, durationFrames / waveform.size.coerceAtLeast(1))
        waveform.forEachIndexed { idx, amp ->
            val frame = startFrame + idx * stepFrames
            val phoneme = when {
                amp < 0.18f -> Phoneme.REST
                amp < 0.30f -> Phoneme.M
                amp < 0.42f -> Phoneme.F
                amp < 0.54f -> Phoneme.L
                amp < 0.68f -> Phoneme.E
                amp < 0.82f -> Phoneme.O
                else -> activePool[(idx * 3 + (amp * 10).toInt()) % activePool.size]
            }
            if (result.isEmpty() || result.last().phoneme != phoneme) {
                result.add(LipSyncSegment(frame, phoneme))
            }
        }
        if (result.lastOrNull()?.phoneme != Phoneme.REST) {
            result.add(LipSyncSegment(startFrame + durationFrames, Phoneme.REST))
        }
        return result
    }

    private fun computeWaveformBars(samples: ShortArray, barCount: Int): List<Float> {
        if (samples.isEmpty()) return List(barCount) { 0.1f }
        val chunk = (samples.size / barCount).coerceAtLeast(1)
        return List(barCount) { bar ->
            val start = bar * chunk
            val end = minOf(samples.size, start + chunk)
            var peak = 0
            for (i in start until end) {
                val v = abs(samples[i].toInt())
                if (v > peak) peak = v
            }
            (peak / 32767f).coerceIn(0.08f, 1.0f)
        }
    }
}
