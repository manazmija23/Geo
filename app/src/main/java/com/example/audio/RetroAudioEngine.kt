package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

object RetroAudioEngine {
    private const val TAG = "RetroAudioEngine"
    private const val SAMPLE_RATE = 11025
    private var isMuted = false
    private val scope = CoroutineScope(Dispatchers.Default)
    private var musicJob: Job? = null
    private var isMusicPlaying = false

    fun toggleMute(): Boolean {
        isMuted = !isMuted
        if (isMuted) {
            stopMusic()
        }
        return isMuted
    }

    fun isMuted() = isMuted

    // Play a procedurally generated square wave tone
    private fun playTone(
        frequency: Double,
        durationMs: Int,
        volume: Float = 0.5f,
        waveType: WaveType = WaveType.SQUARE
    ) {
        if (isMuted) return

        scope.launch {
            try {
                val numSamples = (SAMPLE_RATE * (durationMs / 1000.0)).toInt()
                val buffer = ByteArray(numSamples)
                
                for (i in 0 until numSamples) {
                    val angle = 2.0 * Math.PI * i.toDouble() / (SAMPLE_RATE / frequency)
                    val value = when (waveType) {
                        WaveType.SQUARE -> if (sin(angle) > 0) 120 else -120
                        WaveType.SINE -> (sin(angle) * 120).toInt()
                        WaveType.TRIANGLE -> {
                            val phase = (i % (SAMPLE_RATE / frequency)) / (SAMPLE_RATE / frequency)
                            val tri = if (phase < 0.5) 4.0 * phase - 1.0 else 3.0 - 4.0 * phase
                            (tri * 120).toInt()
                        }
                    }
                    // Apply volume multiplier
                    buffer[i] = (value * volume).toInt().toByte()
                }

                val bufferSize = SAMPLE_RATE
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_8BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.play()
                
                // Keep audio alive for the duration of playback
                delay(durationMs.toLong() + 50)
                audioTrack.stop()
                audioTrack.release()
            } catch (e: Throwable) {
                Log.e(TAG, "Error playing synth tone", e)
            }
        }
    }

    // High quality Retro Sound Effects
    fun playCorrect() {
        scope.launch {
            // Arpeggio up for success
            playTone(523.25, 80, 0.4f, WaveType.SQUARE) // C5
            delay(80)
            playTone(659.25, 80, 0.4f, WaveType.SQUARE) // E5
            delay(80)
            playTone(783.99, 120, 0.5f, WaveType.SQUARE) // G5
        }
    }

    fun playIncorrect() {
        scope.launch {
            // Heavy buzz-down for wrong selection
            playTone(220.0, 150, 0.6f, WaveType.SQUARE) // A3
            delay(120)
            playTone(164.81, 250, 0.6f, WaveType.SQUARE) // E3
        }
    }

    fun playPowerUp() {
        scope.launch {
            // Rapid arcade sweep
            for (freq in listOf(523.25, 587.33, 659.25, 698.46, 783.99, 880.0, 987.77, 1046.5)) {
                playTone(freq, 40, 0.3f, WaveType.TRIANGLE)
                delay(40)
            }
        }
    }

    fun playFreeze() {
        scope.launch {
            // Crystal/ice sound effect (high frequency triangles)
            playTone(1318.51, 100, 0.3f, WaveType.TRIANGLE) // E6
            delay(100)
            playTone(1567.98, 100, 0.3f, WaveType.TRIANGLE) // G6
            delay(100)
            playTone(1975.53, 200, 0.3f, WaveType.TRIANGLE) // B6
        }
    }

    fun playTick() {
        playTone(987.77, 15, 0.2f, WaveType.SINE) // High pitch short tick for ticking count
    }

    fun playGameOver() {
        scope.launch {
            playTone(392.00, 150, 0.5f, WaveType.SQUARE) // G4
            delay(150)
            playTone(349.23, 150, 0.5f, WaveType.SQUARE) // F4
            delay(150)
            playTone(311.13, 200, 0.5f, WaveType.SQUARE) // Eb4
            delay(200)
            playTone(246.94, 400, 0.6f, WaveType.SQUARE) // B3
        }
    }

    // Continuous 8-bit dynamic music soundtrack loop in background
    fun startMusic() {
        if (isMuted || isMusicPlaying) return
        isMusicPlaying = true
        
        musicJob = scope.launch {
            // Standard pentatonic retro gameplay melody
            val mainTheme = listOf(
                Pair(329.63, 200), Pair(392.00, 200), Pair(440.00, 200), Pair(392.00, 200),
                Pair(440.00, 200), Pair(523.25, 200), Pair(440.00, 400),
                Pair(392.00, 200), Pair(329.63, 200), Pair(293.66, 200), Pair(329.63, 200),
                Pair(392.00, 400), Pair(293.66, 400)
            )

            val bassline = listOf(
                Pair(196.00, 300), Pair(196.00, 300), Pair(220.00, 300), Pair(220.00, 300),
                Pair(164.81, 300), Pair(164.81, 300), Pair(146.83, 600)
            )

            var noteIdx = 0
            while (isMusicPlaying) {
                // Alternates melody and a deep rhythmic bassline note to create a fun, retro syncopation
                if (noteIdx % 2 == 0) {
                    val noteVal = mainTheme[noteIdx % mainTheme.size]
                    playTone(noteVal.first, noteVal.second, 0.15f, WaveType.SQUARE)
                    delay(noteVal.second.toLong() + 30)
                } else {
                    val bassVal = bassline[(noteIdx / 2) % bassline.size]
                    playTone(bassVal.first, bassVal.second, 0.2f, WaveType.TRIANGLE)
                    delay(bassVal.second.toLong() + 30)
                }
                noteIdx++
                // Let the thread breathe slightly
                delay(50)
            }
        }
    }

    fun stopMusic() {
        isMusicPlaying = false
        musicJob?.cancel()
        musicJob = null
    }

    enum class WaveType {
        SINE, SQUARE, TRIANGLE
    }
}
