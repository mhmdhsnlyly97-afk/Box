package com.mh.surprisebox.domain.model

data class HistoryRecord(
    val entryId: Long,
    val surprise: SurpriseItem,
    val viewedAt: Long,
)
