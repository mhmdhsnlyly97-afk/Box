package com.mh.surprisebox.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.mh.surprisebox.data.local.entity.HistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM view_history ORDER BY viewedAt DESC, entryId DESC")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM view_history ORDER BY viewedAt DESC, entryId DESC LIMIT 1")
    suspend fun getLatestEntry(): HistoryEntity?

    @Insert
    suspend fun insertHistory(entity: HistoryEntity): Long

    @Query(
        """
        DELETE FROM view_history
        WHERE entryId NOT IN (
            SELECT entryId FROM view_history
            ORDER BY viewedAt DESC, entryId DESC
            LIMIT :maxCount
        )
        """
    )
    suspend fun trimToLimit(maxCount: Int)

    @Query("DELETE FROM view_history")
    suspend fun clearHistory()
}
