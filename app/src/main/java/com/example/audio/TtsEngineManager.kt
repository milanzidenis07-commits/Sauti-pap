package com.example.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

data class TtsVoiceOption(
  val id: String,
  val displayName: String,
  val languageTag: String,
  val languageLabel: String,
  val isOffline: Boolean,
  val qualityLabel: String,
)

sealed interface TtsInitState {
  data object Initializing : TtsInitState

  data object Ready : TtsInitState

  data class Error(val message: String) : TtsInitState
}

data class SynthesisResult(
  val filePath: String,
  val durationMs: Long,
  val fileSizeBytes: Long,
)

class TtsEngineManager(context: Context) {
  private val appContext = context.applicationContext
  private var tts: TextToSpeech? = null

  private val _initState = MutableStateFlow<TtsInitState>(TtsInitState.Initializing)
  val initState: StateFlow<TtsInitState> = _initState.asStateFlow()

  private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
  val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()

  private val _isSpeakingPreview = MutableStateFlow(false)
  val isSpeakingPreview: StateFlow<Boolean> = _isSpeakingPreview.asStateFlow()

  private val _previewProgress = MutableStateFlow(0f)
  val previewProgress: StateFlow<Float> = _previewProgress.asStateFlow()

  private var previewUtteranceLength: Int = 0
  private var previewListenerCallback: ((Boolean) -> Unit)? = null
  private val pendingSynthesisCallbacks =
    mutableMapOf<String, Pair<() -> Unit, (String) -> Unit>>()

