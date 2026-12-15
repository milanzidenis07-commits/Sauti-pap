package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversionDao {
  @Query("SELECT * FROM conversions ORDER BY createdAt DESC")
  fun getAllConversions(): Flow<List<ConversionEntity>>

  @Query("SELECT * FROM conversions WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): ConversionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(conversion: ConversionEntity): Long

  @Query("UPDATE conversions SET isFavorite = :isFavorite WHERE id = :id")
  suspend fun updateFavorite(id: Long, isFavorite: Boolean)

  @Query("UPDATE conversions SET title = :title WHERE id = :id")
  suspend fun updateTitle(id: Long, title: String)

  @Query("DELETE FROM conversions WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM conversions")
  suspend fun deleteAll()
}
