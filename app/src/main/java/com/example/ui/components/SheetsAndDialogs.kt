package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.TtsInitState
import com.example.audio.TtsVoiceOption
import com.example.data.local.AudioExportFormat
import com.example.data.local.ConversionEntity
import com.example.data.local.ThemePreference
import com.example.data.local.UserPreferences
import com.example.ui.ActiveVoiceSummary
import com.example.ui.QuickPreset
import com.example.ui.StudioUiState
import com.example.ui.formatDuration
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullStudioBottomSheet(
  uiState: StudioUiState,
  userPreferences: UserPreferences,
  ttsInitState: TtsInitState,
  activeVoice: ActiveVoiceSummary,
  isSpeakingPreview: Boolean,
  previewProgress: Float,
  quickPresets: List<QuickPreset>,
  onInputTextChange: (String) -> Unit,
  onClipTitleChange: (String) -> Unit,
  onApplyPreset: (QuickPreset) -> Unit,
  onClearEditor: () -> Unit,
  onImportTextFile: () -> Unit,
  onSelectSpeechRate: (Float) -> Unit,
  onOpenVoiceBrowser: () -> Unit,
  onTogglePreview: () -> Unit,
  onGenerateAndSave: () -> Unit,
  onDismiss: () -> Unit,
) {
  val clipboardManager = LocalClipboardManager.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "TTS Studio",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Unlimited free offline voice conversion",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Surface(
          modifier =
            Modifier.clip(RoundedCornerShape(50))
              .clickable(onClick = onOpenVoiceBrowser)
              .testTag("studio_sheet_voice_chip"),
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            VoiceOrb(paletteIndex = activeVoice.orbPaletteIndex, size = 20.dp)
            Text(activeVoice.displayName, style = MaterialTheme.typography.labelMedium)
          }
        }
      }

      // Quick Presets Row
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.tertiary,
          modifier = Modifier.size(16.dp),
        )
        quickPresets.forEachIndexed { idx, preset ->
          FilterChip(
            selected = false,
            onClick = { onApplyPreset(preset) },
            label = { Text(preset.label, style = MaterialTheme.typography.labelMedium) },
            modifier = Modifier.testTag("studio_preset_$idx"),
            shape = RoundedCornerShape(50),
          )
        }
      }

      OutlinedTextField(
        value = uiState.clipTitle,
        onValueChange = onClipTitleChange,
        label = { Text(stringResource(R.string.title_input_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("studio_clip_title_input"),
        shape = RoundedCornerShape(14.dp),
      )

      OutlinedTextField(
        value = uiState.inputText,
        onValueChange = onInputTextChange,
        placeholder = { Text(stringResource(R.string.text_input_placeholder)) },
        minLines = 5,
        maxLines = 9,
        modifier = Modifier.fillMaxWidth().testTag("studio_text_input"),
        shape = RoundedCornerShape(16.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
          ),
      )

      val trimmed = uiState.inputText.trim()
      val wordCount =
        if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
      val estSeconds =
        ((wordCount / 2.4f) / userPreferences.speechRate).toInt().coerceAtLeast(
          if (trimmed.isEmpty()) 0 else 1
        )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${trimmed.length} chars • ~$estSeconds s",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TextButton(
            onClick = onImportTextFile,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Description,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(".TXT", style = MaterialTheme.typography.labelMedium)
          }

          TextButton(
            onClick = {
              val pasted = clipboardManager.getText()?.text
              if (!pasted.isNullOrBlank()) {
                onInputTextChange(pasted)
              }
            },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ContentPaste,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Paste", style = MaterialTheme.typography.labelMedium)
          }

          if (uiState.inputText.isNotEmpty()) {
            IconButton(onClick = onClearEditor) {
              Icon(
                imageVector = Icons.Rounded.Clear,
                contentDescription = "Clear text",
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Speed:",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        listOf(0.8f, 1.0f, 1.25f, 1.5f).forEach { speed ->
          val selected = abs(userPreferences.speechRate - speed) < 0.05f
          FilterChip(
            selected = selected,
            onClick = { onSelectSpeechRate(speed) },
            label = {
              Text("${"%.2g".format(speed)}x", style = MaterialTheme.typography.labelMedium)
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
            shape = RoundedCornerShape(50),
          )
        }
      }

      AnimatedVisibility(visible = isSpeakingPreview) {
        LinearProgressIndicator(
          progress = { previewProgress.coerceIn(0.05f, 1f) },
          modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
          color = MaterialTheme.colorScheme.secondary,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onTogglePreview,
          enabled =
            ttsInitState is TtsInitState.Ready &&
              (uiState.inputText.isNotBlank() || isSpeakingPreview),
          modifier = Modifier.weight(0.95f).height(52.dp).testTag("studio_preview_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Icon(
            imageVector = if (isSpeakingPreview) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(if (isSpeakingPreview) "Stop" else "Preview")
        }

        Button(
          onClick = onGenerateAndSave,
          enabled =
            ttsInitState is TtsInitState.Ready &&
              uiState.inputText.isNotBlank() &&
              !uiState.isSynthesizing,
          modifier = Modifier.weight(1.35f).height(52.dp).testTag("studio_generate_save_button"),
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          if (uiState.isSynthesizing) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.5.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.width(8.dp))
            Text("Generating…")
          } else {
            Icon(
              imageVector = Icons.Rounded.SaveAlt,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Save & Play")
          }
        }
      }
    }
  }
}

@Composable
fun CreateVoicePresetDialog(
  systemVoices: List<TtsVoiceOption>,
  defaultVoice: TtsVoiceOption?,
  onConfirm: (name: String, traits: String, baseVoice: TtsVoiceOption?, rate: Float, pitch: Float, orbIndex: Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var traits by remember { mutableStateOf("Warm • Conversational") }
  var rate by remember { mutableFloatStateOf(1.0f) }
  var pitch by remember { mutableFloatStateOf(1.0f) }
  var orbIndex by remember { mutableIntStateOf(4) }
  var chosenVoice by remember(defaultVoice) { mutableStateOf(defaultVoice ?: systemVoices.firstOrNull()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Voice Preset") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          (0..5).forEach { idx ->
            Box(
              modifier =
                Modifier.clip(CircleShape)
                  .clickable { orbIndex = idx }
                  .padding(2.dp),
              contentAlignment = Alignment.Center,
            ) {
              VoiceOrb(paletteIndex = idx, size = if (orbIndex == idx) 36.dp else 28.dp)
              if (orbIndex == idx) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Voice Name (e.g. Studio Host)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("create_preset_name"),
        )

        OutlinedTextField(
          value = traits,
          onValueChange = { traits = it },
          label = { Text("Style Tags") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        if (systemVoices.isNotEmpty()) {
          Text("Base Engine Voice", style = MaterialTheme.typography.labelMedium)
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            systemVoices.take(8).forEach { voice ->
              FilterChip(
                selected = chosenVoice?.id == voice.id,
                onClick = { chosenVoice = voice },
                label = { Text(voice.languageLabel, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        }

        Column {
          Text("Speed: ${"%.2f".format(rate)}x", style = MaterialTheme.typography.labelMedium)
          Slider(value = rate, onValueChange = { rate = it }, valueRange = 0.6f..1.8f)
        }

        Column {
          Text("Pitch: ${"%.2f".format(pitch)}x", style = MaterialTheme.typography.labelMedium)
          Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.6f..1.5f)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(name, traits, chosenVoice, rate, pitch, orbIndex) },
        enabled = name.isNotBlank(),
        modifier = Modifier.testTag("create_preset_save"),
      ) {
        Text("Create Free")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportAudioBottomSheet(
  clip: ConversionEntity,
  defaultFormat: AudioExportFormat,
  isExporting: Boolean,
  isFormatSupported: (AudioExportFormat) -> Boolean,
  onSelectDefaultFormat: (AudioExportFormat) -> Unit,
  onDownloadToPhone: (AudioExportFormat) -> Unit,
  onSaveAsSaf: (AudioExportFormat) -> Unit,
  onShareAudio: (AudioExportFormat) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedFormat by remember(clip.id) { mutableStateOf(defaultFormat) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Export Audio",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${clip.title} • ${formatDuration(clip.durationMs)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AudioExportFormat.entries.forEach { format ->
          val supported = isFormatSupported(format)
          val isSelected = selectedFormat == format
          OutlinedCard(
            modifier =
              Modifier.fillMaxWidth()
                .testTag("export_format_${format.extension}")
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = supported && !isExporting) {
                  selectedFormat = format
                  onSelectDefaultFormat(format)
                },
            shape = RoundedCornerShape(16.dp),
            colors =
              CardDefaults.outlinedCardColors(
                containerColor =
                  if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                  else MaterialTheme.colorScheme.surfaceContainerLow
              ),
            border =
              BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant,
              ),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.AudioFile,
                contentDescription = null,
                tint =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = format.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color =
                      if (supported) MaterialTheme.colorScheme.onSurface
                      else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                  )
                  Surface(
                    shape = RoundedCornerShape(50),
                    color =
                      if (isSelected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.surfaceContainerHigh,
                  ) {
                    Text(
                      text = if (supported) format.qualityBadge else "Android 10+",
                      style = MaterialTheme.typography.labelSmall,
                      color =
                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
                Text(
                  text = format.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Selected",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }

      Button(
        onClick = { onDownloadToPhone(selectedFormat) },
        enabled = !isExporting,
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("export_download_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        if (isExporting) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.5.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(Modifier.width(8.dp))
          Text("Encoding ${selectedFormat.extension.uppercase()}…")
        } else {
          Icon(imageVector = Icons.Rounded.Download, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Download to Phone (${selectedFormat.extension.uppercase()})")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = { onSaveAsSaf(selectedFormat) },
          enabled = !isExporting,
          modifier = Modifier.weight(1f).height(48.dp).testTag("export_save_as_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.FolderOpen,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Save As…")
        }

        OutlinedButton(
          onClick = { onShareAudio(selectedFormat) },
          enabled = !isExporting,
          modifier = Modifier.weight(1f).height(48.dp).testTag("export_share_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Share")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSettingsBottomSheet(
  voices: List<TtsVoiceOption>,
  selectedVoice: TtsVoiceOption?,
  speechRate: Float,
  pitch: Float,
  themePreference: ThemePreference,
  onSelectVoice: (TtsVoiceOption) -> Unit,
  onSpeechRateChange: (Float) -> Unit,
  onPitchChange: (Float) -> Unit,
  onResetTuning: () -> Unit,
  onThemeChange: (ThemePreference) -> Unit,
  onDismiss: () -> Unit,
) {
  var voiceQuery by remember { mutableStateOf("") }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val filteredVoices =
    remember(voices, voiceQuery) {
      val q = voiceQuery.trim().lowercase()
      if (q.isEmpty()) voices
      else
        voices.filter {
          it.displayName.lowercase().contains(q) || it.languageLabel.lowercase().contains(q)
        }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Voice & Studio Tuning",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        TextButton(onClick = onResetTuning, modifier = Modifier.testTag("reset_voice_tuning")) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text("Reset")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Appearance", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ThemePreference.entries.forEach { pref ->
            val selected = pref == themePreference
            Surface(
              modifier =
                Modifier.clip(RoundedCornerShape(50))
                  .clickable { onThemeChange(pref) }
                  .testTag("sheet_theme_${pref.name.lowercase()}"),
              shape = RoundedCornerShape(50),
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
              Text(
                text = pref.label,
                style = MaterialTheme.typography.labelMedium,
                color =
                  if (selected) MaterialTheme.colorScheme.onPrimary
                  else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
        }
      }

      Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Speech Rate", style = MaterialTheme.typography.titleSmall)
          Text(
            text = "${"%.2f".format(speechRate)}x",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Slider(
          value = speechRate,
          onValueChange = onSpeechRateChange,
          valueRange = 0.5f..2.0f,
          modifier = Modifier.testTag("speech_rate_slider"),
        )
      }

      Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Voice Pitch", style = MaterialTheme.typography.titleSmall)
          Text(
            text = "${"%.2f".format(pitch)}x",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
        Slider(
          value = pitch,
          onValueChange = onPitchChange,
          valueRange = 0.6f..1.5f,
          modifier = Modifier.testTag("voice_pitch_slider"),
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      OutlinedTextField(
        value = voiceQuery,
        onValueChange = { voiceQuery = it },
        placeholder = { Text("Filter voices (Swahili, English, French…)") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("voice_search_input"),
      )

      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filteredVoices, key = { it.id }) { voice ->
          val isSelected = selectedVoice?.id == voice.id
          OutlinedCard(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  onSelectVoice(voice)
                  onDismiss()
                },
            shape = RoundedCornerShape(14.dp),
            colors =
              CardDefaults.outlinedCardColors(
                containerColor =
                  if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                  else MaterialTheme.colorScheme.surfaceContainerLow
              ),
            border =
              BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color =
                  if (isSelected) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.outlineVariant,
              ),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = voice.displayName,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (voice.isOffline) {
                    Icon(
                      imageVector = Icons.Rounded.OfflineBolt,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.secondary,
                      modifier = Modifier.size(13.dp),
                    )
                    Text(
                      text = "Offline",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.secondary,
                    )
                  }
                  Text(
                    text = "${voice.languageTag} • ${voice.qualityLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Selected voice",
                  tint = MaterialTheme.colorScheme.secondary,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun RenameClipDialog(
  clip: ConversionEntity,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var titleText by remember(clip.id) { mutableStateOf(clip.title) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Rename Audio Clip") },
    text = {
      OutlinedTextField(
        value = titleText,
        onValueChange = { titleText = it },
        singleLine = true,
        label = { Text("Clip Title") },
        modifier = Modifier.fillMaxWidth().testTag("rename_clip_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(titleText) },
        enabled = titleText.isNotBlank(),
        modifier = Modifier.testTag("rename_clip_confirm"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun ClearHistoryConfirmDialog(
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Clear Offline Library?") },
    text = {
      Text(
        "This removes all saved clips and their local audio files from SautiPap. Files already exported to Downloads will remain."
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        modifier = Modifier.testTag("confirm_clear_history"),
      ) {
        Text("Delete All")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
