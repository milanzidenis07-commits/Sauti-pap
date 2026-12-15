package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.ui.formatDuration

private val OrbPalettes =
  listOf(
    listOf(Color(0xFFE7F0C3), Color(0xFF9AC5A8), Color(0xFF4F7B6C)), // Sage / Mint pearl
    listOf(Color(0xFFD8B4A0), Color(0xFF8C6265), Color(0xFF3E3040)), // Warm bronze / plum
    listOf(Color(0xFFFFB088), Color(0xFFE96443), Color(0xFF904E95)), // Coral / Sunset
    listOf(Color(0xFF8EC5FC), Color(0xFF3B66D6), Color(0xFF191F5C)), // Deep sapphire
    listOf(Color(0xFF7BE8D6), Color(0xFF2AA79B), Color(0xFF134E4A)), // Luminous teal
    listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF78350F)), // Amber gold
  )

@Composable
fun VoiceOrb(
  paletteIndex: Int,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  val palette = OrbPalettes[paletteIndex.mod(OrbPalettes.size)]
  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .background(
          Brush.radialGradient(
            colors = palette,
            center = Offset(0.32f * size.value, 0.28f * size.value),
            radius = size.value * 1.4f,
          )
        )
  )
}

@Composable
fun WaveformVisualizer(
  bars: List<Float>,
  progress: Float,
  onSeekFraction: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeColor = MaterialTheme.colorScheme.primary
  val secondaryGlow = MaterialTheme.colorScheme.secondary
  val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
  val displayBars = if (bars.isEmpty()) List(36) { 0.25f } else bars

  Canvas(
    modifier =
      modifier
        .fillMaxWidth()
        .height(34.dp)
        .pointerInput(displayBars.size) {
          detectTapGestures { offset ->
            if (size.width > 0) {
              onSeekFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
            }
          }
        }
        .pointerInput(displayBars.size) {
          detectHorizontalDragGestures { change, _ ->
            change.consume()
            if (size.width > 0) {
              onSeekFraction((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
            }
          }
        }
  ) {
    val count = displayBars.size
    if (count == 0) return@Canvas
    val slotWidth = size.width / count
    val barWidth = (slotWidth * 0.56f).coerceAtLeast(3f)
    val clampedProgress = progress.coerceIn(0f, 1f)

    displayBars.forEachIndexed { index, amplitude ->
      val barFraction = (index + 0.5f) / count.toFloat()
      val isPlayed = barFraction <= clampedProgress
      val barHeight = (size.height * amplitude.coerceIn(0.12f, 1f)).coerceAtLeast(4f)
      val x = index * slotWidth + (slotWidth - barWidth) / 2f
      val y = (size.height - barHeight) / 2f
      val color =
        when {
          isPlayed && index % 3 == 0 -> secondaryGlow
          isPlayed -> activeColor
          else -> inactiveColor
        }
      drawRoundRect(
        color = color,
        topLeft = Offset(x, y),
        size = Size(barWidth, barHeight),
        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
      )
    }
  }
}

@Composable
fun MiniOfflinePlayerBar(
  playbackState: PlaybackUiState,
  onTogglePlayPause: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onCycleSpeed: () -> Unit,
  onExportCurrent: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = playbackState.activeItemId != null,
    enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
    exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
    modifier = modifier,
  ) {
    ElevatedCard(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
      shape = RoundedCornerShape(22.dp),
      colors =
        CardDefaults.elevatedCardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
      elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledIconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier.size(48.dp).testTag("mini_player_play_pause"),
            colors =
              IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Icon(
              imageVector =
                if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription =
                if (playbackState.isPlaying) stringResource(R.string.cd_pause)
                else stringResource(R.string.cd_play),
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = playbackState.activeTitle,
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                "${formatDuration(playbackState.currentPositionMs)} / ${formatDuration(playbackState.durationMs)} • ${playbackState.activeSubtitle}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Surface(
            modifier =
              Modifier.testTag("mini_player_speed_chip")
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onCycleSpeed)
                .minimumInteractiveComponentSize(),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text = "${"%.2g".format(playbackState.playbackSpeed)}x",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }

          IconButton(
            onClick = onExportCurrent,
            modifier = Modifier.testTag("mini_player_export_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.FileDownload,
              contentDescription = stringResource(R.string.cd_export),
              tint = MaterialTheme.colorScheme.primary,
            )
          }

          IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("mini_player_close_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_stop),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        val fraction =
          if (playbackState.durationMs > 0L) {
            playbackState.currentPositionMs.toFloat() / playbackState.durationMs.toFloat()
          } else {
            0f
          }
        WaveformVisualizer(
          bars = playbackState.waveformBars,
          progress = fraction,
          onSeekFraction = { targetFraction ->
            if (playbackState.durationMs > 0L) {
              onSeekTo((playbackState.durationMs * targetFraction).toLong())
            }
          },
        )
      }
    }
  }
}
