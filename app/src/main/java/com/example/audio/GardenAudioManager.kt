package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class SoundEffect {
    BUTTON_CLICK,
    PLANT_PLACE,
    SHOVEL_DIG,
    ORB_COLLECT,
    PEA_SHOOT,
    FROST_SHOOT,
    BOOM_EXPLODE,
    LASER_FIRE,
    MONSTER_HIT,
    ARMOR_CLANG,
    MONSTER_DEFEAT,
    BOSS_ABILITY,
    WAVE_HORN,
    VICTORY_FANFARE,
    DEFEAT_MELODY,
    COIN_REWARD,
    UPGRADE_CHIME
}

enum class MusicTrack {
    MENU_GARDEN,
    BATTLE_DAY,
    BATTLE_BOSS
}

interface SoundEngine {
    fun playSfx(effect: SoundEffect)
    fun setMusicTrack(track: MusicTrack)
    fun updateSettings(musicVolume: Float, sfxVolume: Float, musicMuted: Boolean, sfxMuted: Boolean)
    fun pauseAudio()
    fun resumeAudio()
    fun release()
}

object NoOpSoundEngine : SoundEngine {
    override fun playSfx(effect: SoundEffect) = Unit
    override fun setMusicTrack(track: MusicTrack) = Unit
    override fun updateSettings(musicVolume: Float, sfxVolume: Float, musicMuted: Boolean, sfxMuted: Boolean) = Unit
    override fun pauseAudio() = Unit
    override fun resumeAudio() = Unit
    override fun release() = Unit
}

/**
 * Lush 44.1kHz polyphonic PCM synthesizer creating a warm storybook garden soundtrack
 * (velvet chord pads + harp arpeggios + lyrical kalimba/celesta lead + gentle echo reverb)
 * plus pleasant, harmonic sound effects.
 */
class GardenAudioManager : SoundEngine {
    private val sampleRate = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile private var musicVolume: Float = 0.65f
    @Volatile private var sfxVolume: Float = 0.85f
    @Volatile private var musicMuted: Boolean = false
    @Volatile private var sfxMuted: Boolean = false
    @Volatile private var isAppPaused: Boolean = false
    @Volatile private var currentTrack: MusicTrack = MusicTrack.MENU_GARDEN

    private var bgmJob: Job? = null
    private val sfxCache = mutableMapOf<SoundEffect, ShortArray>()
    private val lastSfxTimestamps = mutableMapOf<SoundEffect, Long>()

    init {
        prebakeAllSfx()
        startMusicLoop()
    }

    override fun updateSettings(
        musicVolume: Float,
        sfxVolume: Float,
        musicMuted: Boolean,
        sfxMuted: Boolean
    ) {
        this.musicVolume = musicVolume.coerceIn(0f, 1f)
        this.sfxVolume = sfxVolume.coerceIn(0f, 1f)
        this.musicMuted = musicMuted
        this.sfxMuted = sfxMuted
    }

    override fun setMusicTrack(track: MusicTrack) {
        currentTrack = track
    }

    override fun pauseAudio() {
        isAppPaused = true
    }

    override fun resumeAudio() {
        isAppPaused = false
    }

    override fun playSfx(effect: SoundEffect) {
        if (isAppPaused || sfxMuted || sfxVolume <= 0.01f) return
        val now = System.currentTimeMillis()
        val minGapMs = when (effect) {
            SoundEffect.PEA_SHOOT, SoundEffect.FROST_SHOOT, SoundEffect.MONSTER_HIT -> 80L
            else -> 40L
        }
        synchronized(lastSfxTimestamps) {
            val prev = lastSfxTimestamps[effect] ?: 0L
            if (now - prev < minGapMs) return
            lastSfxTimestamps[effect] = now
        }

        val samples = sfxCache[effect] ?: return
        val vol = sfxVolume
        scope.launch {
            playPcmOneShot(samples, vol)
        }
    }

    override fun release() {
        bgmJob?.cancel()
        scope.cancel()
    }

    private data class TrackScore(
        val stepSec: Float,
        val chords: Array<FloatArray>,   // 4 bars, each a warm 3-note triad (Hz)
        val bassNotes: FloatArray,       // 4 bars root bass (Hz)
        val melody: FloatArray,          // 32 steps (0f = gentle rest)
        val hasSoftPulse: Boolean,
        val brightness: Float
    )

