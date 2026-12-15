package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversions")
data class ConversionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val text: String,
  val languageTag: String,
  val languageLabel: String,
  val voiceName: String,
  val speechRate: Float,
  val pitch: Float,
  val filePath: String,
  val durationMs: Long,
  val fileSizeBytes: Long,
  val createdAt: Long = System.currentTimeMillis(),
  val isFavorite: Boolean = false,
)
