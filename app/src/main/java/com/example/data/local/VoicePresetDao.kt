package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VoicePresetDao {
  @Query("SELECT * FROM voice_presets ORDER BY isCustom DESC, isFavorite DESC, name ASC")
  fun getAllPresets(): Flow<List<VoicePresetEntity>>

  @Query("SELECT COUNT(*) FROM voice_presets")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(presets: List<VoicePresetEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(preset: VoicePresetEntity)

  @Query("UPDATE voice_presets SET isFavorite = :isFavorite WHERE id = :id")
  suspend fun updateFavorite(id: String, isFavorite: Boolean)

  @Query("DELETE FROM voice_presets WHERE id = :id AND isCustom = 1")
  suspend fun deleteCustomById(id: String)
}
