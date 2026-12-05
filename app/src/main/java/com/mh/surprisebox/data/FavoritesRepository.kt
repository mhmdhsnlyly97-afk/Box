package com.mh.surprisebox.data

import com.mh.surprisebox.data.local.dao.FavoriteDao
import com.mh.surprisebox.data.local.entity.FavoriteEntity
import com.mh.surprisebox.domain.model.SurpriseItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface FavoritesRepository {
    val favorites: Flow<List<SurpriseItem>>
    suspend fun addFavorite(surpriseId: String): Boolean
    suspend fun removeFavorite(surpriseId: String)
    suspend fun toggleFavorite(surpriseId: String): Boolean
}

class LocalFavoritesRepository(
    private val favoriteDao: FavoriteDao,
    surpriseRepository: SurpriseRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
) : FavoritesRepository {

    private val catalogById: Map<String, SurpriseItem> =
        surpriseRepository.getAllSurprises().associateBy { it.id }

    private val mutex = Mutex()

    override val favorites: Flow<List<SurpriseItem>> =
        favoriteDao.observeFavorites().map { entities ->
            entities.mapNotNull { entity -> catalogById[entity.surpriseId] }
        }

    override suspend fun addFavorite(surpriseId: String): Boolean = mutex.withLock {
        if (surpriseId !in catalogById) return@withLock false
        val rowId = favoriteDao.insertFavorite(
            FavoriteEntity(
                surpriseId = surpriseId,
                savedAt = clock(),
            )
        )
        rowId != -1L
    }

    override suspend fun removeFavorite(surpriseId: String) {
        mutex.withLock {
            favoriteDao.deleteFavorite(surpriseId)
        }
    }

    override suspend fun toggleFavorite(surpriseId: String): Boolean = mutex.withLock {
        if (surpriseId !in catalogById) return@withLock false
        val alreadySaved = favoriteDao.isFavorite(surpriseId)
        if (alreadySaved) {
            favoriteDao.deleteFavorite(surpriseId)
            false
        } else {
            favoriteDao.insertFavorite(
                FavoriteEntity(
                    surpriseId = surpriseId,
                    savedAt = clock(),
                )
            )
            true
        }
    }
}

class InMemoryFavoritesRepository(
    surpriseRepository: SurpriseRepository,
) : FavoritesRepository {

    private val catalogById: Map<String, SurpriseItem> =
        surpriseRepository.getAllSurprises().associateBy { it.id }

    private val entries = MutableStateFlow<List<SurpriseItem>>(emptyList())

    override val favorites: Flow<List<SurpriseItem>> = entries

    override suspend fun addFavorite(surpriseId: String): Boolean {
        val item = catalogById[surpriseId] ?: return false
        var added = false
        entries.update { current ->
            if (current.any { it.id == surpriseId }) {
                current
            } else {
                added = true
                listOf(item) + current
            }
        }
        return added
    }

    override suspend fun removeFavorite(surpriseId: String) {
        entries.update { current -> current.filterNot { it.id == surpriseId } }
    }

    override suspend fun toggleFavorite(surpriseId: String): Boolean {
        val item = catalogById[surpriseId] ?: return false
        var added = false
        entries.update { current ->
            if (current.any { it.id == surpriseId }) {
                added = false
                current.filterNot { it.id == surpriseId }
            } else {
                added = true
                listOf(item) + current
            }
        }
        return added
    }
}
