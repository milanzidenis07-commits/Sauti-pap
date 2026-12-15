package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "voice_presets")
data class VoicePresetEntity(
  @PrimaryKey val id: String,
  val name: String,
  val traits: String,
  val baseVoiceId: String?,
  val languageTag: String,
  val languageLabel: String,
  val speechRate: Float,
  val pitch: Float,
  val orbPaletteIndex: Int,
  val isFavorite: Boolean = false,
  val isCustom: Boolean = false,
)