    private fun scoreForTrack(track: MusicTrack): TrackScore = when (track) {
        // Cozy sunlit waltz-feel garden serenity (C maj7 -> A min7 -> F maj7 -> G6)
        MusicTrack.MENU_GARDEN -> TrackScore(
            stepSec = 0.28f,
            chords = arrayOf(
                floatArrayOf(261.63f, 329.63f, 392.00f), // C major
                floatArrayOf(220.00f, 261.63f, 329.63f), // A minor
                floatArrayOf(174.61f, 220.00f, 261.63f), // F major
                floatArrayOf(196.00f, 246.94f, 293.66f)  // G major
            ),
            bassNotes = floatArrayOf(130.81f, 110.00f, 87.31f, 98.00f),
            melody = floatArrayOf(
                523.25f, 0f, 659.25f, 783.99f, 987.77f, 0f, 783.99f, 659.25f,
                523.25f, 0f, 587.33f, 659.25f, 880.00f, 0f, 659.25f, 523.25f,
                698.46f, 0f, 659.25f, 587.33f, 523.25f, 0f, 659.25f, 587.33f,
                587.33f, 0f, 659.25f, 783.99f, 659.25f, 0f, 587.33f, 0f
            ),
            hasSoftPulse = false,
            brightness = 0.85f
        )

        // Uplifting whimsical adventure bounce (G -> Em -> C -> D)
        MusicTrack.BATTLE_DAY -> TrackScore(
            stepSec = 0.225f,
            chords = arrayOf(
                floatArrayOf(196.00f, 246.94f, 293.66f), // G
                floatArrayOf(164.81f, 196.00f, 246.94f), // Em
                floatArrayOf(261.63f, 329.63f, 392.00f), // C
                floatArrayOf(293.66f, 369.99f, 440.00f)  // D
            ),
            bassNotes = floatArrayOf(98.00f, 82.41f, 130.81f, 146.83f),
            melody = floatArrayOf(
                392.00f, 493.88f, 587.33f, 0f, 783.99f, 659.25f, 587.33f, 493.88f,
                659.25f, 0f, 587.33f, 493.88f, 392.00f, 493.88f, 587.33f, 0f,
                523.25f, 659.25f, 783.99f, 0f, 880.00f, 783.99f, 659.25f, 523.25f,
                587.33f, 659.25f, 739.99f, 880.00f, 783.99f, 0f, 587.33f, 0f
            ),
            hasSoftPulse = true,
            brightness = 1.0f
        )

        // Enchanted dramatic twilight orchestral groove (Dm -> Bb -> Gm -> A)
        MusicTrack.BATTLE_BOSS -> TrackScore(
            stepSec = 0.185f,
            chords = arrayOf(
                floatArrayOf(146.83f, 174.61f, 220.00f), // Dm
                floatArrayOf(116.54f, 146.83f, 174.61f), // Bb
                floatArrayOf(196.00f, 233.08f, 293.66f), // Gm
                floatArrayOf(220.00f, 277.18f, 329.63f)  // A
            ),
            bassNotes = floatArrayOf(73.42f, 58.27f, 98.00f, 110.00f),
            melody = floatArrayOf(
                587.33f, 0f, 659.25f, 698.46f, 880.00f, 0f, 698.46f, 659.25f,
                587.33f, 466.16f, 587.33f, 0f, 698.46f, 659.25f, 587.33f, 0f,
                392.00f, 466.16f, 587.33f, 698.46f, 783.99f, 0f, 698.46f, 587.33f,
                659.25f, 554.37f, 440.00f, 554.37f, 659.25f, 0f, 554.37f, 0f
            ),
            hasSoftPulse = true,
            brightness = 1.15f
        )
    }

    private fun startMusicLoop() {
        bgmJob?.cancel()
        bgmJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(8192)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }

            // Warm ~190ms circular delay buffer for dreamy acoustic reverb feel
            val delayLen = (sampleRate * 0.19f).toInt()
            val delayBuf = FloatArray(delayLen)
            var delayIdx = 0

            // Continuous phase accumulators so chords & pads never click between steps!
            var padPhase0 = 0.0
            var padPhase1 = 0.0
            var padPhase2 = 0.0
            var padDetunePhase = 0.0
            var globalTime = 0.0

