package com.example.data.local

enum class ThemePreference(val label: String) {
  SYSTEM("Auto"),
  LIGHT("Light"),
  DARK("Dark"),
}

enum class AudioExportFormat(
  val extension: String,
  val displayName: String,
  val mimeType: String,
  val description: String,
  val qualityBadge: String,
) {
  M4A(
    extension = "m4a",
    displayName = "M4A (AAC)",
    mimeType = "audio/mp4",
    description = "Compact high-quality AAC-LC • Ideal for sharing",
    qualityBadge = "Recommended",
  ),
  WAV(
    extension = "wav",
    displayName = "WAV (PCM)",
    mimeType = "audio/wav",
    description = "Uncompressed lossless audio • Studio fidelity",
    qualityBadge = "Lossless",
  ),
  OGG(
    extension = "ogg",
    displayName = "OGG (Opus)",
    mimeType = "audio/ogg",
    description = "Modern Opus codec • Ultra-small file size",
    qualityBadge = "Compact",
  ),
  THREE_GP(
    extension = "3gp",
    displayName = "3GP (Voice)",
    mimeType = "audio/3gpp",
    description = "AMR-WB wideband speech • Tiny voice note",
    qualityBadge = "Voice Note",
  ),
}
