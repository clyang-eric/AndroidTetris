package com.example.tetris.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Self-contained PCM sound synthesizer using Android [AudioTrack].
 * Produces distinct arcade sound effects with zero external audio asset dependencies,
 * including a celebratory victory fanfare for level clear and a descending melody for game over.
 */
class SoundEngine {

    @Volatile
    var isEnabled: Boolean = true

    private val executor: ExecutorService = Executors.newFixedThreadPool(4)
    private val pcmCache = ConcurrentHashMap<String, ShortArray>()

    private enum class Waveform { SINE, SQUARE, TRIANGLE, SAW }

    private data class Note(
        val frequencies: DoubleArray,
        val durationMs: Int,
        val waveform: Waveform = Waveform.TRIANGLE,
        val volume: Double = 0.35,
        val endFrequencyScale: Double = 1.0
    )

    fun playMove() {
        playCached("move") {
            synthesizeSequence(
                listOf(
                    Note(doubleArrayOf(420.0), 26, Waveform.TRIANGLE, volume = 0.16, endFrequencyScale = 1.12)
                )
            )
        }
    }

    fun playRotate() {
        playCached("rotate") {
            synthesizeSequence(
                listOf(
                    Note(doubleArrayOf(520.0), 48, Waveform.TRIANGLE, volume = 0.22, endFrequencyScale = 1.45)
                )
            )
        }
    }

    fun playHold() {
        playCached("hold") {
            synthesizeSequence(
                listOf(
                    Note(doubleArrayOf(440.0), 45, Waveform.SINE, volume = 0.22),
                    Note(doubleArrayOf(659.25), 55, Waveform.SINE, volume = 0.24)
                )
            )
        }
    }

    fun playHardDrop() {
        playCached("hard_drop") {
            synthesizeSequence(
                listOf(
                    Note(doubleArrayOf(190.0), 75, Waveform.SQUARE, volume = 0.26, endFrequencyScale = 0.32)
                )
            )
        }
    }

    fun playLineClear(linesCount: Int) {
        val clamped = linesCount.coerceIn(1, 4)
        playCached("line_clear_$clamped") {
            when (clamped) {
                1 -> synthesizeSequence(
                    listOf(
                        Note(doubleArrayOf(523.25), 70, Waveform.TRIANGLE, 0.28),
                        Note(doubleArrayOf(659.25), 110, Waveform.TRIANGLE, 0.30)
                    )
                )
                2 -> synthesizeSequence(
                    listOf(
                        Note(doubleArrayOf(523.25), 65, Waveform.TRIANGLE, 0.28),
                        Note(doubleArrayOf(659.25), 65, Waveform.TRIANGLE, 0.30),
                        Note(doubleArrayOf(783.99), 130, Waveform.TRIANGLE, 0.32)
                    )
                )
                3 -> synthesizeSequence(
                    listOf(
                        Note(doubleArrayOf(587.33), 65, Waveform.TRIANGLE, 0.28),
                        Note(doubleArrayOf(739.99), 65, Waveform.TRIANGLE, 0.30),
                        Note(doubleArrayOf(880.00), 65, Waveform.TRIANGLE, 0.32),
                        Note(doubleArrayOf(1174.66), 160, Waveform.SINE, 0.34)
                    )
                )
                else -> synthesizeSequence(
                    // 4-line TETRIS sparkle!
                    listOf(
                        Note(doubleArrayOf(523.25), 60, Waveform.SQUARE, 0.22),
                        Note(doubleArrayOf(659.25), 60, Waveform.SQUARE, 0.24),
                        Note(doubleArrayOf(783.99), 60, Waveform.SQUARE, 0.26),
                        Note(doubleArrayOf(1046.50), 75, Waveform.TRIANGLE, 0.30),
                        Note(doubleArrayOf(1046.50, 1318.51, 1567.98), 260, Waveform.TRIANGLE, 0.34)
                    )
                )
            }
        }
    }

    fun playGarbageRise() {
        playCached("garbage_rise") {
            synthesizeSequence(
                listOf(
                    Note(doubleArrayOf(140.0), 110, Waveform.SAW, volume = 0.22, endFrequencyScale = 0.75),
                    Note(doubleArrayOf(110.0), 120, Waveform.SAW, volume = 0.24, endFrequencyScale = 0.70)
                )
            )
        }
    }

    /**
     * Celebratory ascending major fanfare played when a level is cleared (闖關成功音效).
     */
    fun playLevelClear() {
        playCached("level_clear") {
            synthesizeSequence(
                listOf(
                    Note(doubleArrayOf(523.25), 100, Waveform.TRIANGLE, volume = 0.32), // C5
                    Note(doubleArrayOf(659.25), 100, Waveform.TRIANGLE, volume = 0.34), // E5
                    Note(doubleArrayOf(783.99), 100, Waveform.TRIANGLE, volume = 0.36), // G5
                    Note(doubleArrayOf(1046.50), 170, Waveform.TRIANGLE, volume = 0.38), // C6
                    Note(doubleArrayOf(783.99), 90, Waveform.TRIANGLE, volume = 0.32),  // G5
                    Note(
                        frequencies = doubleArrayOf(523.25, 659.25, 783.99, 1046.50),
                        durationMs = 520,
                        waveform = Waveform.TRIANGLE,
                        volume = 0.42
                    )
                ),
                gapMs = 14
            )
        }
    }

