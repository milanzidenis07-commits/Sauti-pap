package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.data.local.ConversionEntity
import com.example.ui.HistoryFilter
import com.example.ui.formatBytes
import com.example.ui.formatDuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
  allCount: Int,
  totalStorageBytes: Long,
  filteredItems: List<ConversionEntity>,
  searchQuery: String,
  activeFilter: HistoryFilter,
  playbackState: PlaybackUiState,
  onSearchQueryChange: (String) -> Unit,
  onFilterChange: (HistoryFilter) -> Unit,
  onPlayPause: (ConversionEntity) -> Unit,
  onToggleFavorite: (ConversionEntity) -> Unit,
  onOpenExport: (ConversionEntity) -> Unit,
  onOpenRename: (ConversionEntity) -> Unit,
  onLoadIntoStudio: (ConversionEntity) -> Unit,
  onDelete: (ConversionEntity) -> Unit,
  onOpenClearAllDialog: () -> Unit,
  onGoToStudio: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Spacer(Modifier.height(4.dp))

      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Offline Library",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (allCount == 0) "Local device storage"
              else "$allCount clips • ${formatBytes(totalStorageBytes)} offline",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (allCount > 0) {
          TextButton(
            onClick = onOpenClearAllDialog,
            modifier = Modifier.testTag("clear_all_history_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
              tint = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = "Clear All",
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      if (allCount > 0) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = { Text("Search saved clips or text…") },
          singleLine = true,
          leadingIcon = {
            Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear search")
              }
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
          shape = RoundedCornerShape(16.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HistoryFilter.entries.forEach { filter ->
            FilterChip(
              selected = activeFilter == filter,
              onClick = { onFilterChange(filter) },
              label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
              modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}"),
              shape = RoundedCornerShape(50),
            )
          }
        }
      }

      if (filteredItems.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxWidth().weight(1f),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(24.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_empty_history),
              contentDescription = stringResource(R.string.cd_empty_history),
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.size(width = 240.dp, height = 170.dp).clip(RoundedCornerShape(24.dp)),
            )

            Text(
              text =
                if (allCount == 0) stringResource(R.string.history_empty_title)
                else "No matching clips found",
              style = MaterialTheme.typography.titleLarge,
              textAlign = TextAlign.Center,
            )
            Text(
              text =
                if (allCount == 0) stringResource(R.string.history_empty_subtitle)
                else "Try clearing your search or switching back to All Clips.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            if (allCount == 0) {
              Button(
                onClick = onGoToStudio,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(48.dp).testTag("empty_history_create_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.GraphicEq,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Create First Audio")
              }
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().weight(1f),
          contentPadding = PaddingValues(bottom = 20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(filteredItems, key = { it.id }) { item ->
            val isActive = playbackState.activeItemId == item.id
            val isPlaying = isActive && playbackState.isPlaying
            HistoryClipCard(
              item = item,
              isActive = isActive,
              isPlaying = isPlaying,
              onPlayPause = { onPlayPause(item) },
              onToggleFavorite = { onToggleFavorite(item) },
              onOpenExport = { onOpenExport(item) },
              onOpenRename = { onOpenRename(item) },
              onLoadIntoStudio = { onLoadIntoStudio(item) },
              onDelete = { onDelete(item) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HistoryClipCard(
  item: ConversionEntity,
  isActive: Boolean,
  isPlaying: Boolean,
  onPlayPause: () -> Unit,
  onToggleFavorite: () -> Unit,
  onOpenExport: () -> Unit,
  onOpenRename: () -> Unit,
  onLoadIntoStudio: () -> Unit,
  onDelete: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }
  val dateLabel = remember(item.createdAt) {
    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(item.createdAt))
  }

  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("history_item_${item.id}"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor =
          if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh
          else MaterialTheme.colorScheme.surface
      ),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isActive) 4.dp else 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        FilledIconButton(
          onClick = onPlayPause,
          modifier = Modifier.size(48.dp).testTag("history_play_${item.id}"),
          shape = CircleShape,
          colors =
            IconButtonDefaults.filledIconButtonColors(
              containerColor =
                if (isPlaying) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.primary,
              contentColor =
                if (isPlaying) MaterialTheme.colorScheme.onSecondary
                else MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription =
              if (isPlaying) stringResource(R.string.cd_pause)
              else stringResource(R.string.cd_play),
          )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = item.text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier.testTag("history_fav_${item.id}"),
        ) {
          Icon(
            imageVector =
              if (item.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = stringResource(R.string.cd_favorite),
            tint =
              if (item.isFavorite) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.OfflinePin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = formatDuration(item.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }

          Text(
            text = "${formatBytes(item.fileSizeBytes)} • ${item.languageLabel} • $dateLabel",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          OutlinedButton(
            onClick = onOpenExport,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.height(36.dp).testTag("history_export_${item.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.FileDownload,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Export", style = MaterialTheme.typography.labelMedium)
          }

          Box {
            IconButton(
              onClick = { menuExpanded = true },
              modifier = Modifier.testTag("history_more_${item.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Clip options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            DropdownMenu(
              expanded = menuExpanded,
              onDismissRequest = { menuExpanded = false },
            ) {
              DropdownMenuItem(
                text = { Text("Rename") },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onOpenRename()
                },
              )
              DropdownMenuItem(
                text = { Text("Load Text in Studio") },
                leadingIcon = { Icon(Icons.Rounded.Replay, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onLoadIntoStudio()
                },
              )
              DropdownMenuItem(
                text = {
                  Text("Delete", color = MaterialTheme.colorScheme.error)
                },
                leadingIcon = {
                  Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                  )
                },
                onClick = {
                  menuExpanded = false
                  onDelete()
                },
              )
            }
          }
        }
      }
    }
  }
}
