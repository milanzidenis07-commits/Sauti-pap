package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioExporter
import com.example.audio.AudioPlayerManager
import com.example.audio.DownloadSaveOutcome
import com.example.audio.PlaybackUiState
import com.example.audio.TtsEngineManager
import com.example.audio.TtsInitState
import com.example.audio.TtsVoiceOption
import com.example.data.local.AppDatabase
import com.example.data.local.AudioExportFormat
import com.example.data.local.ConversionEntity
import com.example.data.local.ConversionRepository
import com.example.data.local.ThemePreference
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.VoicePresetEntity
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
  HOME,
  VOICES,
  LIBRARY,
}

enum class HistoryFilter(val label: String) {
  ALL("All Clips"),
  FAVORITES("Favorites"),
}

data class QuickPreset(
  val label: String,
  val title: String,
  val text: String,
  val languageHint: String,
)

data class ActiveVoiceSummary(
  val presetId: String?,
  val displayName: String,
  val subtitle: String,
  val orbPaletteIndex: Int,
  val languageTag: String,
  val isOffline: Boolean,
)

data class StudioUiState(
  val currentTab: AppTab = AppTab.HOME,
  val inputText: String = "",
  val clipTitle: String = "",
  val isSynthesizing: Boolean = false,
  val isExporting: Boolean = false,
  val lastGeneratedClip: ConversionEntity? = null,
  val searchQuery: String = "",
  val voiceSearchQuery: String = "",
  val activePresetId: String = "preset_amani",
  val historyFilter: HistoryFilter = HistoryFilter.ALL,
  val showFullStudioSheet: Boolean = false,
  val showVoiceTuningSheet: Boolean = false,
  val showCreatePresetDialog: Boolean = false,
  val exportSheetClip: ConversionEntity? = null,
  val renameDialogClip: ConversionEntity? = null,
  val showClearHistoryDialog: Boolean = false,
)

sealed interface SautiPapEvent {
  data class ShowMessage(val message: String) : SautiPapEvent

  data class LaunchCreateDocument(
    val clip: ConversionEntity,
    val format: AudioExportFormat,
    val suggestedFileName: String,
  ) : SautiPapEvent

  data class LaunchShareAudio(val uri: Uri, val mimeType: String, val title: String) :
    SautiPapEvent

  data object LaunchOpenTextFile : SautiPapEvent
}

class SautiPapViewModel(application: Application) : AndroidViewModel(application) {
  private val prefsRepo = UserPreferencesRepository(application)
  private val db = AppDatabase.getInstance(application)
  private val conversionRepo = ConversionRepository(db.conversionDao())
  private val voicePresetDao = db.voicePresetDao()
  private val ttsManager = TtsEngineManager(application)
  private val audioPlayer = AudioPlayerManager(viewModelScope)
  private val audioExporter = AudioExporter(application)

  private val _uiState = MutableStateFlow(StudioUiState())
  val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<SautiPapEvent>()
  val events: SharedFlow<SautiPapEvent> = _events.asSharedFlow()

