package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Simple, warm, pleasant, clearly audible offline sound effects backed by SoundPool.
 * Uses USAGE_MEDIA + CONTENT_TYPE_SONIFICATION so sounds follow normal media volume
 * on all Android phones even when system "touch sounds" are muted.
 */
object SoundEffects {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var enabled: Boolean = true

    @Volatile
    private var pool: SoundPool? = null

    @Volatile
    private var initialized: Boolean = false

    private val soundIds = ConcurrentHashMap<String, Int>()
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()

    private data class SoftNote(
        val freqHz: Double,
        val startMs: Int,
        val durationMs: Int,
        val volume: Float,
        val decay: Double = 5.0
    )

    // Warm pentatonic marimba / bell palette — clean, gentle, clearly audible, zero harshness
    private val SOUNDS: Map<String, Pair<Int, List<SoftNote>>> = mapOf(
        "tap" to (52 to listOf(
            SoftNote(freqHz = 523.25, startMs = 0, durationMs = 44, volume = 0.68f, decay = 7.5) // soft C5 pop
        )),
        "nav" to (108 to listOf(
            SoftNote(freqHz = 440.0, startMs = 0, durationMs = 52, volume = 0.58f, decay = 6.2), // A4
            SoftNote(freqHz = 587.33, startMs = 30, durationMs = 72, volume = 0.62f, decay = 5.6) // D5
        )),
        "back" to (100 to listOf(
            SoftNote(freqHz = 493.88, startMs = 0, durationMs = 48, volume = 0.55f, decay = 6.2), // B4
            SoftNote(freqHz = 392.0, startMs = 28, durationMs = 66, volume = 0.52f, decay = 6.0) // G4
        )),
        "toggle_on" to (102 to listOf(
            SoftNote(freqHz = 523.25, startMs = 0, durationMs = 42, volume = 0.58f, decay = 6.5), // C5
            SoftNote(freqHz = 659.25, startMs = 24, durationMs = 68, volume = 0.62f, decay = 5.6) // E5
        )),
        "toggle_off" to (102 to listOf(
            SoftNote(freqHz = 587.33, startMs = 0, durationMs = 42, volume = 0.54f, decay = 6.5), // D5
            SoftNote(freqHz = 440.0, startMs = 24, durationMs = 68, volume = 0.50f, decay = 6.0) // A4
        )),
        "info" to (105 to listOf(
            SoftNote(freqHz = 659.25, startMs = 0, durationMs = 92, volume = 0.56f, decay = 5.8) // E5
        )),
        "hint" to (195 to listOf(
            SoftNote(freqHz = 523.25, startMs = 0, durationMs = 120, volume = 0.62f, decay = 4.6), // C5
            SoftNote(freqHz = 659.25, startMs = 65, durationMs = 125, volume = 0.64f, decay = 4.5) // E5
        )),
        "skip" to (108 to listOf(
            SoftNote(freqHz = 392.0, startMs = 0, durationMs = 48, volume = 0.54f, decay = 6.0), // G4
            SoftNote(freqHz = 493.88, startMs = 30, durationMs = 64, volume = 0.52f, decay = 5.6) // B4
        )),
        "submit" to (175 to listOf(
            SoftNote(freqHz = 523.25, startMs = 0, durationMs = 76, volume = 0.66f, decay = 5.2), // C5
            SoftNote(freqHz = 783.99, startMs = 52, durationMs = 112, volume = 0.70f, decay = 4.6) // G5
        )),
        "hold_done" to (135 to listOf(
            SoftNote(freqHz = 659.25, startMs = 0, durationMs = 120, volume = 0.72f, decay = 4.4) // E5
        )),
        "correct" to (360 to listOf(
            SoftNote(freqHz = 523.25, startMs = 0, durationMs = 210, volume = 0.68f, decay = 3.8), // C5
            SoftNote(freqHz = 659.25, startMs = 65, durationMs = 210, volume = 0.68f, decay = 3.8), // E5
            SoftNote(freqHz = 783.99, startMs = 130, durationMs = 225, volume = 0.74f, decay = 3.4) // G5
        )),
        "wrong" to (285 to listOf(
            SoftNote(freqHz = 329.63, startMs = 0, durationMs = 145, volume = 0.64f, decay = 4.0), // E4
            SoftNote(freqHz = 261.63, startMs = 105, durationMs = 175, volume = 0.66f, decay = 3.6) // C4
        )),
        "fanfare" to (560 to listOf(
            SoftNote(freqHz = 523.25, startMs = 0, durationMs = 220, volume = 0.65f, decay = 3.6), // C5
            SoftNote(freqHz = 659.25, startMs = 80, durationMs = 220, volume = 0.66f, decay = 3.6), // E5
            SoftNote(freqHz = 783.99, startMs = 160, durationMs = 240, volume = 0.70f, decay = 3.4), // G5
            SoftNote(freqHz = 1046.5, startMs = 250, durationMs = 300, volume = 0.68f, decay = 3.2) // C6
        ))
    )

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                val sp = SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .build()
                sp.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) loadedIds.add(sampleId)
                }
                val dir = File(appContext.cacheDir, "sfx_v3").apply { mkdirs() }
                for ((key, spec) in SOUNDS) {
                    val file = File(dir, "$key.wav")
                    if (!file.exists() || file.length() < 64L) {
                        writeWavFile(file, spec.first, spec.second)
                    }
                    val id = sp.load(file.absolutePath, 1)
                    if (id != 0) soundIds[key] = id
                }
                pool = sp
            }
        }
    }

    fun playTap() = play("tap", 0.85f)
    fun playNav() = play("nav", 0.88f)
    fun playBack() = play("back", 0.82f)
    fun playToggle(on: Boolean) = play(if (on) "toggle_on" else "toggle_off", 0.88f)
    fun playInfo() = play("info", 0.80f)
    fun playHint() = play("hint", 0.92f)
    fun playSkip() = play("skip", 0.85f)
    fun playSubmit() = play("submit", 0.95f)
    fun playHoldComplete() = play("hold_done", 0.95f)
    fun playCorrect() = play("correct", 1.0f)
    fun playWrong() = play("wrong", 0.95f)
    fun playFanfare() = play("fanfare", 1.0f)

    private fun play(key: String, volume: Float) {
        if (!enabled) return
        val sp = pool ?: return
        val id = soundIds[key] ?: return
        if (id !in loadedIds) return
        runCatching { sp.play(id, volume, volume, 1, 0, 1.0f) }
    }

    private fun writeWavFile(file: File, totalDurationMs: Int, notes: List<SoftNote>) {
        val totalSamples = ((SAMPLE_RATE * totalDurationMs) / 1000).coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val startIdx = (SAMPLE_RATE * note.startMs) / 1000
            val count = ((SAMPLE_RATE * note.durationMs) / 1000).coerceAtLeast(1)
            val endIdx = (startIdx + count).coerceAtMost(totalSamples)
            val attackSamples = (SAMPLE_RATE * 0.006).toInt().coerceAtLeast(1)
            val releaseSamples = (SAMPLE_RATE * 0.016).toInt().coerceAtLeast(1)
            for (i in startIdx until endIdx) {
                val local = i - startIdx
                val t = local.toDouble() / count
                val attack = if (local < attackSamples) {
                    0.5 * (1.0 - cos(PI * local / attackSamples))
                } else 1.0
                val rem = endIdx - 1 - i
                val release = if (rem < releaseSamples) {
                    0.5 * (1.0 - cos(PI * rem / releaseSamples))
                } else 1.0
                val decayEnv = exp(-note.decay * t)
                val phase = 2.0 * PI * note.freqHz * local / SAMPLE_RATE
                val wave = sin(phase) + 0.08 * sin(phase * 2.0) * exp(-2.0 * t)
                mix[i] += wave * attack * release * decayEnv * note.volume
            }
        }

        val dataSize = totalSamples * 2
        val header = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1)
        header.putShort(1)
        header.putInt(SAMPLE_RATE)
        header.putInt(SAMPLE_RATE * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)

        for (s in mix) {
            val clamped = (s.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
            header.putShort(clamped)
        }

        FileOutputStream(file).use { out ->
            out.write(header.array())
        }
    }
}