    /**
     * Distinct descending dramatic game-over melody played when failing a level (闖關失敗音效).
     */
    fun playGameOver() {
        playCached("game_over") {
            synthesizeSequence(
                listOf(
                    Note(doubleArrayOf(392.00), 180, Waveform.SAW, volume = 0.28), // G4
                    Note(doubleArrayOf(369.99), 180, Waveform.SAW, volume = 0.28), // F#4
                    Note(doubleArrayOf(349.23), 180, Waveform.SAW, volume = 0.28), // F4
                    Note(doubleArrayOf(329.63), 240, Waveform.SAW, volume = 0.30), // E4
                    Note(
                        frequencies = doubleArrayOf(293.66, 146.83),
                        durationMs = 520,
                        waveform = Waveform.SAW,
                        volume = 0.32,
                        endFrequencyScale = 0.65
                    )
                ),
                gapMs = 24
            )
        }
    }

    fun release() {
        executor.shutdownNow()
        pcmCache.clear()
    }

    private fun playCached(key: String, generator: () -> ShortArray) {
        if (!isEnabled) return
        val samples = pcmCache.getOrPut(key, generator)
        if (executor.isShutdown) return

        executor.execute {
            playPcmBlocking(samples)
        }
    }

    private fun playPcmBlocking(samples: ShortArray) {
        if (samples.isEmpty()) return
        var track: AudioTrack? = null
        try {
            val byteLength = samples.size * 2
            val minBuffer = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val bufferSize = maxOf(byteLength, minBuffer)
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                return
            }

            track.write(samples, 0, samples.size)
            track.play()

            val durationMs = (samples.size * 1000L) / SAMPLE_RATE
            Thread.sleep(durationMs + 70L)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (_: Exception) {
            // Ignore audio hardware failures so gameplay is never interrupted
        } finally {
            try {
                track?.stop()
            } catch (_: Exception) {
            }
            try {
                track?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun synthesizeSequence(notes: List<Note>, gapMs: Int = 8): ShortArray {
        val gapSamples = (SAMPLE_RATE * gapMs) / 1000
        val totalSamples = notes.sumOf { (SAMPLE_RATE * it.durationMs) / 1000 } +
            gapSamples * (notes.size - 1).coerceAtLeast(0)
        val output = ShortArray(totalSamples)

        var cursor = 0
        for ((index, note) in notes.withIndex()) {
            val count = (SAMPLE_RATE * note.durationMs) / 1000
            val phases = DoubleArray(note.frequencies.size)
            val attackSamples = (SAMPLE_RATE * 0.008).toInt().coerceAtLeast(1)
            val releaseSamples = (count * 0.35).toInt().coerceAtLeast(1)

            for (i in 0 until count) {
                val t = i.toDouble() / count.coerceAtLeast(1)
                val freqScale = 1.0 + (note.endFrequencyScale - 1.0) * t

                var mixed = 0.0
                for (fIdx in note.frequencies.indices) {
                    val freq = note.frequencies[fIdx] * freqScale
                    phases[fIdx] += (2.0 * PI * freq) / SAMPLE_RATE
                    mixed += sampleWave(note.waveform, phases[fIdx])
                }
                mixed /= note.frequencies.size.coerceAtLeast(1)

                val envelope = when {
                    i < attackSamples -> i.toDouble() / attackSamples
                    i > count - releaseSamples -> ((count - i).toDouble() / releaseSamples).coerceAtLeast(0.0)
                    else -> 1.0
                }

                val sampleVal = (mixed * envelope * note.volume * Short.MAX_VALUE)
                    .roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                output[cursor + i] = sampleVal.toShort()
            }
            cursor += count
            if (index < notes.lastIndex) {
                cursor += gapSamples
            }
        }
        return output
    }

    private fun sampleWave(waveform: Waveform, phase: Double): Double {
        val norm = ((phase % (2.0 * PI)) + 2.0 * PI) % (2.0 * PI) / (2.0 * PI)
        return when (waveform) {
            Waveform.SINE -> sin(phase)
            Waveform.SQUARE -> if (norm < 0.5) 0.85 else -0.85
            Waveform.TRIANGLE -> {
                when {
                    norm < 0.25 -> norm * 4.0
                    norm < 0.75 -> 2.0 - norm * 4.0
                    else -> norm * 4.0 - 4.0
                }
            }
            Waveform.SAW -> (2.0 * norm - 1.0) * 0.85
        }
    }

    companion object {
        private const val SAMPLE_RATE = 44100
    }
}
