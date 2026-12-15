package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.local.AudioExportFormat
import java.io.File
import java.nio.ByteBuffer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface DownloadSaveOutcome {
  data class SavedToDownloads(val displayPath: String, val uri: Uri) : DownloadSaveOutcome

  data object RequiresSystemPicker : DownloadSaveOutcome
}

class AudioExporter(private val context: Context) {
  private val appContext = context.applicationContext

  fun isFormatSupported(format: AudioExportFormat): Boolean {
    return when (format) {
      AudioExportFormat.WAV -> true
      AudioExportFormat.M4A -> true
      AudioExportFormat.OGG -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
      AudioExportFormat.THREE_GP -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
    }
  }

  fun sanitizeFileName(rawTitle: String): String {
    val cleaned =
      rawTitle
        .trim()
        .replace(Regex("[^a-zA-Z0-9._\\- ]"), "")
        .replace(Regex("\\s+"), "_")
        .take(40)
        .trim('_')
    return if (cleaned.isNotEmpty()) cleaned else "SautiPap_${System.currentTimeMillis()}"
  }

  suspend fun saveToDeviceDownloads(
    sourceWav: File,
    rawTitle: String,
    format: AudioExportFormat,
  ): Result<DownloadSaveOutcome> =
    withContext(Dispatchers.IO) {
      if (!sourceWav.exists()) {
        return@withContext Result.failure(IllegalStateException("Source audio file not found."))
      }
      if (!isFormatSupported(format)) {
        return@withContext Result.failure(
          IllegalStateException("${format.displayName} requires a newer Android version.")
        )
      }

      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        return@withContext Result.success(DownloadSaveOutcome.RequiresSystemPicker)
      }

