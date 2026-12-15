package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.TtsVoiceOption
import com.example.data.local.VoicePresetEntity
import com.example.ui.components.VoiceOrb

@Composable
fun VoicesScreen(
  voicePresets: List<VoicePresetEntity>,
  systemVoices: List<TtsVoiceOption>,
  activePresetId: String,
  selectedSystemVoiceId: String?,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  onOpenCreatePreset: () -> Unit,
  onSelectPreset: (VoicePresetEntity) -> Unit,
  onTogglePresetFavorite: (VoicePresetEntity) -> Unit,
  onDeleteCustomPreset: (VoicePresetEntity) -> Unit,
  onSelectSystemVoice: (TtsVoiceOption) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showAllPresets by remember { mutableStateOf(false) }
  var showAllSystemVoices by remember { mutableStateOf(false) }

  val query = searchQuery.trim().lowercase()
  val filteredPresets =
    remember(voicePresets, query) {
      if (query.isEmpty()) voicePresets
      else
        voicePresets.filter {
          it.name.lowercase().contains(query) ||
            it.traits.lowercase().contains(query) ||
            it.languageLabel.lowercase().contains(query)
        }
    }

  val filteredSystemVoices =
    remember(systemVoices, query) {
      if (query.isEmpty()) systemVoices
      else
        systemVoices.filter {
          it.displayName.lowercase().contains(query) ||
            it.languageLabel.lowercase().contains(query) ||
            it.languageTag.lowercase().contains(query)
        }
    }

  val visiblePresets =
    if (showAllPresets || query.isNotEmpty() || filteredPresets.size <= 4) filteredPresets
    else filteredPresets.take(4)

  val visibleSystemVoices =
    if (showAllSystemVoices || query.isNotEmpty() || filteredSystemVoices.size <= 4)
      filteredSystemVoices
    else filteredSystemVoices.take(4)

  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Voices",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text = "All Free",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = { Text("Search") },
          singleLine = true,
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
              }
            }
          },
          shape = RoundedCornerShape(50),
          modifier = Modifier.fillMaxWidth().testTag("voices_search_input"),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surface,
              unfocusedContainerColor = MaterialTheme.colorScheme.surface,
              focusedBorderColor = MaterialTheme.colorScheme.outline,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
      }

      // "+ Add a new voice" row (mirrors Screenshot 2!)
      item {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable(onClick = onOpenCreatePreset)
              .padding(vertical = 8.dp)
              .testTag("add_new_voice_row"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.onSurface,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(24.dp),
              )
            }
          }
          Column {
            Text(
              text = "Add a new voice",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Create a custom pitch & speed preset in seconds",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Section 1: Expressive Studio Presets (All Free)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Studio Voice Profiles",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Free expressive presets tuned for clarity offline",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      items(visiblePresets, key = { it.id }) { preset ->
        val isSelected = activePresetId == preset.id
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { onSelectPreset(preset) }
              .padding(vertical = 6.dp)
              .testTag("voice_preset_${preset.id}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          VoiceOrb(paletteIndex = preset.orbPaletteIndex, size = 46.dp)

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "${preset.name} - ${preset.traits}",
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                "Free • ${preset.languageLabel} • ${"%.2g".format(preset.speechRate)}x speed",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (isSelected) {
            Surface(
              modifier = Modifier.size(24.dp),
              shape = CircleShape,
              color = MaterialTheme.colorScheme.onSurface,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Selected",
                  tint = MaterialTheme.colorScheme.surface,
                  modifier = Modifier.size(15.dp),
                )
              }
            }
          }

          IconButton(
            onClick = { onTogglePresetFavorite(preset) },
            modifier = Modifier.testTag("voice_fav_${preset.id}"),
          ) {
            Icon(
              imageVector =
                if (preset.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
              contentDescription = "Favorite voice",
              tint =
                if (preset.isFavorite) MaterialTheme.colorScheme.tertiary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (preset.isCustom) {
            IconButton(onClick = { onDeleteCustomPreset(preset) }) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete custom preset",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      if (filteredPresets.size > 4 && query.isEmpty()) {
        item {
          FilledTonalButton(
            onClick = { showAllPresets = !showAllPresets },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("presets_show_more"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
          ) {
            Text(if (showAllPresets) "Show less" else "Show more")
          }
        }
      }

      // Section 2: Device System Voices (Real Android TTS Engine Voices)
      item {
        Spacer(Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Device Offline Voices",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Installed local voices on your phone",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      items(visibleSystemVoices.withIndex().toList(), key = { it.value.id }) { (idx, voice) ->
        val isSelected = activePresetId.isEmpty() && selectedSystemVoiceId == voice.id
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { onSelectSystemVoice(voice) }
              .padding(vertical = 6.dp)
              .testTag("system_voice_${voice.id}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          VoiceOrb(paletteIndex = idx + 2, size = 46.dp)

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
              }
              Text(
                text =
                  "${if (voice.isOffline) "Offline" else "System"} • ${voice.languageTag} • ${voice.qualityLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (isSelected) {
            Surface(
              modifier = Modifier.size(24.dp),
              shape = CircleShape,
              color = MaterialTheme.colorScheme.onSurface,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Selected",
                  tint = MaterialTheme.colorScheme.surface,
                  modifier = Modifier.size(15.dp),
                )
              }
            }
          }
        }
      }

      if (filteredSystemVoices.size > 4 && query.isEmpty()) {
        item {
          FilledTonalButton(
            onClick = { showAllSystemVoices = !showAllSystemVoices },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("system_voices_show_more"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
          ) {
            Text(if (showAllSystemVoices) "Show less" else "Show more")
          }
        }
      }
    }
  }
}
