package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundSynthesizer {

  @Volatile var isMuted: Boolean = false

  private val executor = Executors.newSingleThreadExecutor()

  fun playSwap() {
    if (isMuted) return
    executor.execute {
      playSweep(startFreq = 360.0, endFreq = 520.0, durationMs = 70, gain = 0.22)
    }
  }

  fun playInvalidSwap() {
    if (isMuted) return
    executor.execute {
      playSweep(startFreq = 260.0, endFreq = 165.0, durationMs = 130, gain = 0.24)
    }
  }

  fun playMatch(combo: Int) {
    if (isMuted) return
    val scale = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50, 1174.66, 1318.51)
    val base = scale[(combo - 1).coerceIn(0, scale.lastIndex)]
    executor.execute {
      playChimeNotes(doubleArrayOf(base, base * 1.25), noteMs = 95, overlapMs = 35, gain = 0.28)
    }
  }

  fun playPowerUpSpawn() {
    if (isMuted) return
    executor.execute {
      playChimeNotes(
        doubleArrayOf(523.25, 659.25, 783.99, 1046.50),
        noteMs = 65,
        overlapMs = 20,
        gain = 0.26,
      )
    }
  }

  fun playBlasterBeam() {
    if (isMuted) return
    executor.execute {
      playSweep(startFreq = 980.0, endFreq = 240.0, durationMs = 200, gain = 0.30)
    }
  }

  fun playGameOver(isNewRecord: Boolean) {
    if (isMuted) return
    executor.execute {
      val notes =
        if (isNewRecord) {
          doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
        } else {
          doubleArrayOf(523.25, 493.88, 440.00, 392.00)
        }
      playChimeNotes(notes, noteMs = 130, overlapMs = 30, gain = 0.26)
    }
  }

  fun release() {
    executor.shutdownNow()
  }

  private fun playSweep(startFreq: Double, endFreq: Double, durationMs: Int, gain: Double) {
    val sampleRate = 44100
    val sampleCount = (sampleRate * durationMs) / 1000
    val samples = ShortArray(sampleCount)
    var phase = 0.0
    for (i in 0 until sampleCount) {
      val t = i.toDouble() / sampleCount
      val freq = startFreq + (endFreq - startFreq) * t
      val attack = (i / (sampleRate * 0.008)).coerceAtMost(1.0)
      val decay = exp(-4.5 * t)
      val env = attack * decay * gain
      val wave = sin(phase) + 0.25 * sin(phase * 2.0)
      samples[i] = (wave * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
      phase += 2.0 * PI * freq / sampleRate
    }
    writePcm(samples, sampleRate)
  }

  private fun playChimeNotes(
    freqs: DoubleArray,
    noteMs: Int,
    overlapMs: Int,
    gain: Double,
  ) {
    val sampleRate = 44100
    val noteSamples = (sampleRate * noteMs) / 1000
    val stepSamples = ((noteMs - overlapMs).coerceAtLeast(15) * sampleRate) / 1000
    val totalSamples = stepSamples * (freqs.size - 1) + noteSamples
    val mix = DoubleArray(totalSamples)

    for ((idx, freq) in freqs.withIndex()) {
      val start = idx * stepSamples
      for (i in 0 until noteSamples) {
        val t = i.toDouble() / noteSamples
        val attack = (i / (sampleRate * 0.006)).coerceAtMost(1.0)
        val decay = exp(-5.0 * t)
        val env = attack * decay * gain
        val angle = 2.0 * PI * freq * i / sampleRate
        val wave = sin(angle) + 0.20 * sin(angle * 2.0)
        mix[start + i] += wave * env
      }
    }

    val pcm =
      ShortArray(totalSamples) { i ->
        (mix[i].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
      }
    writePcm(pcm, sampleRate)
  }

  private fun writePcm(samples: ShortArray, sampleRate: Int) {
    runCatching {
      val minBuffer =
        AudioTrack.getMinBufferSize(
          sampleRate,
          AudioFormat.CHANNEL_OUT_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
      val byteCount = samples.size * 2
      val bufferSize = maxOf(minBuffer, byteCount)
      val track =
        AudioTrack.Builder()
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
          .setTransferMode(AudioTrack.MODE_STATIC)
          .setBufferSizeInBytes(bufferSize)
          .build()

      track.write(samples, 0, samples.size)
      track.play()
      val sleepMs = (samples.size * 1000L) / sampleRate + 40L
      Thread.sleep(sleepMs)
      track.stop()
      track.release()
    }
  }
}