  val userPreferences: StateFlow<UserPreferences> =
    prefsRepo.preferencesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UserPreferences(),
    )

  val ttsInitState: StateFlow<TtsInitState> = ttsManager.initState
  val availableVoices: StateFlow<List<TtsVoiceOption>> = ttsManager.availableVoices
  val isSpeakingPreview: StateFlow<Boolean> = ttsManager.isSpeakingPreview
  val previewProgress: StateFlow<Float> = ttsManager.previewProgress
  val playbackState: StateFlow<PlaybackUiState> = audioPlayer.playbackState

  val voicePresets: StateFlow<List<VoicePresetEntity>> =
    voicePresetDao.getAllPresets().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val allConversions: StateFlow<List<ConversionEntity>> =
    conversionRepo.allConversions.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val filteredConversions: StateFlow<List<ConversionEntity>> =
    combine(allConversions, _uiState) { items, state ->
        val query = state.searchQuery.trim().lowercase()
        items.filter { item ->
          val matchesFilter =
            when (state.historyFilter) {
              HistoryFilter.ALL -> true
              HistoryFilter.FAVORITES -> item.isFavorite
            }
          val matchesQuery =
            query.isEmpty() ||
              item.title.lowercase().contains(query) ||
              item.text.lowercase().contains(query) ||
              item.languageLabel.lowercase().contains(query)
          matchesFilter && matchesQuery
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val selectedVoice: StateFlow<TtsVoiceOption?> =
    combine(availableVoices, userPreferences) { voices, prefs ->
        if (voices.isEmpty()) null
        else ttsManager.findBestVoice(prefs.selectedVoiceName, prefs.selectedLanguageTag)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
      )

  val activeVoiceSummary: StateFlow<ActiveVoiceSummary> =
    combine(voicePresets, selectedVoice, _uiState) { presets, sysVoice, state ->
        val preset = presets.firstOrNull { it.id == state.activePresetId }
        if (preset != null) {
          ActiveVoiceSummary(
            presetId = preset.id,
            displayName = preset.name,
            subtitle = preset.traits,
            orbPaletteIndex = preset.orbPaletteIndex,
            languageTag = sysVoice?.languageTag ?: preset.languageTag,
            isOffline = sysVoice?.isOffline ?: true,
          )
        } else {
          ActiveVoiceSummary(
            presetId = null,
            displayName = sysVoice?.displayName ?: "Studio Voice",
            subtitle = sysVoice?.languageLabel ?: "Offline Ready",
            orbPaletteIndex = 0,
            languageTag = sysVoice?.languageTag ?: "en-US",
            isOffline = sysVoice?.isOffline ?: true,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue =
          ActiveVoiceSummary(
            presetId = "preset_amani",
            displayName = "Amani",
            subtitle = "Warm • Natural • Clear",
            orbPaletteIndex = 0,
            languageTag = "en-US",
            isOffline = true,
          ),
      )

  val quickPresets =
    listOf(
      QuickPreset(
        label = "Swahili Greeting",
        title = "Salamu za SautiPap",
        text =
          "Habari! Karibu SautiPap. Andika ujumbe wowote hapa, utengeneze sauti chap chap bila malipo na uihifadhi kwenye simu yako kwa matumizi ya nje ya mtandao.",
        languageHint = "sw",
      ),
      QuickPreset(
        label = "English Intro",
        title = "Podcast Intro",
        text =
          "Welcome back to today's episode. Convert scripts, study notes, or announcements into crisp offline audio in seconds — completely free.",
        languageHint = "en",
      ),
      QuickPreset(
        label = "Study Note",
        title = "Quick Revision",
        text =
          "Key reminder: Review chapter three summary points before tomorrow's session and export the audio clip as M4A for offline listening.",
        languageHint = "en",
      ),
    )

  init {
    seedDefaultVoicePresets()
  }

  private fun seedDefaultVoicePresets() {
    viewModelScope.launch(Dispatchers.IO) {
      if (voicePresetDao.count() == 0) {
        val defaults =
          listOf(
            VoicePresetEntity(
              id = "preset_amani",
              name = "Amani",
              traits = "Playful • Bright • Warm",
              baseVoiceId = null,
              languageTag = "en-US",
              languageLabel = "English / Swahili",
              speechRate = 1.0f,
              pitch = 1.06f,
              orbPaletteIndex = 0,
              isFavorite = true,
            ),
            VoicePresetEntity(
              id = "preset_jarnathan",
              name = "Jarnathan",
              traits = "Confident • Versatile • Clear",
              baseVoiceId = null,
              languageTag = "en-US",
              languageLabel = "Conversational",
              speechRate = 1.0f,
              pitch = 0.96f,
              orbPaletteIndex = 1,
            ),
            VoicePresetEntity(
              id = "preset_neema",
              name = "Neema",
              traits = "Friendly • Comforting • Soft",
              baseVoiceId = null,
              languageTag = "sw",
              languageLabel = "Swahili Friendly",
              speechRate = 0.94f,
              pitch = 1.04f,
              orbPaletteIndex = 2,
            ),
            VoicePresetEntity(
              id = "preset_mosi",
              name = "Mosi",
              traits = "Deep • Steady • Narrator",
              baseVoiceId = null,
              languageTag = "en-GB",
              languageLabel = "Narrative Story",
              speechRate = 0.92f,
              pitch = 0.82f,
              orbPaletteIndex = 3,
            ),
            VoicePresetEntity(
              id = "preset_zuri",
              name = "Zuri",
              traits = "Crisp • Energetic • Fast",
              baseVoiceId = null,
              languageTag = "en-US",
              languageLabel = "Podcast & Reels",
              speechRate = 1.18f,
              pitch = 1.10f,
              orbPaletteIndex = 4,
            ),
            VoicePresetEntity(
              id = "preset_baraka",
              name = "Baraka",
              traits = "Calm • Newsroom • Authoritative",
              baseVoiceId = null,
              languageTag = "en-US",
              languageLabel = "Broadcast",
              speechRate = 1.02f,
              pitch = 0.88f,
              orbPaletteIndex = 5,
            ),
          )
        voicePresetDao.insertAll(defaults)
      }
    }
  }

  fun selectTab(tab: AppTab) {
    _uiState.update { it.copy(currentTab = tab) }
  }

  fun updateInputText(text: String) {
    _uiState.update { it.copy(inputText = text) }
  }

  fun updateClipTitle(title: String) {
    _uiState.update { it.copy(clipTitle = title) }
  }

  fun setFullStudioSheetVisible(visible: Boolean) {
    _uiState.update { it.copy(showFullStudioSheet = visible) }
  }

  fun openSwahiliQuickMode() {
    val swPreset =
      voicePresets.value.firstOrNull { it.languageTag.startsWith("sw", ignoreCase = true) }
    if (swPreset != null) {
      selectVoicePreset(swPreset)
    }
    val swahiliVoice =
      availableVoices.value.firstOrNull { it.languageTag.lowercase().startsWith("sw") }
    if (swahiliVoice != null) {
      selectSystemVoice(swahiliVoice)
    }
    if (_uiState.value.inputText.isBlank()) {
      _uiState.update {
        it.copy(
          inputText = quickPresets.first().text,
          clipTitle = quickPresets.first().title,
          showFullStudioSheet = true,
        )
      }
    } else {
      _uiState.update { it.copy(showFullStudioSheet = true) }
    }
  }

  fun applyQuickPreset(preset: QuickPreset) {
    _uiState.update {
      it.copy(
        inputText = preset.text,
        clipTitle = preset.title,
      )
    }
    val matchingVoice =
      availableVoices.value.firstOrNull {
        it.languageTag.lowercase().startsWith(preset.languageHint)
      }
    if (matchingVoice != null) {
      selectSystemVoice(matchingVoice)
    }
  }

  fun clearEditor() {
    ttsManager.stopPreview()
    _uiState.update { it.copy(inputText = "", clipTitle = "") }
  }

  fun cycleTheme() {
    val current = userPreferences.value.themePreference
    val next =
      when (current) {
        ThemePreference.DARK -> ThemePreference.LIGHT
        ThemePreference.LIGHT -> ThemePreference.SYSTEM
        ThemePreference.SYSTEM -> ThemePreference.DARK
      }
    viewModelScope.launch { prefsRepo.setThemePreference(next) }
  }

  fun setThemePreference(theme: ThemePreference) {
    viewModelScope.launch { prefsRepo.setThemePreference(theme) }
  }

  fun setSpeechRate(rate: Float) {
    viewModelScope.launch { prefsRepo.setSpeechRate(rate) }
  }

  fun setPitch(pitch: Float) {
    viewModelScope.launch { prefsRepo.setPitch(pitch) }
  }

  fun resetVoiceTuning() {
    viewModelScope.launch {
      prefsRepo.setSpeechRate(1.0f)
      prefsRepo.setPitch(1.0f)
    }
  }

  fun selectVoicePreset(preset: VoicePresetEntity) {
    _uiState.update { it.copy(activePresetId = preset.id) }
    viewModelScope.launch {
      prefsRepo.setSpeechRate(preset.speechRate)
      prefsRepo.setPitch(preset.pitch)
      if (!preset.baseVoiceId.isNullOrBlank()) {
        prefsRepo.setSelectedVoice(preset.baseVoiceId, preset.languageTag)
      } else {
        val matching =
          availableVoices.value.firstOrNull {
            it.languageTag.lowercase().startsWith(preset.languageTag.lowercase().take(2))
          }
        if (matching != null) {
          prefsRepo.setSelectedVoice(matching.id, matching.languageTag)
        }
      }
    }
  }

  fun selectSystemVoice(voice: TtsVoiceOption) {
    _uiState.update { it.copy(activePresetId = "") }
    viewModelScope.launch { prefsRepo.setSelectedVoice(voice.id, voice.languageTag) }
  }

  fun togglePresetFavorite(preset: VoicePresetEntity) {
    viewModelScope.launch(Dispatchers.IO) {
      voicePresetDao.updateFavorite(preset.id, !preset.isFavorite)
    }
  }

  fun setCreatePresetDialogVisible(visible: Boolean) {
    _uiState.update { it.copy(showCreatePresetDialog = visible) }
  }

  fun createCustomVoicePreset(
    name: String,
    traits: String,
    baseVoice: TtsVoiceOption?,
    rate: Float,
    pitch: Float,
    orbIndex: Int,
  ) {
    val cleanName = name.trim().ifEmpty { "Custom Voice" }
    val cleanTraits = traits.trim().ifEmpty { "Custom • Offline • Tuned" }
    val preset =
      VoicePresetEntity(
        id = "custom_${UUID.randomUUID()}",
        name = cleanName,
        traits = cleanTraits,
        baseVoiceId = baseVoice?.id,
        languageTag = baseVoice?.languageTag ?: "en-US",
        languageLabel = baseVoice?.languageLabel ?: "Custom Voice",
        speechRate = rate,
        pitch = pitch,
        orbPaletteIndex = orbIndex,
        isFavorite = true,
        isCustom = true,
      )
    viewModelScope.launch(Dispatchers.IO) {
      voicePresetDao.insert(preset)
      withContext(Dispatchers.Main) {
        selectVoicePreset(preset)
        _uiState.update { it.copy(showCreatePresetDialog = false) }
        emitMessage("Voice preset '$cleanName' saved!")
      }
    }
  }

  fun deleteCustomPreset(preset: VoicePresetEntity) {
    if (!preset.isCustom) return
    viewModelScope.launch(Dispatchers.IO) {
      voicePresetDao.deleteCustomById(preset.id)
      if (_uiState.value.activePresetId == preset.id) {
        _uiState.update { it.copy(activePresetId = "preset_amani") }
      }
    }
  }

  fun setVoiceTuningSheetVisible(visible: Boolean) {
    _uiState.update { it.copy(showVoiceTuningSheet = visible) }
  }

  fun setVoiceSearchQuery(query: String) {
    _uiState.update { it.copy(voiceSearchQuery = query) }
  }

  fun requestOpenTextFile() {
    viewModelScope.launch { _events.emit(SautiPapEvent.LaunchOpenTextFile) }
  }

  fun importTextFromUri(uri: Uri) {
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()
              ?.use { it.readText() }
              ?.trim()
              .orEmpty()
          }
        }
      result.fold(
        onSuccess = { content ->
          if (content.isBlank()) {
            emitMessage("Selected file is empty.")
          } else {
            _uiState.update {
              it.copy(
                inputText = content.take(12000),
                showFullStudioSheet = true,
              )
            }
            emitMessage("Loaded text (${content.length} chars) into Studio.")
          }
        },
        onFailure = {
          emitMessage("Unable to read text file.")
        },
      )
    }
  }

  fun togglePreviewSpeak() {
    if (isSpeakingPreview.value) {
      ttsManager.stopPreview()
      return
    }
    val text = _uiState.value.inputText.trim()
    if (text.isEmpty()) {
      emitMessage("Write something first to preview.")
      return
    }
    audioPlayer.pause()
    val prefs = userPreferences.value
    ttsManager.speakPreview(
      text = text,
      voiceOption = selectedVoice.value,
      speechRate = prefs.speechRate,
      pitch = prefs.pitch,
    ) { ok ->
      if (!ok) {
        emitMessage("Could not preview speech. Check device TTS voice settings.")
      }
    }
  }

  fun generateAndSaveOffline(autoPlay: Boolean = true) {
    val state = _uiState.value
    if (state.isSynthesizing) return
    val text = state.inputText.trim()
    if (text.isEmpty()) {
      emitMessage("Please enter text to convert to speech.")
      return
    }

    ttsManager.stopPreview()
    _uiState.update { it.copy(isSynthesizing = true) }

    val prefs = userPreferences.value
    val voice = selectedVoice.value
    val voiceSummary = activeVoiceSummary.value
    val resolvedTitle =
      state.clipTitle.trim().ifEmpty {
        text
          .lineSequence()
          .firstOrNull { it.isNotBlank() }
          ?.trim()
          ?.take(42)
          ?.let { if (text.length > 42) "$it…" else it } ?: "Audio Clip"
      }

    viewModelScope.launch {
      val synthResult =
        ttsManager.synthesizeToOfflineFile(
          text = text,
          voiceOption = voice,
          speechRate = prefs.speechRate,
          pitch = prefs.pitch,
        )

      synthResult.fold(
        onSuccess = { audio ->
          val entity =
            ConversionEntity(
              title = resolvedTitle,
              text = text,
              languageTag = voice?.languageTag ?: voiceSummary.languageTag,
              languageLabel = voice?.languageLabel ?: voiceSummary.displayName,
              voiceName = voiceSummary.displayName,
              speechRate = prefs.speechRate,
              pitch = prefs.pitch,
              filePath = audio.filePath,
              durationMs = audio.durationMs,
              fileSizeBytes = audio.fileSizeBytes,
              createdAt = System.currentTimeMillis(),
            )
          val insertedId = conversionRepo.saveConversion(entity)
          val savedEntity = entity.copy(id = insertedId)
          _uiState.update {
            it.copy(
              isSynthesizing = false,
              lastGeneratedClip = savedEntity,
              showFullStudioSheet = false,
            )
          }
          if (autoPlay) {
            audioPlayer.play(savedEntity)
          }
          emitMessage("Saved offline! Playing now.")
        },
        onFailure = { error ->
          _uiState.update { it.copy(isSynthesizing = false) }
          emitMessage(error.localizedMessage ?: "Failed to generate offline audio.")
        },
      )
    }
  }

  fun togglePlayPause(item: ConversionEntity) {
    ttsManager.stopPreview()
    audioPlayer.togglePlayPause(item)
  }

  fun seekTo(positionMs: Long) {
    audioPlayer.seekTo(positionMs)
  }

  fun cyclePlaybackSpeed() {
    audioPlayer.cyclePlaybackSpeed()
  }

  fun stopPlayback() {
    audioPlayer.stop()
  }

  fun setSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun setHistoryFilter(filter: HistoryFilter) {
    _uiState.update { it.copy(historyFilter = filter) }
  }

  fun toggleFavorite(item: ConversionEntity) {
    viewModelScope.launch {
      conversionRepo.toggleFavorite(item)
      if (_uiState.value.lastGeneratedClip?.id == item.id) {
        _uiState.update {
          it.copy(lastGeneratedClip = item.copy(isFavorite = !item.isFavorite))
        }
      }
    }
  }

  fun openRenameDialog(item: ConversionEntity?) {
    _uiState.update { it.copy(renameDialogClip = item) }
  }

  fun renameClip(id: Long, newTitle: String) {
    viewModelScope.launch {
      conversionRepo.renameConversion(id, newTitle)
      _uiState.update { state ->
        val updatedLast =
          if (state.lastGeneratedClip?.id == id) {
            state.lastGeneratedClip.copy(title = newTitle.trim())
          } else {
            state.lastGeneratedClip
          }
        state.copy(renameDialogClip = null, lastGeneratedClip = updatedLast)
      }
    }
  }

  fun loadClipIntoStudio(item: ConversionEntity) {
    _uiState.update {
      it.copy(
        currentTab = AppTab.HOME,
        inputText = item.text,
        clipTitle = item.title,
        showFullStudioSheet = true,
      )
    }
  }

  fun deleteClip(item: ConversionEntity) {
    audioPlayer.stopIfPlaying(item.id)
    viewModelScope.launch {
      conversionRepo.deleteConversion(item)
      _uiState.update { state ->
        val clearedLast =
          if (state.lastGeneratedClip?.id == item.id) null else state.lastGeneratedClip
        state.copy(lastGeneratedClip = clearedLast)
      }
      emitMessage("Clip removed from local storage.")
    }
  }

  fun setClearHistoryDialogVisible(visible: Boolean) {
    _uiState.update { it.copy(showClearHistoryDialog = visible) }
  }

  fun clearAllHistory() {
    audioPlayer.stop()
    val items = allConversions.value
    viewModelScope.launch {
      conversionRepo.clearAll(items)
      _uiState.update {
        it.copy(
          showClearHistoryDialog = false,
          lastGeneratedClip = null,
        )
      }
      emitMessage("All offline clips cleared.")
    }
  }

  fun openExportSheet(clip: ConversionEntity) {
    _uiState.update { it.copy(exportSheetClip = clip) }
  }

  fun openExportForLatest() {
    val latest = _uiState.value.lastGeneratedClip ?: allConversions.value.firstOrNull()
    if (latest != null) {
      openExportSheet(latest)
    } else {
      _uiState.update { it.copy(showFullStudioSheet = true) }
      emitMessage("Create an audio clip first, then export in any format.")
    }
  }

  fun dismissExportSheet() {
    _uiState.update { it.copy(exportSheetClip = null) }
  }

  fun isExportFormatSupported(format: AudioExportFormat): Boolean {
    return audioExporter.isFormatSupported(format)
  }

  fun setDefaultExportFormat(format: AudioExportFormat) {
    viewModelScope.launch { prefsRepo.setDefaultExportFormat(format) }
  }

  fun saveToDeviceDownloads(clip: ConversionEntity, format: AudioExportFormat) {
    if (_uiState.value.isExporting) return
    _uiState.update { it.copy(isExporting = true) }
    viewModelScope.launch {
      prefsRepo.setDefaultExportFormat(format)
      val result =
        audioExporter.saveToDeviceDownloads(
          sourceWav = File(clip.filePath),
          rawTitle = clip.title,
          format = format,
        )
      _uiState.update { it.copy(isExporting = false) }
      result.fold(
        onSuccess = { outcome ->
          when (outcome) {
            is DownloadSaveOutcome.SavedToDownloads -> {
              _uiState.update { it.copy(exportSheetClip = null) }
              emitMessage("Downloaded ${format.displayName} to ${outcome.displayPath}")
            }
            DownloadSaveOutcome.RequiresSystemPicker -> {
              val suggested = "${audioExporter.sanitizeFileName(clip.title)}.${format.extension}"
              _events.emit(SautiPapEvent.LaunchCreateDocument(clip, format, suggested))
            }
          }
        },
        onFailure = { error ->
          emitMessage(error.localizedMessage ?: "Export failed.")
        },
      )
    }
  }

  fun requestCustomSaveLocation(clip: ConversionEntity, format: AudioExportFormat) {
    viewModelScope.launch {
      prefsRepo.setDefaultExportFormat(format)
      val suggested = "${audioExporter.sanitizeFileName(clip.title)}.${format.extension}"
      _events.emit(SautiPapEvent.LaunchCreateDocument(clip, format, suggested))
    }
  }

  fun completeSafExport(clip: ConversionEntity, format: AudioExportFormat, uri: Uri) {
    _uiState.update { it.copy(isExporting = true) }
    viewModelScope.launch {
      val result =
        audioExporter.exportToSafUri(
          sourceWav = File(clip.filePath),
          targetUri = uri,
          format = format,
        )
      _uiState.update { it.copy(isExporting = false, exportSheetClip = null) }
      result.fold(
        onSuccess = { bytes ->
          emitMessage("Saved ${format.displayName} (${formatBytes(bytes)})")
        },
        onFailure = { error ->
          emitMessage(error.localizedMessage ?: "Could not export audio.")
        },
      )
    }
  }

  fun shareExportedAudio(clip: ConversionEntity, format: AudioExportFormat) {
    if (_uiState.value.isExporting) return
    _uiState.update { it.copy(isExporting = true) }
    viewModelScope.launch {
      prefsRepo.setDefaultExportFormat(format)
      val result =
        audioExporter.prepareShareFile(
          sourceWav = File(clip.filePath),
          rawTitle = clip.title,
          format = format,
        )
      _uiState.update { it.copy(isExporting = false) }
      result.fold(
        onSuccess = { (uri, mime) ->
          _uiState.update { it.copy(exportSheetClip = null) }
          _events.emit(SautiPapEvent.LaunchShareAudio(uri, mime, clip.title))
        },
        onFailure = { error ->
          emitMessage(error.localizedMessage ?: "Could not prepare audio for sharing.")
        },
      )
    }
  }

  fun emitMessage(message: String) {
    viewModelScope.launch { _events.emit(SautiPapEvent.ShowMessage(message)) }
  }

  override fun onCleared() {
    super.onCleared()
    ttsManager.shutdown()
    audioPlayer.release()
  }
}

fun formatDuration(ms: Long): String {
  val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
  val minutes = totalSeconds / 60L
  val seconds = totalSeconds % 60L
  return "%d:%02d".format(minutes, seconds)
}

fun formatBytes(bytes: Long): String {
  return when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
  }
}
