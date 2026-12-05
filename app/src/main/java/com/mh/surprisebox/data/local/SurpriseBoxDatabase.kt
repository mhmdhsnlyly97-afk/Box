package com.mh.surprisebox.data.local

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.mh.surprisebox.data.local.dao.FavoriteDao
import com.mh.surprisebox.data.local.dao.HistoryDao
import com.mh.surprisebox.data.local.entity.FavoriteEntity
import com.mh.surprisebox.data.local.entity.HistoryEntity

@Database(
    entities = [FavoriteEntity::class, HistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SurpriseBoxDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun historyDao(): HistoryDao

    companion object {
        private const val DATABASE_NAME = "surprise_box.db"

        @Volatile
        private var instance: SurpriseBoxDatabase? = null

        fun getInstance(context: Context): SurpriseBoxDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SurpriseBoxDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
        }

        @VisibleForTesting
        internal fun resetInstance() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }
    }
}
