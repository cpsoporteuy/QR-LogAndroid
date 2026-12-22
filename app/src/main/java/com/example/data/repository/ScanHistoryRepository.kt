package com.example.data.repository

import com.example.data.local.ScanHistoryDao
import com.example.data.local.ScanHistoryEntity
import com.example.data.model.ScanSource
import kotlinx.coroutines.flow.Flow

class ScanHistoryRepository(private val dao: ScanHistoryDao) {
    val history: Flow<List<ScanHistoryEntity>> = dao.getAllHistory()

    suspend fun recordScan(rawContent: String, source: ScanSource) {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) return
        dao.deleteByRaw(trimmed)
        dao.insert(
            ScanHistoryEntity(
                rawContent = trimmed,
                source = source.name,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteItem(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
