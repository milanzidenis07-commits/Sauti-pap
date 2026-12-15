package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.audio.TtsInitState
import com.example.data.local.ConversionEntity
import com.example.data.local.ThemePreference
import com.example.data.local.UserPreferences
import com.example.ui.ActiveVoiceSummary
import com.example.ui.StudioUiState
import com.example.ui.components.VoiceOrb
import com.example.ui.formatBytes
import com.example.ui.formatDuration

private data class QuickToolItem(
  val title: String,
  val icon: ImageVector,
  val color: Color,
  val testTag: String,
  val onClick: () -> Unit,
)

@Composable
fun HomeScreen(
  uiState: StudioUiState,
  userPreferences: UserPreferences,
  ttsInitState: TtsInitState,
  activeVoice: ActiveVoiceSummary,
  isSpeakingPreview: Boolean,
  playbackState: PlaybackUiState,
  recentClips: List<ConversionEntity>,
  onCycleTheme: () -> Unit,
  onInputTextChange: (String) -> Unit,
  onOpenFullStudio: () -> Unit,
  onOpenSwahiliMode: () -> Unit,
  onOpenVoicesTab: () -> Unit,
  onOpenCreateVoice: () -> Unit,
  onOpenLibraryTab: () -> Unit,
  onOpenExportLatest: () -> Unit,
  onImportTextFile: () -> Unit,
  onOpenVoiceTuning: () -> Unit,
  onTogglePreview: () -> Unit,
  onQuickGenerateAndPlay: () -> Unit,
  onPlayPauseClip: (ConversionEntity) -> Unit,
  onExportClip: (ConversionEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  val tools =
    listOf(
      QuickToolItem(
        title = "Text To\nSpeech",
        icon = Icons.Rounded.GraphicEq,
        color = Color(0xFFF59E0B),
        testTag = "tool_tts_studio",
        onClick = onOpenFullStudio,
      ),
      QuickToolItem(
        title = "Swahili\nStudio",
        icon = Icons.Rounded.Translate,
        color = Color(0xFF0EA5E9),
        testTag = "tool_swahili",
        onClick = onOpenSwahiliMode,
      ),
      QuickToolItem(
        title = "Voice\nLibrary",
        icon = Icons.Rounded.RecordVoiceOver,
        color = Color(0xFFA855F7),
        testTag = "tool_voices",
        onClick = onOpenVoicesTab,
      ),
      QuickToolItem(
        title = "Create\nVoice",
        icon = Icons.Rounded.Add,
        color = Color(0xFF4F6D2F),
        testTag = "tool_create_voice",
        onClick = onOpenCreateVoice,
      ),
      QuickToolItem(
        title = "Voice\nTuning",
        icon = Icons.Rounded.Tune,
        color = Color(0xFF6BA88E),
        testTag = "tool_voice_tuning",
        onClick = onOpenVoiceTuning,
      ),
      QuickToolItem(
        title = "Offline\nClips",
        icon = Icons.Rounded.LibraryMusic,
        color = Color(0xFFEC705A),
        testTag = "tool_offline_clips",
        onClick = onOpenLibraryTab,
      ),
      QuickToolItem(
        title = "Export\nAudio",
        icon = Icons.Rounded.FileDownload,
        color = Color(0xFF0D7C90),
        testTag = "tool_export_audio",
        onClick = onOpenExportLatest,
      ),
      QuickToolItem(
        title = "Import\nText File",
        icon = Icons.Rounded.Description,
        color = Color(0xFF7CA5B8),
        testTag = "tool_import_txt",
        onClick = onImportTextFile,
      ),
    )

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      // Top Header matching screenshot ("Home" + Free Offline badge + Theme button)
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "SautiPap",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.OfflineBolt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "100% Free • Offline",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          val themeIcon =
            when (userPreferences.themePreference) {
              ThemePreference.DARK -> Icons.Rounded.DarkMode
              ThemePreference.LIGHT -> Icons.Rounded.LightMode
              ThemePreference.SYSTEM -> Icons.Rounded.AutoMode
            }
          Surface(
            modifier =
              Modifier.size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onCycleTheme)
                .testTag("home_theme_toggle"),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = themeIcon,
                contentDescription = stringResource(R.string.cd_theme_toggle),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      // 4x2 Circular Colored Tool Icons Grid
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        tools.chunked(4).forEach { rowItems ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            rowItems.forEach { item ->
              Column(
                modifier =
                  Modifier.weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = item.onClick)
                    .padding(vertical = 4.dp)
                    .testTag(item.testTag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  modifier = Modifier.size(52.dp),
                  shape = CircleShape,
                  color = item.color,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = item.icon,
                      contentDescription = item.title.replace("\n", " "),
                      tint = Color.White,
                      modifier = Modifier.size(24.dp),
                    )
                  }
                }
                Text(
                  text = item.title,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                  lineHeight = 15.sp,
                )
              }
            }
          }
        }
      }

      // 2-Page Swipeable Feature Card + Dots (like "Introducing Eleven v4")
      val pagerState = rememberPagerState(pageCount = { 2 })
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        HorizontalPager(
          state = pagerState,
          modifier = Modifier.fillMaxWidth(),
          pageSpacing = 12.dp,
        ) { page ->
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable {
                  if (page == 0) onOpenFullStudio() else onOpenExportLatest()
                },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(modifier = Modifier.fillMaxSize()) {
              Box(
                modifier = Modifier.width(124.dp).fillMaxHeight(),
                contentAlignment = Alignment.Center,
              ) {
                if (page == 0) {
                  Image(
                    painter = painterResource(id = R.drawable.img_studio_wave_banner),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  Box(
                    modifier =
                      Modifier.fillMaxSize()
                        .background(
                          Brush.linearGradient(
                            colors = listOf(Color(0xFF0D7C90), Color(0xFF10B981))
                          )
                        )
                  )
                }
                Surface(
                  shape = RoundedCornerShape(50),
                  color = Color.Black.copy(alpha = 0.45f),
                  border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                ) {
                  Text(
                    text = if (page == 0) "FREE" else "M4A+",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                  )
                }
              }

              Column(
                modifier =
                  Modifier.weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
              ) {
                Text(
                  text =
                    if (page == 0) "SautiPap Offline Engine"
                    else "Multi-Format Audio Export",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text =
                    if (page == 0) "Unlimited instant Text-to-Speech without paywalls."
                    else "Save locally in M4A, WAV, OGG, or 3GP anytime.",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        // Pagination dots
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          repeat(2) { idx ->
            val selected = pagerState.currentPage == idx
            Box(
              modifier =
                Modifier.height(6.dp)
                  .width(if (selected) 16.dp else 6.dp)
                  .clip(CircleShape)
                  .background(
                    if (selected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                  )
            )
          }
        }
      }

      // Inline "Text to Speech" Card (mirrors Screenshot 1's quick composer card!)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Text to Speech",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          TextButton(
            onClick = onOpenFullStudio,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            modifier = Modifier.testTag("open_full_studio_link"),
          ) {
            Text("Full Studio", style = MaterialTheme.typography.labelMedium)
          }
        }

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // Selected Voice Row (Orb + Name -> opens Voices tab)
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable(onClick = onOpenVoicesTab)
                  .padding(vertical = 2.dp)
                  .testTag("inline_voice_pill"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              VoiceOrb(paletteIndex = activeVoice.orbPaletteIndex, size = 26.dp)
              Text(
                text = activeVoice.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Choose voice",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.weight(1f))
              Text(
                text = if (activeVoice.isOffline) "Offline" else activeVoice.languageTag,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
              )
            }

            // Sleek inline text input
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
              if (uiState.inputText.isEmpty()) {
                Text(
                  text = "Write something and bring it to life with voice...",
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
              }
              BasicTextField(
                value = uiState.inputText,
                onValueChange = onInputTextChange,
                textStyle =
                  MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                  ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("home_inline_tts_input"),
              )
            }

            // Bottom Action Row (Tuning Chip + Preview + Circular Generate ↑ Button)
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Surface(
                  modifier =
                    Modifier.clip(RoundedCornerShape(50))
                      .clickable(onClick = onOpenVoiceTuning)
                      .minimumInteractiveComponentSize()
                      .testTag("inline_tuning_chip"),
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.AutoAwesome,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(15.dp),
                    )
                    Text(
                      text = "${"%.2g".format(userPreferences.speechRate)}x",
                      style = MaterialTheme.typography.labelMedium,
                    )
                    Icon(
                      imageVector = Icons.Rounded.KeyboardArrowDown,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }

                IconButton(
                  onClick = onTogglePreview,
                  enabled =
                    ttsInitState is TtsInitState.Ready &&
                      (uiState.inputText.isNotBlank() || isSpeakingPreview),
                  modifier = Modifier.testTag("home_preview_button"),
                ) {
                  Icon(
                    imageVector =
                      if (isSpeakingPreview) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                    contentDescription =
                      if (isSpeakingPreview) stringResource(R.string.btn_stop_preview)
                      else stringResource(R.string.btn_preview_speak),
                    tint =
                      if (isSpeakingPreview) MaterialTheme.colorScheme.error
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              // Circular Generate + Save Offline button (matches ↑ button in screenshot!)
              val canGenerate =
                ttsInitState is TtsInitState.Ready &&
                  uiState.inputText.isNotBlank() &&
                  !uiState.isSynthesizing
              Surface(
                modifier =
                  Modifier.size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canGenerate, onClick = onQuickGenerateAndPlay)
                    .testTag("home_quick_generate_button"),
                shape = CircleShape,
                color =
                  if (canGenerate || uiState.isSynthesizing) MaterialTheme.colorScheme.onSurface
                  else MaterialTheme.colorScheme.surfaceContainerHigh,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  if (uiState.isSynthesizing) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(20.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.surface,
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Rounded.ArrowUpward,
                      contentDescription = "Generate & Save Offline",
                      tint =
                        if (canGenerate) MaterialTheme.colorScheme.surface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Offline Clips Strip (mirrors bottom "Video editor / + Create new" strip!)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Saved offline",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          if (recentClips.isNotEmpty()) {
            TextButton(
              onClick = onOpenLibraryTab,
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            ) {
              Text("Manage (${recentClips.size})", style = MaterialTheme.typography.labelMedium)
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // "+ Create new" card
          OutlinedCard(
            modifier =
              Modifier.width(126.dp)
                .height(144.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenFullStudio)
                .testTag("home_create_new_card"),
            shape = RoundedCornerShape(18.dp),
            colors =
              CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier.fillMaxSize().padding(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp),
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = "Create new",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          recentClips.take(8).forEach { clip ->
            val isPlaying = playbackState.activeItemId == clip.id && playbackState.isPlaying
            OutlinedCard(
              modifier =
                Modifier.width(164.dp)
                  .height(144.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .clickable { onPlayPauseClip(clip) }
                  .testTag("home_recent_clip_${clip.id}"),
              shape = RoundedCornerShape(18.dp),
              colors =
                CardDefaults.outlinedCardColors(
                  containerColor =
                    if (isPlaying) MaterialTheme.colorScheme.surfaceContainerHigh
                    else MaterialTheme.colorScheme.surface
                ),
              border =
                BorderStroke(
                  width = if (isPlaying) 1.5.dp else 1.dp,
                  color =
                    if (isPlaying) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
              Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    shape = CircleShape,
                    color =
                      if (isPlaying) MaterialTheme.colorScheme.secondary
                      else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(34.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector =
                          if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint =
                          if (isPlaying) MaterialTheme.colorScheme.onSecondary
                          else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }

                  IconButton(
                    onClick = { onExportClip(clip) },
                    modifier = Modifier.size(32.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.FileDownload,
                      contentDescription = stringResource(R.string.cd_export),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    text = clip.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${formatDuration(clip.durationMs)} • ${formatBytes(clip.fileSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}