  init {
    tts =
      TextToSpeech(appContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          setupListener()
          loadVoices()
          _initState.value = TtsInitState.Ready
        } else {
          _initState.value =
            TtsInitState.Error("Text-to-Speech engine unavailable on this device.")
        }
      }
  }

  private fun setupListener() {
    tts?.setOnUtteranceProgressListener(
      object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
          if (utteranceId?.startsWith("preview_") == true) {
            _isSpeakingPreview.value = true
            _previewProgress.value = 0.05f
          }
        }

        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
          if (utteranceId?.startsWith("preview_") == true && previewUtteranceLength > 0) {
            _previewProgress.value =
              (end.toFloat() / previewUtteranceLength.toFloat()).coerceIn(0.05f, 1f)
          }
        }

        override fun onDone(utteranceId: String?) {
          if (utteranceId?.startsWith("preview_") == true) {
            _isSpeakingPreview.value = false
            _previewProgress.value = 0f
            previewListenerCallback?.invoke(true)
          } else if (utteranceId != null) {
            pendingSynthesisCallbacks.remove(utteranceId)?.first?.invoke()
          }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
          handleError(utteranceId, "Speech synthesis failed")
        }

        override fun onError(utteranceId: String?, errorCode: Int) {
          handleError(utteranceId, "Speech synthesis failed (code $errorCode)")
        }

        private fun handleError(utteranceId: String?, message: String) {
          if (utteranceId?.startsWith("preview_") == true) {
            _isSpeakingPreview.value = false
            _previewProgress.value = 0f
            previewListenerCallback?.invoke(false)
          } else if (utteranceId != null) {
            pendingSynthesisCallbacks.remove(utteranceId)?.second?.invoke(message)
          }
        }
      }
    )
  }

  private fun loadVoices() {
    val engine = tts ?: return
    val rawVoices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())

    val options =
      if (rawVoices.isNotEmpty()) {
        rawVoices
          .filter { !it.name.contains("network", ignoreCase = true) || !it.isNetworkConnectionRequired }
          .ifEmpty { rawVoices }
          .map { voice -> voice.toOption() }
          .distinctBy { it.id }
          .sortedWith(
            compareBy<TtsVoiceOption> { voicePriority(it.languageTag) }
              .thenByDescending { it.isOffline }
              .thenBy { it.languageLabel }
              .thenBy { it.displayName }
          )
      } else {
        // Fallback if engine exposes only locales
        val locales = listOf(Locale("sw"), Locale.US, Locale.UK, Locale.FRENCH)
        locales.mapIndexed { idx, locale ->
          TtsVoiceOption(
            id = "locale_${locale.toLanguageTag()}",
            displayName = "${locale.displayLanguage} Voice ${idx + 1}",
            languageTag = locale.toLanguageTag(),
            languageLabel = formatLocaleLabel(locale),
            isOffline = true,
            qualityLabel = "Standard",
          )
        }
      }

    _availableVoices.value = options
  }

  private fun voicePriority(languageTag: String): Int {
    val lower = languageTag.lowercase(Locale.ROOT)
    return when {
      lower.startsWith("sw") -> 0
      lower.startsWith("en-us") -> 1
      lower.startsWith("en-gb") -> 2
      lower.startsWith("en") -> 3
      lower.startsWith("fr") -> 4
      lower.startsWith("ar") -> 5
      else -> 10
    }
  }

  private fun Voice.toOption(): TtsVoiceOption {
    val quality =
      when {
        quality >= Voice.QUALITY_VERY_HIGH -> "HD"
        quality >= Voice.QUALITY_HIGH -> "High"
        else -> "Standard"
      }
    val offline = !isNetworkConnectionRequired
    val cleanLabel = formatLocaleLabel(locale)
    val shortCode = name.substringAfterLast("-").take(10).replaceFirstChar { it.uppercase() }
    val friendlyName = "$cleanLabel ($shortCode)"
    return TtsVoiceOption(
      id = name,
      displayName = friendlyName,
      languageTag = locale.toLanguageTag(),
      languageLabel = cleanLabel,
      isOffline = offline,
      qualityLabel = quality,
    )
  }

  private fun formatLocaleLabel(locale: Locale): String {
    val lang = locale.getDisplayLanguage(Locale.ENGLISH).replaceFirstChar { it.uppercase() }
    val country = locale.country
    return if (country.isNotBlank()) "$lang ($country)" else lang
  }

  fun findBestVoice(preferredVoiceId: String?, preferredLangTag: String?): TtsVoiceOption? {
    val list = _availableVoices.value
    if (list.isEmpty()) return null
    if (!preferredVoiceId.isNullOrBlank()) {
      list.firstOrNull { it.id == preferredVoiceId }?.let { return it }
    }
    if (!preferredLangTag.isNullOrBlank()) {
      list.firstOrNull { it.languageTag.equals(preferredLangTag, ignoreCase = true) }?.let {
        return it
      }
    }
    return list.firstOrNull { it.languageTag.lowercase(Locale.ROOT).startsWith("en-us") }
      ?: list.firstOrNull { it.isOffline }
      ?: list.first()
  }

  private fun applyVoiceConfig(voiceOption: TtsVoiceOption?, speechRate: Float, pitch: Float) {
    val engine = tts ?: return
    engine.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
    engine.setPitch(pitch.coerceIn(0.6f, 1.5f))

    if (voiceOption != null) {
      val matchedVoice =
        runCatching { engine.voices?.firstOrNull { it.name == voiceOption.id } }.getOrNull()
      if (matchedVoice != null) {
        engine.voice = matchedVoice
      } else {
        engine.language = Locale.forLanguageTag(voiceOption.languageTag)
      }
    }
  }

  fun speakPreview(
    text: String,
    voiceOption: TtsVoiceOption?,
    speechRate: Float,
    pitch: Float,
    onResult: (Boolean) -> Unit = {},
  ) {
    val engine = tts
    if (engine == null || _initState.value !is TtsInitState.Ready) {
      onResult(false)
      return
    }
    val trimmed = text.trim()
    if (trimmed.isEmpty()) {
      onResult(false)
      return
    }
    applyVoiceConfig(voiceOption, speechRate, pitch)
    previewUtteranceLength = trimmed.length
    previewListenerCallback = onResult
    val utteranceId = "preview_${UUID.randomUUID()}"
    val params = Bundle().apply { putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId) }
    val maxLen = TextToSpeech.getMaxSpeechInputLength().coerceAtLeast(1000)
    val previewSlice = if (trimmed.length > maxLen) trimmed.take(maxLen) else trimmed
    val code = engine.speak(previewSlice, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    if (code != TextToSpeech.SUCCESS) {
      _isSpeakingPreview.value = false
      _previewProgress.value = 0f
      onResult(false)
    }
  }

  fun stopPreview() {
    tts?.stop()
    _isSpeakingPreview.value = false
    _previewProgress.value = 0f
  }

  suspend fun synthesizeToOfflineFile(
    text: String,
    voiceOption: TtsVoiceOption?,
    speechRate: Float,
    pitch: Float,
  ): Result<SynthesisResult> =
    withContext(Dispatchers.IO) {
      val engine = tts
      if (engine == null || _initState.value !is TtsInitState.Ready) {
        return@withContext Result.failure(
          IllegalStateException("TTS engine is not ready yet. Please try again.")
        )
      }

      val cleanText = text.trim()
      if (cleanText.isEmpty()) {
        return@withContext Result.failure(IllegalArgumentException("Please enter some text first."))
      }

      val audioDir = File(appContext.filesDir, "sautipap_audio").apply { mkdirs() }
      val finalFile = File(audioDir, "sautipap_${System.currentTimeMillis()}.wav")

      applyVoiceConfig(voiceOption, speechRate, pitch)
      val maxChunkLen = (TextToSpeech.getMaxSpeechInputLength() - 50).coerceIn(500, 3800)
      val chunks = splitIntoChunks(cleanText, maxChunkLen)

      try {
        if (chunks.size == 1) {
          synthesizeChunk(engine, chunks.first(), finalFile)
        } else {
          val tempFiles = mutableListOf<File>()
          try {
            val combinedPcm = ByteArrayOutputStream()
            var sampleRate = 22050
            var channelCount = 1
            var bitsPerSample = 16

            for ((idx, chunk) in chunks.withIndex()) {
              val chunkFile = File(audioDir, "tmp_${System.currentTimeMillis()}_$idx.wav")
              tempFiles.add(chunkFile)
              synthesizeChunk(engine, chunk, chunkFile)
              val parsed = WavAudioUtils.parseWav(chunkFile)
              if (idx == 0) {
                sampleRate = parsed.sampleRate
                channelCount = parsed.channelCount
                bitsPerSample = parsed.bitsPerSample
              }
              combinedPcm.write(parsed.pcmData)
            }

            WavAudioUtils.writeWav(
              outputFile = finalFile,
              pcmData = combinedPcm.toByteArray(),
              sampleRate = sampleRate,
              channelCount = channelCount,
              bitsPerSample = bitsPerSample,
            )
          } finally {
            tempFiles.forEach { it.delete() }
          }
        }

        if (!finalFile.exists() || finalFile.length() <= 44L) {
          finalFile.delete()
          return@withContext Result.failure(
            IllegalStateException("Generated audio file was empty. Check device TTS voice data.")
          )
        }

        val parsed = WavAudioUtils.parseWav(finalFile)
        Result.success(
          SynthesisResult(
            filePath = finalFile.absolutePath,
            durationMs = parsed.durationMs,
            fileSizeBytes = finalFile.length(),
          )
        )
      } catch (e: Exception) {
        finalFile.delete()
        Result.failure(e)
      }
    }

  private suspend fun synthesizeChunk(engine: TextToSpeech, chunk: String, targetFile: File) {
    suspendCancellableCoroutine<Unit> { continuation ->
      val utteranceId = "synth_${UUID.randomUUID()}"
      pendingSynthesisCallbacks[utteranceId] =
        Pair(
          {
            if (continuation.isActive) {
              continuation.resume(Unit)
            }
          },
          { errorMsg ->
            if (continuation.isActive) {
              continuation.resumeWith(Result.failure(IllegalStateException(errorMsg)))
            }
          },
        )

      val params =
        Bundle().apply { putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId) }
      val result = engine.synthesizeToFile(chunk, params, targetFile, utteranceId)
      if (result != TextToSpeech.SUCCESS) {
        pendingSynthesisCallbacks.remove(utteranceId)
        if (continuation.isActive) {
          continuation.resumeWith(
            Result.failure(IllegalStateException("Unable to start offline audio synthesis."))
          )
        }
      }

      continuation.invokeOnCancellation { pendingSynthesisCallbacks.remove(utteranceId) }
    }
  }

  private fun splitIntoChunks(text: String, maxLen: Int): List<String> {
    if (text.length <= maxLen) return listOf(text)
    val chunks = mutableListOf<String>()
    var start = 0
    while (start < text.length) {
      val end = (start + maxLen).coerceAtMost(text.length)
      if (end == text.length) {
        chunks.add(text.substring(start).trim())
        break
      }
      val slice = text.substring(start, end)
      val breakIdx =
        listOf('.', '!', '?', '\n', ';', ',')
          .map { slice.lastIndexOf(it) }
          .maxOrNull()
          ?.takeIf { it > maxLen / 3 }
          ?: slice.lastIndexOf(' ').takeIf { it > maxLen / 3 }
          ?: (slice.length - 1)
      val actualEnd = start + breakIdx + 1
      chunks.add(text.substring(start, actualEnd).trim())
      start = actualEnd
    }
    return chunks.filter { it.isNotEmpty() }
  }

  fun shutdown() {
    tts?.stop()
    tts?.shutdown()
    tts = null
    pendingSynthesisCallbacks.clear()
  }
}
