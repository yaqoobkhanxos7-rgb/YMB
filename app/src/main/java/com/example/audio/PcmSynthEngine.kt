package com.example.audio

import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure Kotlin DSP synthesizer generating clean, zero-dependency, royalty-free
 * 16-bit PCM audio for:
 *  - Seamless gapless ambient background music loops (4 distinct mood channels)
 *  - All 33 distinct Mills, Arcade, Wallet, VIP, and UI Touch sound effects
 *
 * Original synthesis engine for VR ORGANISATION (CC0 1.0 Public Domain).
 */
object PcmSynthEngine {

    const val SAMPLE_RATE = 22050

    fun synthesizeMusicLoop(channel: MusicChannel): ShortArray {
        // 8-second exact cycle loop so harmonic phases wrap cleanly without pops
        val durationSec = 8.0
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = DoubleArray(totalSamples)

        when (channel) {
            MusicChannel.HOMEPAGE -> {
                // Relaxing modern lounge: Am9 -> Fmaj7 -> Cmaj9 -> G6
                val chords = listOf(
                    doubleArrayOf(220.0, 261.63, 329.63, 392.00, 493.88),
                    doubleArrayOf(174.61, 220.0, 261.63, 329.63),
                    doubleArrayOf(130.81, 196.0, 246.94, 293.66, 329.63),
                    doubleArrayOf(196.0, 246.94, 293.66, 329.63)
                )
                val arpNotes = doubleArrayOf(440.0, 523.25, 659.25, 587.33, 523.25, 659.25, 783.99, 659.25)
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val chordIdx = ((t / 2.0).toInt()).coerceIn(0, 3)
                    val localT = t % 2.0
                    val padEnv = smoothEnvelope(localT, 2.0, 0.35, 0.45)
                    var sample = 0.0
                    for (freq in chords[chordIdx]) {
                        sample += sin(2.0 * PI * freq * t) * 0.08
                        sample += sin(2.0 * PI * (freq * 0.5) * t) * 0.04
                    }
                    sample *= padEnv

                    // Soft pluck arpeggio every 0.5s
                    val arpIdx = ((t * 2.0).toInt()) % arpNotes.size
                    val arpLocalT = t % 0.5
                    val pluckEnv = exp(-arpLocalT * 6.5)
                    sample += sin(2.0 * PI * arpNotes[arpIdx] * t) * 0.09 * pluckEnv
                    buffer[i] = sample
                }
            }

            MusicChannel.MILLS_NORMAL -> {
                // Strategic warm Rhodes-like ambient pulse
                val bassNotes = doubleArrayOf(146.83, 146.83, 116.54, 130.81) // Dm -> Bb -> C
                val padChords = listOf(
                    doubleArrayOf(293.66, 349.23, 440.0, 523.25),
                    doubleArrayOf(293.66, 349.23, 440.0, 587.33),
                    doubleArrayOf(233.08, 293.66, 349.23, 440.0),
                    doubleArrayOf(261.63, 329.63, 392.0, 493.88)
                )
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val bar = ((t / 2.0).toInt()).coerceIn(0, 3)
                    val localT = t % 2.0
                    val env = smoothEnvelope(localT, 2.0, 0.25, 0.4)
                    var sample = sin(2.0 * PI * bassNotes[bar] * t) * 0.16 * smoothEnvelope(t % 1.0, 1.0, 0.05, 0.3)
                    for (f in padChords[bar]) {
                        sample += (sin(2.0 * PI * f * t) + 0.25 * sin(2.0 * PI * f * 2.0 * t)) * 0.06 * env
                    }
                    // Gentle bell accent
                    val bellT = t % 1.0
                    sample += sin(2.0 * PI * (padChords[bar][2] * 2.0) * t) * exp(-bellT * 5.0) * 0.05
                    buffer[i] = sample
                }
            }