      runCatching {
        val exportDir = File(appContext.cacheDir, "sautipap_exports").apply { mkdirs() }
        val baseName = sanitizeFileName(rawTitle)
        val fileName = "${baseName}_${System.currentTimeMillis() % 10000}.${format.extension}"
        val tempOut = File(exportDir, fileName)

        try {
          encodeToFormat(sourceWav, tempOut, format)

          val resolver = appContext.contentResolver
          val values =
            ContentValues().apply {
              put(MediaStore.Downloads.DISPLAY_NAME, fileName)
              put(MediaStore.Downloads.MIME_TYPE, format.mimeType)
              put(
                MediaStore.Downloads.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/SautiPap",
              )
              put(MediaStore.Downloads.IS_PENDING, 1)
            }

          val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
          val itemUri =
            resolver.insert(collection, values)
              ?: throw IllegalStateException("Could not create file in Downloads.")

          try {
            resolver.openOutputStream(itemUri)?.use { outStream ->
              tempOut.inputStream().use { inStream -> inStream.copyTo(outStream) }
            } ?: throw IllegalStateException("Could not open Downloads output stream.")

            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(itemUri, values, null, null)
          } catch (e: Exception) {
            resolver.delete(itemUri, null, null)
            throw e
          }

          DownloadSaveOutcome.SavedToDownloads("Downloads/SautiPap/$fileName", itemUri)
        } finally {
          tempOut.delete()
        }
      }
    }

  suspend fun exportToSafUri(
    sourceWav: File,
    targetUri: Uri,
    format: AudioExportFormat,
  ): Result<Long> =
    withContext(Dispatchers.IO) {
      if (!sourceWav.exists()) {
        return@withContext Result.failure(IllegalStateException("Source audio file not found."))
      }
      runCatching {
        val exportDir = File(appContext.cacheDir, "sautipap_exports").apply { mkdirs() }
        val tempOut = File(exportDir, "saf_${System.currentTimeMillis()}.${format.extension}")
        try {
          encodeToFormat(sourceWav, tempOut, format)
          appContext.contentResolver.openOutputStream(targetUri)?.use { out ->
            tempOut.inputStream().use { input -> input.copyTo(out) }
          } ?: throw IllegalStateException("Could not write to selected location.")
          tempOut.length()
        } finally {
          tempOut.delete()
        }
      }
    }

  suspend fun prepareShareFile(
    sourceWav: File,
    rawTitle: String,
    format: AudioExportFormat,
  ): Result<Pair<Uri, String>> =
    withContext(Dispatchers.IO) {
      if (!sourceWav.exists()) {
        return@withContext Result.failure(IllegalStateException("Source audio file not found."))
      }
      if (!isFormatSupported(format)) {
        return@withContext Result.failure(
          IllegalStateException("${format.displayName} is not supported on this Android version.")
        )
      }
      runCatching {
        val exportDir = File(appContext.cacheDir, "sautipap_exports").apply { mkdirs() }
        // Clean older share artifacts
        exportDir.listFiles()?.forEach { old ->
          if (System.currentTimeMillis() - old.lastModified() > 600_000L) {
            old.delete()
          }
        }
        val fileName = "${sanitizeFileName(rawTitle)}.${format.extension}"
        val outFile = File(exportDir, fileName)
        encodeToFormat(sourceWav, outFile, format)
        val uri =
          FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            outFile,
          )
        uri to format.mimeType
      }
    }

  fun encodeToFormat(sourceWav: File, destFile: File, format: AudioExportFormat) {
    when (format) {
      AudioExportFormat.WAV -> {
        sourceWav.copyTo(destFile, overwrite = true)
      }
      AudioExportFormat.M4A -> {
        encodeAacM4a(sourceWav, destFile)
      }
      AudioExportFormat.OGG -> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
          throw UnsupportedOperationException("OGG Opus export requires Android 10 or higher.")
        }
        encodeOggOpus(sourceWav, destFile)
      }
      AudioExportFormat.THREE_GP -> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
          throw UnsupportedOperationException("3GP voice export requires Android 8 or higher.")
        }
        encode3gpAmrWb(sourceWav, destFile)
      }
    }
  }

  private fun encodeAacM4a(sourceWav: File, destFile: File) {
    val wav = WavAudioUtils.parseWav(sourceWav)
    val supportedAacRates = listOf(8000, 11025, 12000, 16000, 22050, 24000, 32000, 44100, 48000)
    val targetRate =
      if (wav.sampleRate in supportedAacRates) wav.sampleRate else 24000
    val pcm =
      if (wav.sampleRate == targetRate && wav.channelCount == 1) {
        wav.pcmData
      } else {
        WavAudioUtils.resamplePcm16ToMono(wav.pcmData, wav.sampleRate, wav.channelCount, targetRate)
      }

    val format =
      MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, targetRate, 1).apply {
        setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
      }

    runMediaCodecMuxer(
      pcmBytes = pcm,
      sampleRate = targetRate,
      channels = 1,
      mimeType = MediaFormat.MIMETYPE_AUDIO_AAC,
      mediaFormat = format,
      destFile = destFile,
      muxerOutputFormat = MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4,
    )
  }

  private fun encodeOggOpus(sourceWav: File, destFile: File) {
    val wav = WavAudioUtils.parseWav(sourceWav)
    val targetRate = 48000
    val pcm =
      WavAudioUtils.resamplePcm16ToMono(wav.pcmData, wav.sampleRate, wav.channelCount, targetRate)

    val format =
      MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_OPUS, targetRate, 1).apply {
        setInteger(MediaFormat.KEY_BIT_RATE, 64_000)
        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
      }

    runMediaCodecMuxer(
      pcmBytes = pcm,
      sampleRate = targetRate,
      channels = 1,
      mimeType = MediaFormat.MIMETYPE_AUDIO_OPUS,
      mediaFormat = format,
      destFile = destFile,
      muxerOutputFormat = MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG,
    )
  }

  private fun encode3gpAmrWb(sourceWav: File, destFile: File) {
    val wav = WavAudioUtils.parseWav(sourceWav)
    val targetRate = 16000
    val pcm =
      WavAudioUtils.resamplePcm16ToMono(wav.pcmData, wav.sampleRate, wav.channelCount, targetRate)

    val format =
      MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AMR_WB, targetRate, 1).apply {
        setInteger(MediaFormat.KEY_BIT_RATE, 23_850)
        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 8192)
      }

    runMediaCodecMuxer(
      pcmBytes = pcm,
      sampleRate = targetRate,
      channels = 1,
      mimeType = MediaFormat.MIMETYPE_AUDIO_AMR_WB,
      mediaFormat = format,
      destFile = destFile,
      muxerOutputFormat = MediaMuxer.OutputFormat.MUXER_OUTPUT_3GPP,
    )
  }

  private fun runMediaCodecMuxer(
    pcmBytes: ByteArray,
    sampleRate: Int,
    channels: Int,
    mimeType: String,
    mediaFormat: MediaFormat,
    destFile: File,
    muxerOutputFormat: Int,
  ) {
    if (pcmBytes.isEmpty()) {
      throw IllegalStateException("Empty PCM audio cannot be encoded.")
    }

    var codec: MediaCodec? = null
    var muxer: MediaMuxer? = null
    var muxerStarted = false

    try {
      codec = MediaCodec.createEncoderByType(mimeType)
      codec.configure(mediaFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
      codec.start()

      muxer = MediaMuxer(destFile.absolutePath, muxerOutputFormat)
      var trackIndex = -1

      val bufferInfo = MediaCodec.BufferInfo()
      val bytesPerFrame = 2 * channels
      var inputOffset = 0
      var totalSamplesFed = 0L
      var inputDone = false
      var outputDone = false
      val timeoutUs = 10_000L

      while (!outputDone) {
        if (!inputDone) {
          val inIndex = codec.dequeueInputBuffer(timeoutUs)
          if (inIndex >= 0) {
            val inBuffer: ByteBuffer = codec.getInputBuffer(inIndex)!!
            inBuffer.clear()
            if (inputOffset >= pcmBytes.size) {
              val ptsUs = (totalSamplesFed * 1_000_000L) / sampleRate
              codec.queueInputBuffer(inIndex, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
              inputDone = true
            } else {
              val chunkSize = minOf(inBuffer.remaining(), pcmBytes.size - inputOffset)
              // Align to sample frame size
              val alignedSize = (chunkSize / bytesPerFrame) * bytesPerFrame
              val toWrite = if (alignedSize > 0) alignedSize else chunkSize
              inBuffer.put(pcmBytes, inputOffset, toWrite)
              val ptsUs = (totalSamplesFed * 1_000_000L) / sampleRate
              val samplesInChunk = toWrite / bytesPerFrame
              totalSamplesFed += samplesInChunk
              inputOffset += toWrite
              codec.queueInputBuffer(inIndex, 0, toWrite, ptsUs, 0)
            }
          }
        }

        val outIndex = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
        when {
          outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
            if (muxerStarted) {
              throw IllegalStateException("MediaCodec output format changed twice")
            }
            trackIndex = muxer.addTrack(codec.outputFormat)
            muxer.start()
            muxerStarted = true
          }
          outIndex >= 0 -> {
            val encodedBuffer = codec.getOutputBuffer(outIndex)!!
            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
              bufferInfo.size = 0
            }
            if (bufferInfo.size > 0 && muxerStarted && trackIndex >= 0) {
              encodedBuffer.position(bufferInfo.offset)
              encodedBuffer.limit(bufferInfo.offset + bufferInfo.size)
              muxer.writeSampleData(trackIndex, encodedBuffer, bufferInfo)
            }
            codec.releaseOutputBuffer(outIndex, false)
            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
              outputDone = true
            }
          }
        }
      }
    } finally {
      runCatching {
        codec?.stop()
        codec?.release()
      }
      runCatching {
        if (muxerStarted) {
          muxer?.stop()
        }
        muxer?.release()
      }
    }
  }
}
