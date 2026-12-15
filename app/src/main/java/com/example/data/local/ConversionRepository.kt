package com.example.data.local

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ConversionRepository(private val conversionDao: ConversionDao) {
  val allConversions: Flow<List<ConversionEntity>> = conversionDao.getAllConversions()

  suspend fun saveConversion(conversion: ConversionEntity): Long {
    return conversionDao.insert(conversion)
  }

  suspend fun toggleFavorite(conversion: ConversionEntity) {
    conversionDao.updateFavorite(conversion.id, !conversion.isFavorite)
  }

  suspend fun renameConversion(id: Long, newTitle: String) {
    val trimmed = newTitle.trim()
    if (trimmed.isNotEmpty()) {
      conversionDao.updateTitle(id, trimmed)
    }
  }

  suspend fun deleteConversion(conversion: ConversionEntity) {
    withContext(Dispatchers.IO) {
      runCatching {
        val file = File(conversion.filePath)
        if (file.exists()) {
          file.delete()
        }
      }
    }
    conversionDao.deleteById(conversion.id)
  }

  suspend fun clearAll(items: List<ConversionEntity>) {
    withContext(Dispatchers.IO) {
      items.forEach { item ->
        runCatching {
          val file = File(item.filePath)
          if (file.exists()) {
            file.delete()
          }
        }
      }
    }
    conversionDao.deleteAll()
  }
}
