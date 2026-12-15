package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AudioExportFormat
import com.example.data.local.ConversionEntity
import com.example.ui.components.ClearHistoryConfirmDialog
import com.example.ui.components.CreateVoicePresetDialog
import com.example.ui.components.ExportAudioBottomSheet
import com.example.ui.components.FullStudioBottomSheet
import com.example.ui.components.MiniOfflinePlayerBar
import com.example.ui.components.RenameClipDialog
import com.example.ui.components.VoiceSettingsBottomSheet
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.VoicesScreen
import com.example.ui.theme.SautiPapTheme

@Composable
fun SautiPapApp(viewModel: SautiPapViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
  val ttsInitState by viewModel.ttsInitState.collectAsStateWithLifecycle()
  val availableVoices by viewModel.availableVoices.collectAsStateWithLifecycle()
  val voicePresets by viewModel.voicePresets.collectAsStateWithLifecycle()
  val selectedVoice by viewModel.selectedVoice.collectAsStateWithLifecycle()
  val activeVoice by viewModel.activeVoiceSummary.collectAsStateWithLifecycle()
  val isSpeakingPreview by viewModel.isSpeakingPreview.collectAsStateWithLifecycle()
  val previewProgress by viewModel.previewProgress.collectAsStateWithLifecycle()
  val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
  val allConversions by viewModel.allConversions.collectAsStateWithLifecycle()
  val filteredConversions by viewModel.filteredConversions.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  var pendingSafClip by remember { mutableStateOf<Pair<ConversionEntity, AudioExportFormat>?>(null) }

  val createDocumentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
      val pending = pendingSafClip
      pendingSafClip = null
      if (uri != null && pending != null) {
        viewModel.completeSafExport(pending.first, pending.second, uri)
      }
    }

  val openTextDocumentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      if (uri != null) {
        viewModel.importTextFromUri(uri)
      }
    }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is SautiPapEvent.ShowMessage -> {
          snackbarHostState.showSnackbar(event.message)
        }
        is SautiPapEvent.LaunchCreateDocument -> {
          pendingSafClip = event.clip to event.format
          createDocumentLauncher.launch(event.suggestedFileName)
        }
        is SautiPapEvent.LaunchShareAudio -> {
          val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
              type = event.mimeType
              putExtra(Intent.EXTRA_STREAM, event.uri)
              putExtra(Intent.EXTRA_SUBJECT, event.title)
              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
          context.startActivity(Intent.createChooser(shareIntent, "Share Audio"))
        }
        SautiPapEvent.LaunchOpenTextFile -> {
          openTextDocumentLauncher.launch(arrayOf("text/plain", "text/*"))
        }
      }
    }
  }

  LaunchedEffect(playbackState.errorMessage) {
    val err = playbackState.errorMessage
    if (!err.isNullOrBlank()) {
      snackbarHostState.showSnackbar(err)
    }
  }

  if (uiState.currentTab != AppTab.HOME) {
    BackHandler { viewModel.selectTab(AppTab.HOME) }
  }

  val activeClipForMiniPlayer =
    remember(playbackState.activeItemId, allConversions) {
      allConversions.firstOrNull { it.id == playbackState.activeItemId }
    }

  val totalStorageBytes = remember(allConversions) { allConversions.sumOf { it.fileSizeBytes } }

  SautiPapTheme(themePreference = userPreferences.themePreference) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavigationRail = maxWidth >= 600.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          Column(modifier = Modifier.fillMaxWidth()) {
            MiniOfflinePlayerBar(
              playbackState = playbackState,
              onTogglePlayPause = {
                activeClipForMiniPlayer?.let { viewModel.togglePlayPause(it) }
              },
              onSeekTo = viewModel::seekTo,
              onCycleSpeed = viewModel::cyclePlaybackSpeed,
              onExportCurrent = {
                activeClipForMiniPlayer?.let { viewModel.openExportSheet(it) }
              },
              onClose = viewModel::stopPlayback,
            )

            if (!useNavigationRail) {
              NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              ) {
                NavigationBarItem(
                  selected = uiState.currentTab == AppTab.HOME,
                  onClick = { viewModel.selectTab(AppTab.HOME) },
                  icon = {
                    Icon(
                      imageVector =
                        if (uiState.currentTab == AppTab.HOME) Icons.Rounded.Home
                        else Icons.Outlined.Home,
                      contentDescription = "Home",
                    )
                  },
                  label = { Text("Home") },
                  modifier = Modifier.testTag("nav_home"),
                )
                NavigationBarItem(
                  selected = uiState.currentTab == AppTab.VOICES,
                  onClick = { viewModel.selectTab(AppTab.VOICES) },
                  icon = {
                    Icon(
                      imageVector =
                        if (uiState.currentTab == AppTab.VOICES) Icons.Rounded.RecordVoiceOver
                        else Icons.Outlined.RecordVoiceOver,
                      contentDescription = "Voices",
                    )
                  },
                  label = { Text("Voices") },
                  modifier = Modifier.testTag("nav_voices"),
                )
                NavigationBarItem(
                  selected = uiState.currentTab == AppTab.LIBRARY,
                  onClick = { viewModel.selectTab(AppTab.LIBRARY) },
                  icon = {
                    BadgedBox(
                      badge = {
                        if (allConversions.isNotEmpty()) {
                          Badge { Text("${allConversions.size}") }
                        }
                      }
                    ) {
                      Icon(
                        imageVector =
                          if (uiState.currentTab == AppTab.LIBRARY) Icons.Rounded.LibraryMusic
                          else Icons.Outlined.LibraryMusic,
                        contentDescription = "Library",
                      )
                    }
                  },
                  label = { Text("Library") },
                  modifier = Modifier.testTag("nav_library"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (useNavigationRail) {
            NavigationRail(
              modifier = Modifier.fillMaxHeight(),
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
              NavigationRailItem(
                selected = uiState.currentTab == AppTab.HOME,
                onClick = { viewModel.selectTab(AppTab.HOME) },
                icon = {
                  Icon(
                    imageVector =
                      if (uiState.currentTab == AppTab.HOME) Icons.Rounded.Home
                      else Icons.Outlined.Home,
                    contentDescription = "Home",
                  )
                },
                label = { Text("Home") },
                modifier = Modifier.testTag("rail_home"),
              )
              NavigationRailItem(
                selected = uiState.currentTab == AppTab.VOICES,
                onClick = { viewModel.selectTab(AppTab.VOICES) },
                icon = {
                  Icon(
                    imageVector =
                      if (uiState.currentTab == AppTab.VOICES) Icons.Rounded.RecordVoiceOver
                      else Icons.Outlined.RecordVoiceOver,
                    contentDescription = "Voices",
                  )
                },
                label = { Text("Voices") },
                modifier = Modifier.testTag("rail_voices"),
              )
              NavigationRailItem(
                selected = uiState.currentTab == AppTab.LIBRARY,
                onClick = { viewModel.selectTab(AppTab.LIBRARY) },
                icon = {
                  BadgedBox(
                    badge = {
                      if (allConversions.isNotEmpty()) {
                        Badge { Text("${allConversions.size}") }
                      }
                    }
                  ) {
                    Icon(
                      imageVector =
                        if (uiState.currentTab == AppTab.LIBRARY) Icons.Rounded.LibraryMusic
                        else Icons.Outlined.LibraryMusic,
                      contentDescription = "Library",
                    )
                  }
                },
                label = { Text("Library") },
                modifier = Modifier.testTag("rail_library"),
              )
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            when (uiState.currentTab) {
              AppTab.HOME -> {
                HomeScreen(
                  uiState = uiState,
                  userPreferences = userPreferences,
                  ttsInitState = ttsInitState,
                  activeVoice = activeVoice,
                  isSpeakingPreview = isSpeakingPreview,
                  playbackState = playbackState,
                  recentClips = allConversions,
                  onCycleTheme = viewModel::cycleTheme,
                  onInputTextChange = viewModel::updateInputText,
                  onOpenFullStudio = { viewModel.setFullStudioSheetVisible(true) },
                  onOpenSwahiliMode = viewModel::openSwahiliQuickMode,
                  onOpenVoicesTab = { viewModel.selectTab(AppTab.VOICES) },
                  onOpenCreateVoice = { viewModel.setCreatePresetDialogVisible(true) },
                  onOpenLibraryTab = { viewModel.selectTab(AppTab.LIBRARY) },
                  onOpenExportLatest = viewModel::openExportForLatest,
                  onImportTextFile = viewModel::requestOpenTextFile,
                  onOpenVoiceTuning = { viewModel.setVoiceTuningSheetVisible(true) },
                  onTogglePreview = viewModel::togglePreviewSpeak,
                  onQuickGenerateAndPlay = { viewModel.generateAndSaveOffline(autoPlay = true) },
                  onPlayPauseClip = viewModel::togglePlayPause,
                  onExportClip = viewModel::openExportSheet,
                )
              }
              AppTab.VOICES -> {
                VoicesScreen(
                  voicePresets = voicePresets,
                  systemVoices = availableVoices,
                  activePresetId = uiState.activePresetId,
                  selectedSystemVoiceId = selectedVoice?.id,
                  searchQuery = uiState.voiceSearchQuery,
                  onSearchQueryChange = viewModel::setVoiceSearchQuery,
                  onOpenCreatePreset = { viewModel.setCreatePresetDialogVisible(true) },
                  onSelectPreset = { preset ->
                    viewModel.selectVoicePreset(preset)
                    viewModel.emitMessage("Selected ${preset.name}")
                  },
                  onTogglePresetFavorite = viewModel::togglePresetFavorite,
                  onDeleteCustomPreset = viewModel::deleteCustomPreset,
                  onSelectSystemVoice = { voice ->
                    viewModel.selectSystemVoice(voice)
                    viewModel.emitMessage("Selected ${voice.displayName}")
                  },
                )
              }
              AppTab.LIBRARY -> {
                HistoryScreen(
                  allCount = allConversions.size,
                  totalStorageBytes = totalStorageBytes,
                  filteredItems = filteredConversions,
                  searchQuery = uiState.searchQuery,
                  activeFilter = uiState.historyFilter,
                  playbackState = playbackState,
                  onSearchQueryChange = viewModel::setSearchQuery,
                  onFilterChange = viewModel::setHistoryFilter,
                  onPlayPause = viewModel::togglePlayPause,
                  onToggleFavorite = viewModel::toggleFavorite,
                  onOpenExport = viewModel::openExportSheet,
                  onOpenRename = viewModel::openRenameDialog,
                  onLoadIntoStudio = viewModel::loadClipIntoStudio,
                  onDelete = viewModel::deleteClip,
                  onOpenClearAllDialog = { viewModel.setClearHistoryDialogVisible(true) },
                  onGoToStudio = {
                    viewModel.selectTab(AppTab.HOME)
                    viewModel.setFullStudioSheetVisible(true)
                  },
                )
              }
            }
          }
        }
      }

      if (uiState.showFullStudioSheet) {
        FullStudioBottomSheet(
          uiState = uiState,
          userPreferences = userPreferences,
          ttsInitState = ttsInitState,
          activeVoice = activeVoice,
          isSpeakingPreview = isSpeakingPreview,
          previewProgress = previewProgress,
          quickPresets = viewModel.quickPresets,
          onInputTextChange = viewModel::updateInputText,
          onClipTitleChange = viewModel::updateClipTitle,
          onApplyPreset = viewModel::applyQuickPreset,
          onClearEditor = viewModel::clearEditor,
          onImportTextFile = viewModel::requestOpenTextFile,
          onSelectSpeechRate = viewModel::setSpeechRate,
          onOpenVoiceBrowser = {
            viewModel.setFullStudioSheetVisible(false)
            viewModel.selectTab(AppTab.VOICES)
          },
          onTogglePreview = viewModel::togglePreviewSpeak,
          onGenerateAndSave = { viewModel.generateAndSaveOffline(autoPlay = true) },
          onDismiss = { viewModel.setFullStudioSheetVisible(false) },
        )
      }

      if (uiState.showVoiceTuningSheet) {
        VoiceSettingsBottomSheet(
          voices = availableVoices,
          selectedVoice = selectedVoice,
          speechRate = userPreferences.speechRate,
          pitch = userPreferences.pitch,
          themePreference = userPreferences.themePreference,
          onSelectVoice = viewModel::selectSystemVoice,
          onSpeechRateChange = viewModel::setSpeechRate,
          onPitchChange = viewModel::setPitch,
          onResetTuning = viewModel::resetVoiceTuning,
          onThemeChange = viewModel::setThemePreference,
          onDismiss = { viewModel.setVoiceTuningSheetVisible(false) },
        )
      }

      if (uiState.showCreatePresetDialog) {
        CreateVoicePresetDialog(
          systemVoices = availableVoices,
          defaultVoice = selectedVoice,
          onConfirm = viewModel::createCustomVoicePreset,
          onDismiss = { viewModel.setCreatePresetDialogVisible(false) },
        )
      }

      uiState.exportSheetClip?.let { exportClip ->
        ExportAudioBottomSheet(
          clip = exportClip,
          defaultFormat = userPreferences.defaultExportFormat,
          isExporting = uiState.isExporting,
          isFormatSupported = viewModel::isExportFormatSupported,
          onSelectDefaultFormat = viewModel::setDefaultExportFormat,
          onDownloadToPhone = { format -> viewModel.saveToDeviceDownloads(exportClip, format) },
          onSaveAsSaf = { format -> viewModel.requestCustomSaveLocation(exportClip, format) },
          onShareAudio = { format -> viewModel.shareExportedAudio(exportClip, format) },
          onDismiss = viewModel::dismissExportSheet,
        )
      }

      uiState.renameDialogClip?.let { clip ->
        RenameClipDialog(
          clip = clip,
          onConfirm = { newTitle -> viewModel.renameClip(clip.id, newTitle) },
          onDismiss = { viewModel.openRenameDialog(null) },
        )
      }

      if (uiState.showClearHistoryDialog) {
        ClearHistoryConfirmDialog(
          onConfirm = viewModel::clearAllHistory,
          onDismiss = { viewModel.setClearHistoryDialogVisible(false) },
        )
      }
    }
  }
}