            try {
                track.play()
                var stepIndex = 0
                val twoPi = 2.0 * PI

                while (isActive) {
                    if (isAppPaused || musicMuted || musicVolume <= 0.01f) {
                        delay(150)
                        continue
                    }

                    val score = scoreForTrack(currentTrack)
                    val stepInCycle = stepIndex % 32
                    val barIndex = (stepInCycle / 8) % score.chords.size
                    val stepInBar = stepInCycle % 8
                    val chord = score.chords[barIndex]
                    val bassHz = score.bassNotes[barIndex]
                    val leadHz = score.melody[stepInCycle]
                    // Sparkling harp arpeggio cycling chord tones + octave
                    val arpHz = when (stepInBar % 4) {
                        0 -> chord[0] * 2f
                        1 -> chord[1] * 2f
                        2 -> chord[2] * 2f
                        else -> chord[1] * 2f
                    }

                    val numSamples = (sampleRate * score.stepSec).toInt()
                    val buffer = ShortArray(numSamples)
                    val masterGain = musicVolume * 0.24f

                    for (i in 0 until numSamples) {
                        val t = i.toFloat() / sampleRate
                        globalTime += 1.0 / sampleRate

                        // 1. Velvet warm string/pad triad (continuous phase = zero clicks!)
                        padPhase0 += twoPi * chord[0] / sampleRate
                        padPhase1 += twoPi * chord[1] / sampleRate
                        padPhase2 += twoPi * chord[2] / sampleRate
                        padDetunePhase += twoPi * (chord[1] * 1.003) / sampleRate
                        if (padPhase0 > twoPi) padPhase0 -= twoPi
                        if (padPhase1 > twoPi) padPhase1 -= twoPi
                        if (padPhase2 > twoPi) padPhase2 -= twoPi
                        if (padDetunePhase > twoPi) padDetunePhase -= twoPi

                        val breathLfo = 0.85 + 0.15 * sin(twoPi * 0.35 * globalTime)
                        val pad = (sin(padPhase0) + sin(padPhase1) + sin(padPhase2) + 0.5 * sin(padDetunePhase)) *
                            0.11 * breathLfo

                        // 2. Lyrical kalimba / celesta lead melody with soft bell shimmer
                        val lead = if (leadHz > 1f) {
                            val attack = (t / 0.014f).coerceAtMost(1f)
                            val decay = exp(-t * 5.2f)
                            val vib = 1.0 + 0.0025 * sin(twoPi * 5.2 * t)
                            val fundamental = sin(twoPi * leadHz * vib * t)
                            val overtone2 = 0.28 * sin(twoPi * leadHz * 2.0 * t) * exp(-t * 9.5f)
                            val shimmer3 = 0.09 * sin(twoPi * leadHz * 3.0 * t) * exp(-t * 14f)
                            (fundamental + overtone2 + shimmer3) * attack * decay * 0.44 * score.brightness
                        } else 0.0

                        // 3. Delicate plucked garden harp arpeggio
                        val arpAttack = (t / 0.008f).coerceAtMost(1f)
                        val arpDecay = exp(-t * 9.0f)
                        val arp = (sin(twoPi * arpHz * t) + 0.18 * sin(twoPi * arpHz * 2.0 * t)) *
                            arpAttack * arpDecay * 0.17

                        // 4. Warm rounded bass on beats 0 and 4 of each bar
                        val bass = if (stepInBar == 0 || stepInBar == 4) {
                            val bAttack = (t / 0.018f).coerceAtMost(1f)
                            val bDecay = exp(-t * 3.8f)
                            (sin(twoPi * bassHz * t) + 0.22 * sin(twoPi * bassHz * 2.0 * t)) *
                                bAttack * bDecay * 0.34
                        } else 0.0

                        // 5. Optional soft wooden marimba-pulse in Battle / Boss tracks
                        val pulse = if (score.hasSoftPulse && (stepInBar % 2 == 0)) {
                            val pEnv = exp(-t * 28f)
                            val pitch = if (stepInBar == 0 || stepInBar == 4) 115.0 else 320.0
                            sin(twoPi * pitch * (1.0 - t * 2.2).coerceAtLeast(0.4) * t) * pEnv * 0.16
                        } else 0.0

                        val dry = (pad + lead + arp + bass + pulse).toFloat()

                        // Soft acoustic echo/reverb blend
                        val delayed = delayBuf[delayIdx]
                        delayBuf[delayIdx] = dry * 0.62f + delayed * 0.30f
                        delayIdx++
                        if (delayIdx >= delayLen) delayIdx = 0

                        val mixed = dry * 0.78f + delayed * 0.34f
                        // Gentle soft-clip warmth via tanh
                        val warmSample = tanh((mixed * masterGain * 2.6f).toDouble()) * 0.92
                        buffer[i] = (warmSample * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                    stepIndex++
                }
            } catch (_: Throwable) {
                // Gracefully ignore audio errors on headless/virtual devices
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun playPcmOneShot(samples: ShortArray, volume: Float) {
        var track: AudioTrack? = null
        try {
            val scaled = ShortArray(samples.size) { idx ->
                (samples[idx] * volume).toInt().coerceIn(-32767, 32767).toShort()
            }
            val byteLen = scaled.size * 2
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
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteLen.coerceAtLeast(2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(scaled, 0, scaled.size)
            track.play()
            val durationMs = ((scaled.size.toFloat() / sampleRate) * 1000f).toLong() + 35L
            Thread.sleep(durationMs)
        } catch (_: Throwable) {
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun prebakeAllSfx() {
        sfxCache[SoundEffect.BUTTON_CLICK] = synthBellChord(floatArrayOf(587.33f, 880.0f), 0.085f, 0.34f)
        sfxCache[SoundEffect.PLANT_PLACE] = synthHarpArpeggio(floatArrayOf(392.0f, 523.25f, 659.25f), 0.045f, 0.42f)
        sfxCache[SoundEffect.SHOVEL_DIG] = synthSoftThump(0.11f, 0.34f, 210f)
        sfxCache[SoundEffect.ORB_COLLECT] = synthHarpArpeggio(floatArrayOf(659.25f, 880.0f, 1174.66f, 1318.51f), 0.045f, 0.40f)
        sfxCache[SoundEffect.PEA_SHOOT] = synthToneSweep(520f, 290f, 0.075f, 0.30f)
        sfxCache[SoundEffect.FROST_SHOOT] = synthBellChord(floatArrayOf(1046.5f, 1567.98f), 0.11f, 0.28f)
        sfxCache[SoundEffect.BOOM_EXPLODE] = synthSoftThump(0.36f, 0.62f, 85f)
        sfxCache[SoundEffect.LASER_FIRE] = synthToneSweep(1180f, 360f, 0.18f, 0.36f)
        sfxCache[SoundEffect.MONSTER_HIT] = synthToneSweep(220f, 135f, 0.055f, 0.26f)
        sfxCache[SoundEffect.ARMOR_CLANG] = synthBellChord(floatArrayOf(784.0f, 1244.5f, 1661.2f), 0.10f, 0.32f)
        sfxCache[SoundEffect.MONSTER_DEFEAT] = synthToneSweep(360f, 150f, 0.13f, 0.34f)
        sfxCache[SoundEffect.BOSS_ABILITY] = synthToneSweep(175f, 82f, 0.36f, 0.48f)
        sfxCache[SoundEffect.WAVE_HORN] = synthBellChord(floatArrayOf(261.63f, 329.63f, 392.0f, 523.25f), 0.36f, 0.42f)
        sfxCache[SoundEffect.VICTORY_FANFARE] = synthHarpArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.5f), 0.095f, 0.48f)
        sfxCache[SoundEffect.DEFEAT_MELODY] = synthHarpArpeggio(floatArrayOf(392.0f, 349.23f, 311.13f, 261.63f), 0.14f, 0.42f)
        sfxCache[SoundEffect.COIN_REWARD] = synthHarpArpeggio(floatArrayOf(987.77f, 1318.51f, 1567.98f), 0.055f, 0.40f)
        sfxCache[SoundEffect.UPGRADE_CHIME] = synthHarpArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.065f, 0.44f)
    }

    private fun synthToneSweep(startHz: Float, endHz: Float, durationSec: Float, amp: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        var phase = 0.0
        return ShortArray(count) { i ->
            val p = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1f - p) * exp(-p * 2.4f) * (i / 120f).coerceAtMost(1f)
            (sin(phase) * env * amp * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthBellChord(freqs: FloatArray, durationSec: Float, amp: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val attack = (t / 0.008f).coerceAtMost(1f)
            val env = exp(-t * (5.5f / durationSec.coerceAtLeast(0.08f))) * attack
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t) + 0.22 * sin(2.0 * PI * f * 2.0 * t)
            }
            ((sum / freqs.size) * env * amp * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthHarpArpeggio(notes: FloatArray, noteSec: Float, amp: Float): ShortArray {
        val stepSamples = (sampleRate * noteSec).toInt().coerceAtLeast(1)
        val tailSamples = (sampleRate * 0.22f).toInt()
        val total = stepSamples * notes.size + tailSamples
        val mix = FloatArray(total)
        for (nIdx in notes.indices) {
            val start = nIdx * stepSamples
            val f = notes[nIdx]
            val noteLen = (sampleRate * 0.28f).toInt()
            for (k in 0 until noteLen) {
                val pos = start + k
                if (pos >= total) break
                val t = k.toFloat() / sampleRate
                val attack = (t / 0.006f).coerceAtMost(1f)
                val decay = exp(-t * 9.5f)
                val s = (sin(2.0 * PI * f * t) + 0.24 * sin(2.0 * PI * f * 2.0 * t)).toFloat() * attack * decay
                mix[pos] += s * 0.55f
            }
        }
        return ShortArray(total) { idx ->
            (tanh((mix[idx] * amp * 1.4f).toDouble()) * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthSoftThump(durationSec: Float, amp: Float, lowToneHz: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val rng = Random(42)
        var lp = 0f
        return ShortArray(count) { i ->
            val p = i.toFloat() / count
            val t = i.toFloat() / sampleRate
            val env = exp(-p * 4.2f)
            val rawNoise = rng.nextFloat() * 2f - 1f
            // Low-pass filter noise for warm cinematic rumble instead of harsh hiss
            lp += (rawNoise - lp) * 0.14f
            val thump = sin(2.0 * PI * lowToneHz * (1f - p * 0.45f) * t).toFloat() * 0.65f
            ((lp * 0.75f + thump) * env * amp * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }
}
