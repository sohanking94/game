package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.GameSettings
import com.example.model.WeatherType
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight 100% offline procedural audio engine.
 * Synthesizes ambient breeze/rain/music loop, engine hum, and crisp SFX chimes.
 */
class SoundEngine {
    private val sampleRate = 22050
    @Volatile private var running = false
    private var audioThread: Thread? = null

    @Volatile var settings = GameSettings()
    @Volatile var isPlaying = false
    @Volatile var weather = WeatherType.CLEAR
    @Volatile var inVehicle = false
    @Volatile var vehicleSpeedNorm = 0f
    @Volatile var isMovingOnFoot = false

    fun start() {
        if (running) return
        running = true
        audioThread = Thread {
            runAmbienceLoop()
        }.apply {
            name = "SohanAudioThread"
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        audioThread?.interrupt()
        audioThread = null
    }

    fun playSfx(name: String) {
        val vol = (settings.masterVolume * settings.sfxVolume).coerceIn(0f, 1f)
        if (vol < 0.02f) return
        Thread {
            try {
                when (name) {
                    "cash" -> playToneSequence(floatArrayOf(587f, 784f, 1046f), 0.09f, vol * 0.55f)
                    "chime" -> playToneSequence(floatArrayOf(523f, 659f), 0.08f, vol * 0.45f)
                    "horn" -> playToneSequence(floatArrayOf(340f, 340f), 0.16f, vol * 0.5f, dualFreq = 425f)
                    "jump" -> playSweep(220f, 440f, 0.12f, vol * 0.35f)
                    "splash" -> playNoiseBurst(0.22f, vol * 0.38f)
                    "bump" -> playSweep(140f, 55f, 0.15f, vol * 0.5f)
                    "engine_start" -> playSweep(90f, 210f, 0.25f, vol * 0.4f)
                }
            } catch (_: Throwable) {
                // Audio device unavailable on headless environments
            }
        }.start()
    }

    private fun runAmbienceLoop() {
        var track: AudioTrack? = null
        try {
            val bufSamples = sampleRate / 8
            val minBytes = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val bufferBytes = maxOf(minBytes, bufSamples * 2)
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            track.play()

            val pcm = ShortArray(bufSamples)
            var phaseEngine = 0.0
            var phaseMusic = 0.0
            var noteTimer = 0.0
            var footTimer = 0.0
            val pentatonic = doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25)
            var noteIdx = 0

            while (running) {
                val s = settings
                val master = s.masterVolume.coerceIn(0f, 1f)
                if (!isPlaying || master < 0.01f) {
                    pcm.fill(0)
                    track.write(pcm, 0, pcm.size)
                    Thread.sleep(60)
                    continue
                }
                val isRain = weather == WeatherType.RAIN || weather == WeatherType.STORM
                val ambGain = master * s.ambienceVolume * (if (isRain) 0.14f else 0.03f)
                val musicGain = master * s.musicVolume * 0.045f
                val engGain = if (inVehicle) master * s.engineVolume * 0.09f else 0f
                val engFreq = 58.0 + vehicleSpeedNorm * 115.0

                for (i in pcm.indices) {
                    val dt = 1.0 / sampleRate
                    // Gentle rain / wind noise bed
                    val rainSample = (Random.nextFloat() * 2f - 1f) * ambGain

                    // Soft pentatonic background pad
                    noteTimer += dt
                    if (noteTimer > 1.8) {
                        noteTimer = 0.0
                        noteIdx = (noteIdx + 1) % pentatonic.size
                    }
                    phaseMusic += 2.0 * PI * pentatonic[noteIdx] * dt
                    val musicSample = (sin(phaseMusic) * 0.65 + sin(phaseMusic * 0.5) * 0.35).toFloat() * musicGain

                    // Continuous vehicle engine hum
                    phaseEngine += 2.0 * PI * engFreq * dt
                    val engSample = (sin(phaseEngine) * 0.6 + sin(phaseEngine * 2.0) * 0.4).toFloat() * engGain

                    // Soft footstep pulse when walking
                    var stepSample = 0f
                    if (!inVehicle && isMovingOnFoot) {
                        footTimer += dt
                        if (footTimer > 0.38) footTimer = 0.0
                        if (footTimer < 0.028) {
                            stepSample = (Random.nextFloat() * 2f - 1f) * master * s.sfxVolume * 0.09f
                        }
                    }

                    val mixed = (rainSample + musicSample + engSample + stepSample).coerceIn(-0.95f, 0.95f)
                    pcm[i] = (mixed * 32767f).toInt().toShort()
                }
                track.write(pcm, 0, pcm.size)
            }
        } catch (_: Throwable) {
            // Gracefully ignore audio errors
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun playToneSequence(freqs: FloatArray, durEach: Float, gain: Float, dualFreq: Float = 0f) {
        val countPer = (sampleRate * durEach).toInt()
        val total = countPer * freqs.size
        val pcm = ShortArray(total)
        var phase = 0.0
        var phase2 = 0.0
        for (fIdx in freqs.indices) {
            val f = freqs[fIdx]
            for (i in 0 until countPer) {
                val env = (1f - i.toFloat() / countPer).coerceIn(0f, 1f)
                phase += 2.0 * PI * f / sampleRate
                var s = sin(phase).toFloat()
                if (dualFreq > 0f) {
                    phase2 += 2.0 * PI * dualFreq / sampleRate
                    s = (s + sin(phase2).toFloat()) * 0.5f
                }
                pcm[fIdx * countPer + i] = (s * gain * env * 32767f).toInt().toShort()
            }
        }
        writeStaticPcm(pcm)
    }

    private fun playSweep(fStart: Float, fEnd: Float, dur: Float, gain: Float) {
        val total = (sampleRate * dur).toInt()
        val pcm = ShortArray(total)
        var phase = 0.0
        for (i in 0 until total) {
            val t = i.toFloat() / total
            val f = fStart + (fEnd - fStart) * t
            phase += 2.0 * PI * f / sampleRate
            val env = 1f - t
            pcm[i] = (sin(phase).toFloat() * gain * env * 32767f).toInt().toShort()
        }
        writeStaticPcm(pcm)
    }

    private fun playNoiseBurst(dur: Float, gain: Float) {
        val total = (sampleRate * dur).toInt()
        val pcm = ShortArray(total)
        for (i in 0 until total) {
            val env = 1f - i.toFloat() / total
            pcm[i] = ((Random.nextFloat() * 2f - 1f) * gain * env * 32767f).toInt().toShort()
        }
        writeStaticPcm(pcm)
    }

    private fun writeStaticPcm(pcm: ShortArray) {
        val bytes = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(bytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.play()
        Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
        track.release()
    }
}
