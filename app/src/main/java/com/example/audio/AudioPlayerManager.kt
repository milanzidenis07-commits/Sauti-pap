package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import com.example.data.local.ConversionEntity
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
  val activeItemId: Long? = null,
  val activeTitle: String = "",
  val activeSubtitle: String = "",
  val isPlaying: Boolean = false,
  val currentPositionMs: Long = 0L,
  val durationMs: Long = 0L,
  val playbackSpeed: Float = 1.0f,
  val waveformBars: List<Float> = emptyList(),
  val errorMessage: String? = null,
)

class AudioPlayerManager(private val scope: CoroutineScope) {
  private var mediaPlayer: MediaPlayer? = null
  private var progressJob: Job? = null
  private val waveformCache = mutableMapOf<Long, List<Float>>()

  private val _playbackState = MutableStateFlow(PlaybackUiState())
  val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

  fun togglePlayPause(item: ConversionEntity) {
    val current = _playbackState.value
    if (current.activeItemId == item.id && mediaPlayer != null) {
      if (current.isPlaying) {
        pause()
      } else {
        resume()
      }
    } else {
      play(item)
    }
  }

  fun play(item: ConversionEntity) {
    val file = File(item.filePath)
    if (!file.exists()) {
      _playbackState.update {
        it.copy(errorMessage = "Audio file missing from local storage.")
      }
      return
    }

    stopInternal(keepMetadata = false)

    scope.launch(Dispatchers.IO) {
      val bars =
        waveformCache.getOrPut(item.id) { WavAudioUtils.extractWaveformBars(file, barCount = 38) }

      launch(Dispatchers.Main) {
        try {
          val player =
            MediaPlayer().apply {
              setAudioAttributes(
                AudioAttributes.Builder()
                  .setUsage(AudioAttributes.USAGE_MEDIA)
                  .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                  .build()
              )
              setDataSource(file.absolutePath)
              prepare()
              applySpeedToPlayer(this, _playbackState.value.playbackSpeed)
              setOnCompletionListener {
                progressJob?.cancel()
                _playbackState.update { state ->
                  state.copy(
                    isPlaying = false,
                    currentPositionMs = 0L,
                  )
                }
                runCatching { seekTo(0) }
              }
              setOnErrorListener { _, _, _ ->
                stopInternal(keepMetadata = false)
                _playbackState.update { it.copy(errorMessage = "Unable to play audio clip.") }
                true
              }
              start()
            }

          mediaPlayer = player
          val duration = player.duration.toLong().coerceAtLeast(item.durationMs)
          _playbackState.update {
            it.copy(
              activeItemId = item.id,
              activeTitle = item.title,
              activeSubtitle = "${item.languageLabel} • Offline",
              isPlaying = true,
              currentPositionMs = 0L,
              durationMs = duration,
              waveformBars = bars,
              errorMessage = null,
            )
          }
          startProgressTicker()
        } catch (e: Exception) {
          stopInternal(keepMetadata = false)
          _playbackState.update {
            it.copy(errorMessage = e.localizedMessage ?: "Failed to play local audio.")
          }
        }
      }
    }
  }

  fun pause() {
    val player = mediaPlayer ?: return
    if (player.isPlaying) {
      player.pause()
    }
    progressJob?.cancel()
    _playbackState.update {
      it.copy(
        isPlaying = false,
        currentPositionMs = runCatching { player.currentPosition.toLong() }.getOrDefault(0L),
      )
    }
  }

  fun resume() {
    val player = mediaPlayer ?: return
    applySpeedToPlayer(player, _playbackState.value.playbackSpeed)
    player.start()
    _playbackState.update { it.copy(isPlaying = true, errorMessage = null) }
    startProgressTicker()
  }

  fun seekTo(positionMs: Long) {
    val player = mediaPlayer ?: return
    val clamped = positionMs.coerceIn(0L, _playbackState.value.durationMs.coerceAtLeast(0L))
    runCatching { player.seekTo(clamped.toInt()) }
    _playbackState.update { it.copy(currentPositionMs = clamped) }
  }

  fun cyclePlaybackSpeed() {
    val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)
    val current = _playbackState.value.playbackSpeed
    val nextIdx = (speeds.indexOfFirst { kotlin.math.abs(it - current) < 0.05f } + 1) % speeds.size
    setPlaybackSpeed(speeds[nextIdx])
  }

  fun setPlaybackSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 2.0f)
    _playbackState.update { it.copy(playbackSpeed = clamped) }
    mediaPlayer?.let { player ->
      if (_playbackState.value.isPlaying) {
        applySpeedToPlayer(player, clamped)
      }
    }
  }

  private fun applySpeedToPlayer(player: MediaPlayer, speed: Float) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      runCatching {
        val params = player.playbackParams ?: PlaybackParams()
        params.speed = speed
        player.playbackParams = params
      }
    }
  }

  fun stop() {
    stopInternal(keepMetadata = false)
  }

  fun stopIfPlaying(itemId: Long) {
    if (_playbackState.value.activeItemId == itemId) {
      stopInternal(keepMetadata = false)
    }
  }

  fun clearError() {
    _playbackState.update { it.copy(errorMessage = null) }
  }

  private fun stopInternal(keepMetadata: Boolean) {
    progressJob?.cancel()
    progressJob = null
    runCatching {
      mediaPlayer?.let {
        if (it.isPlaying) it.stop()
        it.reset()
        it.release()
      }
    }
    mediaPlayer = null
    if (!keepMetadata) {
      _playbackState.update {
        PlaybackUiState(playbackSpeed = it.playbackSpeed)
      }
    }
  }

  private fun startProgressTicker() {
    progressJob?.cancel()
    progressJob =
      scope.launch(Dispatchers.Main) {
        while (isActive) {
          val player = mediaPlayer
          if (player != null && runCatching { player.isPlaying }.getOrDefault(false)) {
            val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
            _playbackState.update { it.copy(currentPositionMs = pos) }
          }
          delay(50L)
        }
      }
  }

  fun release() {
    stopInternal(keepMetadata = false)
    waveformCache.clear()
  }
}