            MusicChannel.MILLS_VIP -> {
                // Luxury deep emerald/gold VIP lounge groove with richer sub-bass & shimmer
                val chords = listOf(
                    doubleArrayOf(164.81, 246.94, 311.13, 369.99, 493.88), // Emaj9
                    doubleArrayOf(138.59, 207.65, 246.94, 329.63, 415.30), // C#m9
                    doubleArrayOf(123.47, 185.00, 246.94, 311.13, 369.99), // B6
                    doubleArrayOf(110.00, 164.81, 207.65, 277.18, 329.63)  // Amaj7
                )
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val bar = ((t / 2.0).toInt()).coerceIn(0, 3)
                    val localT = t % 2.0
                    val beatT = t % 0.5
                    var sample = 0.0
                    // Warm sub pulse
                    sample += sin(2.0 * PI * (chords[bar][0] * 0.5) * t) * 0.22 * exp(-beatT * 2.5)
                    // Lush shimmering chord pad
                    val padEnv = smoothEnvelope(localT, 2.0, 0.3, 0.35)
                    for (idx in 1 until chords[bar].size) {
                        val f = chords[bar][idx]
                        sample += sin(2.0 * PI * f * t) * 0.065 * padEnv
                        sample += sin(2.0 * PI * (f * 1.5) * t) * 0.02 * padEnv
                    }
                    // Crystal top sparkle every 0.25s
                    val subBeatT = t % 0.25
                    val sparkleFreq = chords[bar][(t * 4).toInt() % chords[bar].size] * 2.0
                    sample += sin(2.0 * PI * sparkleFreq * t) * exp(-subBeatT * 9.0) * 0.055
                    buffer[i] = sample
                }
            }

            MusicChannel.ARCADE -> {
                // Crisp modern cyber arcade synth groove
                val bassSeq = doubleArrayOf(130.81, 130.81, 155.56, 174.61, 196.00, 174.61, 155.56, 146.83)
                val leadSeq = doubleArrayOf(523.25, 622.25, 698.46, 783.99, 698.46, 622.25, 587.33, 523.25)
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val step = ((t * 2.0).toInt()) % bassSeq.size
                    val stepT = t % 0.5
                    val bassEnv = exp(-stepT * 4.5)
                    val leadStep = ((t * 4.0).toInt()) % leadSeq.size
                    val leadT = t % 0.25
                    val leadEnv = exp(-leadT * 7.0)
                    val bass = (sin(2.0 * PI * bassSeq[step] * t) + 0.3 * sin(2.0 * PI * bassSeq[step] * 2.0 * t)) * 0.16 * bassEnv
                    val lead = sin(2.0 * PI * leadSeq[leadStep] * t) * 0.08 * leadEnv
                    val pad = sin(2.0 * PI * 261.63 * t) * 0.04 + sin(2.0 * PI * 392.0 * t) * 0.04
                    buffer[i] = bass + lead + pad
                }
            }
        }

        // Crossfade 40ms at loop boundary for 100% click-free looping
        val fadeSamples = (SAMPLE_RATE * 0.04).toInt()
        for (i in 0 until fadeSamples) {
            val factor = i.toDouble() / fadeSamples
            buffer[i] *= factor
            buffer[totalSamples - 1 - i] *= factor
        }

        return ShortArray(totalSamples) { idx ->
            (buffer[idx].coerceIn(-0.92, 0.92) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    fun writeSfxWavFile(effectId: SoundEffectId, targetFile: File) {
        val samples = synthesizeSfx(effectId)
        writeWav(targetFile, samples, SAMPLE_RATE)
    }

    private fun synthesizeSfx(effectId: SoundEffectId): ShortArray {
        return when (effectId) {
            SoundEffectId.BUTTON_CLICK -> toneSweep(760.0, 520.0, 0.055, 0.40)
            SoundEffectId.TAB_SWITCH -> toneSweep(480.0, 680.0, 0.065, 0.38)
            SoundEffectId.MENU_OPEN -> arpeggio(doubleArrayOf(440.0, 587.33), 0.05, 0.35)
            SoundEffectId.MENU_CLOSE -> arpeggio(doubleArrayOf(587.33, 440.0), 0.05, 0.35)
            SoundEffectId.GAME_SELECT -> arpeggio(doubleArrayOf(523.25, 659.25, 783.99), 0.055, 0.42)
            SoundEffectId.MILLS_OPEN -> arpeggio(doubleArrayOf(392.0, 493.88, 587.33, 783.99), 0.07, 0.45)
            SoundEffectId.ENTRY_AMOUNT_SELECT -> arpeggio(doubleArrayOf(660.0, 880.0), 0.045, 0.38)
            SoundEffectId.MATCH_JOIN -> arpeggio(doubleArrayOf(440.0, 554.37, 659.25, 880.0), 0.065, 0.45)
            SoundEffectId.PIECE_PLACE_P1 -> {
                // Higher-pitched crisp glassy-wood tap for Player 1
                percussiveTap(920.0, 1480.0, 0.09, 0.55)
            }
            SoundEffectId.PIECE_PLACE_P2 -> {
                // Distinct lower-pitched warm resonant tap for Player 2
                percussiveTap(540.0, 810.0, 0.10, 0.55)
            }
            SoundEffectId.PIECE_MOVE_P1 -> toneSweep(680.0, 960.0, 0.11, 0.45)
            SoundEffectId.PIECE_MOVE_P2 -> toneSweep(420.0, 610.0, 0.11, 0.45)
            SoundEffectId.PIECE_SELECT -> toneSweep(780.0, 920.0, 0.05, 0.36)
            SoundEffectId.MILL_FORMED -> arpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.50), 0.085, 0.55)
            SoundEffectId.PIECE_REMOVE -> toneSweep(840.0, 260.0, 0.16, 0.50)
            SoundEffectId.TURN_COMPLETE -> toneSweep(580.0, 640.0, 0.06, 0.30)
            SoundEffectId.INVALID_MOVE -> doubleBuzz(190.0, 155.0, 0.18, 0.48)
            SoundEffectId.GAME_WIN -> arpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51), 0.10, 0.58)
            SoundEffectId.GAME_LOSE -> arpeggio(doubleArrayOf(392.0, 349.23, 311.13, 261.63), 0.12, 0.48)
            SoundEffectId.GAME_DRAW -> arpeggio(doubleArrayOf(440.0, 440.0, 523.25), 0.10, 0.42)
            SoundEffectId.NEW_MATCH -> arpeggio(doubleArrayOf(440.0, 587.33, 880.0), 0.07, 0.45)
            SoundEffectId.REMATCH_REQUEST -> arpeggio(doubleArrayOf(587.33, 739.99, 880.0), 0.065, 0.42)
            SoundEffectId.OPPONENT_JOIN -> arpeggio(doubleArrayOf(523.25, 783.99), 0.08, 0.45)
            SoundEffectId.OPPONENT_DISCONNECT -> arpeggio(doubleArrayOf(493.88, 329.63), 0.11, 0.44)
            SoundEffectId.BONUS_RECEIVED -> arpeggio(doubleArrayOf(659.25, 783.99, 987.77, 1318.51), 0.075, 0.50)
            SoundEffectId.DAILY_REWARD -> arpeggio(doubleArrayOf(587.33, 739.99, 880.0, 1174.66), 0.085, 0.52)
            SoundEffectId.CLAIM_COINS -> arpeggio(doubleArrayOf(987.77, 1318.51, 1567.98), 0.065, 0.50)
            SoundEffectId.OPEN_WALLET -> arpeggio(doubleArrayOf(622.25, 932.33), 0.06, 0.40)
            SoundEffectId.DEPOSIT_SUBMIT -> arpeggio(doubleArrayOf(523.25, 659.25, 987.77), 0.075, 0.48)
            SoundEffectId.VIP_INTERACT -> arpeggio(doubleArrayOf(783.99, 1174.66, 1567.98), 0.06, 0.44)
            SoundEffectId.ADMIN_INTERACT -> toneSweep(880.0, 1046.50, 0.05, 0.36)
            SoundEffectId.DICE_ROLL -> diceRattle(0.24, 0.46)
            SoundEffectId.TILE_FLIP -> percussiveTap(720.0, 1140.0, 0.07, 0.44)
        }
    }

    private fun toneSweep(startHz: Double, endHz: Double, durationSec: Double, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        return ShortArray(count) { i ->
            val progress = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * progress
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin(PI * progress) * exp(-progress * 2.5)
            val v = (sin(2.0 * PI * freq * t) + 0.25 * sin(4.0 * PI * freq * t)) * env * gain
            (v.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun percussiveTap(f1: Double, f2: Double, durationSec: Double, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 36.0)
            val attack = (i.toDouble() / (SAMPLE_RATE * 0.004)).coerceIn(0.0, 1.0)
            val v = (sin(2.0 * PI * f1 * t) * 0.7 + sin(2.0 * PI * f2 * t) * 0.3) * env * attack * gain
            (v.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun arpeggio(notes: DoubleArray, noteDurationSec: Double, gain: Double): ShortArray {
        val noteSamples = (SAMPLE_RATE * noteDurationSec).toInt()
        val tailSamples = (SAMPLE_RATE * 0.10).toInt()
        val total = notes.size * noteSamples + tailSamples
        val out = DoubleArray(total)
        for (nIdx in notes.indices) {
            val start = nIdx * noteSamples
            val freq = notes[nIdx]
            val len = total - start
            for (j in 0 until len) {
                val t = j.toDouble() / SAMPLE_RATE
                val env = exp(-t * 14.0) * (j.toDouble() / (SAMPLE_RATE * 0.005)).coerceIn(0.0, 1.0)
                out[start + j] += (sin(2.0 * PI * freq * t) * 0.75 + sin(2.0 * PI * freq * 2.0 * t) * 0.2) * env * gain
            }
        }
        return ShortArray(total) { i ->
            (out[i].coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun doubleBuzz(f1: Double, f2: Double, durationSec: Double, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val half = count / 2
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val freq = if (i < half) f1 else f2
            val localPos = if (i < half) i.toDouble() / half else (i - half).toDouble() / (count - half)
            val env = sin(PI * localPos) * exp(-localPos * 1.5)
            val raw = sin(2.0 * PI * freq * t) + 0.45 * sin(2.0 * PI * freq * 3.0 * t)
            ((raw * 0.65 * env * gain).coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun diceRattle(durationSec: Double, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val hits = doubleArrayOf(0.0, 0.045, 0.095, 0.145, 0.19)
        val freqs = doubleArrayOf(580.0, 740.0, 620.0, 810.0, 690.0)
        val out = DoubleArray(count)
        for (h in hits.indices) {
            val start = (hits[h] * SAMPLE_RATE).toInt()
            for (j in 0 until (count - start)) {
                val t = j.toDouble() / SAMPLE_RATE
                val env = exp(-t * 55.0)
                out[start + j] += sin(2.0 * PI * freqs[h] * t) * env * gain
            }
        }
        return ShortArray(count) { i ->
            (out[i].coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun smoothEnvelope(localT: Double, totalT: Double, attack: Double, release: Double): Double {
        return when {
            localT < attack -> (localT / attack).coerceIn(0.0, 1.0)
            localT > totalT - release -> ((totalT - localT) / release).coerceIn(0.0, 1.0)
            else -> 1.0
        }
    }

    private fun writeWav(file: File, samples: ShortArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM subchunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray())
            putInt(dataSize)
        }.array()

        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) pcmBytes.putShort(s)

        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcmBytes.array())
        }
    }
}
