package com.example.audio

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class WavData(
  val sampleRate: Int,
  val channelCount: Int,
  val bitsPerSample: Int,
  val pcmData: ByteArray,
  val durationMs: Long,
)

object WavAudioUtils {

  fun parseWav(file: File): WavData {
    val bytes = file.readBytes()
    require(bytes.size >= 44) { "Invalid WAV file: too small (${bytes.size} bytes)" }

    val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val riff = ByteArray(4)
    buffer.get(riff)
    require(String(riff) == "RIFF") { "Invalid WAV header: missing RIFF" }
    buffer.int // file size
    val wave = ByteArray(4)
    buffer.get(wave)
    require(String(wave) == "WAVE") { "Invalid WAV header: missing WAVE" }

    var sampleRate = 22050
    var channels = 1
    var bitsPerSample = 16
    var pcmData = ByteArray(0)

    while (buffer.remaining() >= 8) {
      val chunkIdBytes = ByteArray(4)
      buffer.get(chunkIdBytes)
      val chunkId = String(chunkIdBytes)
      val chunkSize = buffer.int
      if (chunkSize < 0 || chunkSize > buffer.remaining()) {
        if (chunkId == "data" && buffer.remaining() > 0) {
          pcmData = ByteArray(buffer.remaining())
          buffer.get(pcmData)
        }
        break
      }

      when (chunkId) {
        "fmt " -> {
          val fmtStart = buffer.position()
          if (chunkSize >= 16) {
            buffer.short // audioFormat
            channels = buffer.short.toInt().coerceAtLeast(1)
            sampleRate = buffer.int.coerceAtLeast(8000)
            buffer.int // byteRate
            buffer.short // blockAlign
            bitsPerSample = buffer.short.toInt().coerceAtLeast(8)
          }
          buffer.position(fmtStart + chunkSize)
        }
        "data" -> {
          pcmData = ByteArray(chunkSize)
          buffer.get(pcmData)
        }
        else -> {
          buffer.position(buffer.position() + chunkSize)
        }
      }
      // WAV chunks are word-aligned (pad byte if odd size)
      if (chunkSize % 2 == 1 && buffer.hasRemaining()) {
        buffer.get()
      }
    }

    val bytesPerSample = (bitsPerSample / 8).coerceAtLeast(1)
    val bytesPerSecond = sampleRate * channels * bytesPerSample
    val durationMs =
      if (bytesPerSecond > 0) {
        (pcmData.size.toLong() * 1000L) / bytesPerSecond
      } else {
        0L
      }

    return WavData(
      sampleRate = sampleRate,
      channelCount = channels,
      bitsPerSample = bitsPerSample,
      pcmData = pcmData,
      durationMs = durationMs,
    )
  }

  fun writeWav(
    outputFile: File,
    pcmData: ByteArray,
    sampleRate: Int,
    channelCount: Int,
    bitsPerSample: Int,
  ) {
    val byteRate = sampleRate * channelCount * bitsPerSample / 8
    val blockAlign = channelCount * bitsPerSample / 8
    val dataSize = pcmData.size
    val totalDataLen = dataSize + 36

    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    header.put("RIFF".toByteArray())
    header.putInt(totalDataLen)
    header.put("WAVE".toByteArray())
    header.put("fmt ".toByteArray())
    header.putInt(16) // Subchunk1Size for PCM
    header.putShort(1.toShort()) // AudioFormat = 1 (PCM)
    header.putShort(channelCount.toShort())
    header.putInt(sampleRate)
    header.putInt(byteRate)
    header.putShort(blockAlign.toShort())
    header.putShort(bitsPerSample.toShort())
    header.put("data".toByteArray())
    header.putInt(dataSize)

    outputFile.outputStream().use { out ->
      out.write(header.array())
      out.write(pcmData)
    }
  }

  /**
   * Downsamples 16-bit PCM WAV audio to mono at [targetSampleRate] using linear interpolation.
   */
  fun resamplePcm16ToMono(
    pcmBytes: ByteArray,
    srcSampleRate: Int,
    srcChannels: Int,
    targetSampleRate: Int,
  ): ByteArray {
    val srcSamples = ShortArray(pcmBytes.size / 2)
    ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(srcSamples)

    val monoLength = srcSamples.size / srcChannels.coerceAtLeast(1)
    if (monoLength == 0) return ByteArray(0)

    val monoSamples = ShortArray(monoLength)
    if (srcChannels <= 1) {
      System.arraycopy(srcSamples, 0, monoSamples, 0, monoLength)
    } else {
      for (i in 0 until monoLength) {
        var sum = 0
        for (c in 0 until srcChannels) {
          sum += srcSamples[i * srcChannels + c].toInt()
        }
        monoSamples[i] = (sum / srcChannels).toShort()
      }
    }

    val outputSamples =
      if (srcSampleRate == targetSampleRate) {
        monoSamples
      } else {
        val ratio = srcSampleRate.toDouble() / targetSampleRate.toDouble()
        val outLen = max(1, (monoLength / ratio).roundToInt())
        ShortArray(outLen) { i ->
          val srcPos = i * ratio
          val idx0 = srcPos.toInt().coerceIn(0, monoLength - 1)
          val idx1 = (idx0 + 1).coerceIn(0, monoLength - 1)
          val frac = srcPos - idx0
          val interpolated = monoSamples[idx0] * (1.0 - frac) + monoSamples[idx1] * frac
          interpolated.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }

    val outBytes = ByteArray(outputSamples.size * 2)
    ByteBuffer.wrap(outBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(outputSamples)
    return outBytes
  }

  fun extractWaveformBars(file: File, barCount: Int = 38): List<Float> {
    if (!file.exists() || file.length() <= 44L) {
      return List(barCount) { 0.18f }
    }
    return runCatching {
        val wav = parseWav(file)
        val totalSamples = wav.pcmData.size / 2
        if (totalSamples <= 0) return List(barCount) { 0.18f }

        val shortBuf =
          ByteBuffer.wrap(wav.pcmData).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val samplesPerBar = max(1, totalSamples / barCount)
        val rawPeaks = FloatArray(barCount)
        var globalMax = 1f

        for (bar in 0 until barCount) {
          val start = bar * samplesPerBar
          val end = min(totalSamples, start + samplesPerBar)
          val step = max(1, (end - start) / 64)
          var peak = 0
          var idx = start
          while (idx < end) {
            val sampleVal = abs(shortBuf.get(idx).toInt())
            if (sampleVal > peak) peak = sampleVal
            idx += step
          }
          rawPeaks[bar] = peak.toFloat()
          if (peak > globalMax) globalMax = peak.toFloat()
        }

        rawPeaks.map { peak ->
          val normalized = (peak / globalMax).coerceIn(0f, 1f)
          0.14f + (normalized * 0.86f)
        }
      }
      .getOrElse { List(barCount) { 0.2f } }
  }
}
