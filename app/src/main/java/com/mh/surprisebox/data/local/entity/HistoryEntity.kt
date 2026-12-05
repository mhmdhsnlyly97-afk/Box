package com.mh.surprisebox.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "view_history",
    indices = [Index(value = ["viewedAt"])],
)
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val entryId: Long = 0L,
    val surpriseId: String,
    val viewedAt: Long,
)
