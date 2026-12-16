package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundAlertHelper {
    private val scope = CoroutineScope(Dispatchers.Default)

    fun playKotBell() {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val totalSeconds = 0.85
                val totalSamples = (sampleRate * totalSeconds).toInt()
                val pcm = ShortArray(totalSamples)

                fun addTone(freq: Double, startSec: Double, durSec: Double, amp: Double) {
                    val startIdx = (startSec * sampleRate).toInt()
                    val endIdx = ((startSec + durSec) * sampleRate).toInt().coerceAtMost(totalSamples)
                    for (i in startIdx until endIdx) {
                        val t = (i - startIdx).toDouble() / sampleRate
                        val env = exp(-4.2 * t)
                        val v = sin(2.0 * PI * freq * t) * env * amp
                        val mixed = pcm[i] + (v * Short.MAX_VALUE).toInt()
                        pcm[i] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                }

                addTone(659.25, 0.00, 0.30, 0.30)
                addTone(880.00, 0.14, 0.35, 0.32)
                addTone(1318.51, 0.30, 0.55, 0.35)

                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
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
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(950)
                track.stop()
                track.release()
            }
        }
    }

    fun playScanBeep() {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val totalSeconds = 0.095
                val totalSamples = (sampleRate * totalSeconds).toInt()
                val pcm = ShortArray(totalSamples)
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-8.0 * t)
                    val v = sin(2.0 * PI * 1850.0 * t) * env * 0.42
                    pcm[i] = (v * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(130)
                track.stop()
                track.release()
            }
        }
    }

    fun playIntercomRing() {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val totalSeconds = 1.45
                val totalSamples = (sampleRate * totalSeconds).toInt()
                val pcm = ShortArray(totalSamples)

                fun addRingBurst(startSec: Double) {
                    val notes = listOf(
                        Triple(0.00, 0.16, 783.99),
                        Triple(0.11, 0.18, 1046.50),
                        Triple(0.22, 0.28, 1318.51)
                    )
                    for ((offset, dur, freq) in notes) {
                        val sIdx = ((startSec + offset) * sampleRate).toInt()
                        val eIdx = ((startSec + offset + dur) * sampleRate).toInt().coerceAtMost(totalSamples)
                        for (i in sIdx until eIdx) {
                            val t = (i - sIdx).toDouble() / sampleRate
                            val env = exp(-5.0 * t)
                            val v = sin(2.0 * PI * freq * t) * env * 0.40
                            val mixed = pcm[i] + (v * Short.MAX_VALUE).toInt()
                            pcm[i] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        }
                    }
                }

                addRingBurst(0.0)
                addRingBurst(0.68)

                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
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
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(1550)
                track.stop()
                track.release()
            }
        }
    }
}
