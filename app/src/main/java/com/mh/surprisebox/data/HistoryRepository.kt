package com.mh.surprisebox.data

import com.mh.surprisebox.core.AppConstants
import com.mh.surprisebox.data.local.dao.HistoryDao
import com.mh.surprisebox.data.local.entity.HistoryEntity
import com.mh.surprisebox.domain.model.HistoryRecord
import com.mh.surprisebox.domain.model.SurpriseItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface HistoryRepository {
    val history: Flow<List<HistoryRecord>>
    suspend fun recordView(
        surpriseId: String,
        viewedAt: Long = System.currentTimeMillis(),
    ): Boolean

    suspend fun clearHistory()
}

class LocalHistoryRepository(
    private val historyDao: HistoryDao,
    surpriseRepository: SurpriseRepository,
) : HistoryRepository {

    private val catalogById: Map<String, SurpriseItem> =
        surpriseRepository.getAllSurprises().associateBy { it.id }

    private val mutex = Mutex()

    override val history: Flow<List<HistoryRecord>> =
        historyDao.observeHistory().map { entities ->
            entities.mapNotNull { entity ->
                catalogById[entity.surpriseId]?.let { item ->
                    HistoryRecord(
                        entryId = entity.entryId,
                        surprise = item,
                        viewedAt = entity.viewedAt,
                    )
                }
            }
        }

    override suspend fun recordView(surpriseId: String, viewedAt: Long): Boolean = mutex.withLock {
        if (surpriseId !in catalogById) return@withLock false
        val latest = historyDao.getLatestEntry()
        if (latest != null && latest.surpriseId == surpriseId) {
            return@withLock false
        }
        historyDao.insertHistory(
            HistoryEntity(
                surpriseId = surpriseId,
                viewedAt = viewedAt,
            )
        )
        historyDao.trimToLimit(AppConstants.MAX_HISTORY_RECORDS)
        true
    }

    override suspend fun clearHistory() {
        mutex.withLock {
            historyDao.clearHistory()
        }
    }
}

class InMemoryHistoryRepository(
    surpriseRepository: SurpriseRepository,
) : HistoryRepository {

    private val catalogById: Map<String, SurpriseItem> =
        surpriseRepository.getAllSurprises().associateBy { it.id }

    private val records = MutableStateFlow<List<HistoryRecord>>(emptyList())
    private var nextId = 1L

    override val history: Flow<List<HistoryRecord>> = records

    override suspend fun recordView(surpriseId: String, viewedAt: Long): Boolean {
        val item = catalogById[surpriseId] ?: return false
        var inserted = false
        records.update { current ->
            if (current.firstOrNull()?.surprise?.id == surpriseId) {
                current
            } else {
                inserted = true
                (listOf(
                    HistoryRecord(
                        entryId = nextId++,
                        surprise = item,
                        viewedAt = viewedAt,
                    )
                ) + current).take(AppConstants.MAX_HISTORY_RECORDS)
            }
        }
        return inserted
    }

    override suspend fun clearHistory() {
        records.value = emptyList()
    }
}
