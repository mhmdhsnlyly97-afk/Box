package com.mh.surprisebox

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mh.surprisebox.data.LocalFavoritesRepository
import com.mh.surprisebox.data.LocalHistoryRepository
import com.mh.surprisebox.data.LocalSurpriseRepository
import com.mh.surprisebox.data.local.SurpriseBoxDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomPersistenceRobolectricTest {

    private lateinit var context: Context
    private lateinit var surpriseRepository: LocalSurpriseRepository
    private val dbName = "test_surprise_box_persistence.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
        surpriseRepository = LocalSurpriseRepository()
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun addFavoritePersistsAndPreventsDuplicates() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SurpriseBoxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LocalFavoritesRepository(db.favoriteDao(), surpriseRepository)
            val targetId = surpriseRepository.getAllSurprises().first().id

            assertTrue(repo.addFavorite(targetId))
            assertFalse(repo.addFavorite(targetId))

            val favorites = repo.favorites.first()
            assertEquals(1, favorites.size)
            assertEquals(targetId, favorites.first().id)
        } finally {
            db.close()
        }
    }

    @Test
    fun removeFavoriteDeletesItemFromRoom() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SurpriseBoxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LocalFavoritesRepository(db.favoriteDao(), surpriseRepository)
            val all = surpriseRepository.getAllSurprises()
            val firstId = all[0].id
            val secondId = all[1].id

            repo.addFavorite(firstId)
            repo.addFavorite(secondId)
            assertEquals(2, repo.favorites.first().size)

            repo.removeFavorite(firstId)
            val remaining = repo.favorites.first()
            assertEquals(1, remaining.size)
            assertEquals(secondId, remaining.first().id)
        } finally {
            db.close()
        }
    }

    @Test
    fun favoritesAndHistoryPersistAfterDatabaseReopen() = runBlocking {
        val firstId = surpriseRepository.getAllSurprises()[0].id
        val secondId = surpriseRepository.getAllSurprises()[1].id

        val db1 = Room.databaseBuilder(context, SurpriseBoxDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val favRepo1 = LocalFavoritesRepository(db1.favoriteDao(), surpriseRepository)
            val histRepo1 = LocalHistoryRepository(db1.historyDao(), surpriseRepository)
            favRepo1.addFavorite(firstId)
            histRepo1.recordView(firstId, viewedAt = 1_000L)
            histRepo1.recordView(secondId, viewedAt = 2_000L)
        } finally {
            db1.close()
        }

        val db2 = Room.databaseBuilder(context, SurpriseBoxDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val favRepo2 = LocalFavoritesRepository(db2.favoriteDao(), surpriseRepository)
            val histRepo2 = LocalHistoryRepository(db2.historyDao(), surpriseRepository)

            val restoredFavs = favRepo2.favorites.first()
            assertEquals(1, restoredFavs.size)
            assertEquals(firstId, restoredFavs.first().id)

            val restoredHistory = histRepo2.history.first()
            assertEquals(2, restoredHistory.size)
            assertEquals(secondId, restoredHistory[0].surprise.id)
            assertEquals(firstId, restoredHistory[1].surprise.id)
        } finally {
            db2.close()
        }
    }

    @Test
    fun historyOrdersNewestFirstAndPreventsConsecutiveDuplicates() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SurpriseBoxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LocalHistoryRepository(db.historyDao(), surpriseRepository)
            val all = surpriseRepository.getAllSurprises()
            val idA = all[0].id
            val idB = all[1].id

            assertTrue(repo.recordView(idA, viewedAt = 1_000L))
            assertFalse(repo.recordView(idA, viewedAt = 2_000L))
            assertTrue(repo.recordView(idB, viewedAt = 3_000L))
            assertTrue(repo.recordView(idA, viewedAt = 4_000L))

            val records = repo.history.first()
            assertEquals(3, records.size)
            assertEquals(idA, records[0].surprise.id)
            assertEquals(4_000L, records[0].viewedAt)
            assertEquals(idB, records[1].surprise.id)
            assertEquals(3_000L, records[1].viewedAt)
            assertEquals(idA, records[2].surprise.id)
            assertEquals(1_000L, records[2].viewedAt)
        } finally {
            db.close()
        }
    }

    @Test
    fun clearHistoryRemovesHistoryOnlyWithoutAffectingCatalogOrFavorites() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SurpriseBoxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val favRepo = LocalFavoritesRepository(db.favoriteDao(), surpriseRepository)
            val histRepo = LocalHistoryRepository(db.historyDao(), surpriseRepository)
            val all = surpriseRepository.getAllSurprises()

            favRepo.addFavorite(all[0].id)
            histRepo.recordView(all[0].id, viewedAt = 1_000L)
            histRepo.recordView(all[1].id, viewedAt = 2_000L)

            histRepo.clearHistory()

            assertTrue(histRepo.history.first().isEmpty())
            assertEquals(1, favRepo.favorites.first().size)
            assertEquals(200, surpriseRepository.getTotalCount())
        } finally {
            db.close()
        }
    }

    @Test
    fun historyCapsAt200EntriesDeletingOldestOnlyWithoutAffectingFavoritesOrCatalog() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, SurpriseBoxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val favRepo = LocalFavoritesRepository(db.favoriteDao(), surpriseRepository)
            val histRepo = LocalHistoryRepository(db.historyDao(), surpriseRepository)
            val all = surpriseRepository.getAllSurprises()

            favRepo.addFavorite(all[0].id)
            favRepo.addFavorite(all[1].id)

            // Record 205 non-consecutive views (timestamps 1_000 .. 205_000)
            for (step in 1..205) {
                val id = all[(step - 1) % all.size].id
                assertTrue(histRepo.recordView(id, viewedAt = step * 1_000L))
            }

            val retained = histRepo.history.first()
            assertEquals(200, retained.size)
            assertEquals(205_000L, retained.first().viewedAt)
            assertEquals(6_000L, retained.last().viewedAt)

            // Favorites and core 200 surprises remain intact
            assertEquals(2, favRepo.favorites.first().size)
            assertEquals(200, surpriseRepository.getTotalCount())
        } finally {
            db.close()
        }
    }
}
