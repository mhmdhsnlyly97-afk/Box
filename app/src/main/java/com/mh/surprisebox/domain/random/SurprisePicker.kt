package com.mh.surprisebox.domain.random

import com.mh.surprisebox.domain.model.SurpriseItem
import kotlin.random.Random

/**
 * Stateless-catalog random picker that selects surprises from the provided list
 * without mutating or reordering it, keeping an in-memory rolling history of the
 * last [historyLimit] displayed surprises for the current app session.
 */
class SurprisePicker(
    private val historyLimit: Int = DEFAULT_HISTORY_LIMIT,
    private val random: Random = Random.Default,
) {
    private val recentIds = ArrayDeque<String>()
    private var lastPickedId: String? = null

    fun recentHistoryIds(): List<String> = recentIds.toList()

    fun currentSurpriseId(): String? = lastPickedId

    fun reset() {
        recentIds.clear()
        lastPickedId = null
    }

    fun pickNext(catalog: List<SurpriseItem>): SurpriseItem? {
        if (catalog.isEmpty()) return null
        if (catalog.size == 1) {
            val single = catalog.first()
            lastPickedId = single.id
            recordInHistory(single.id)
            return single
        }

        val excludedIds = HashSet<String>(recentIds.size + 1).apply {
            addAll(recentIds)
            lastPickedId?.let(::add)
        }

        val freshCandidates = catalog.filter { it.id !in excludedIds }
        val picked = if (freshCandidates.isNotEmpty()) {
            freshCandidates[random.nextInt(freshCandidates.size)]
        } else {
            // All candidates are in recent history: start a new cycle while still
            // avoiding immediate repetition of the currently displayed surprise.
            val newCycleCandidates = catalog.filter { it.id != lastPickedId }
            val chosen = newCycleCandidates[random.nextInt(newCycleCandidates.size)]
            recentIds.clear()
            chosen
        }

        lastPickedId = picked.id
        recordInHistory(picked.id)
        return picked
    }

    private fun recordInHistory(id: String) {
        if (historyLimit <= 0) return
        if (recentIds.lastOrNull() == id) return
        recentIds.addLast(id)
        while (recentIds.size > historyLimit) {
            recentIds.removeFirst()
        }
    }

    companion object {
        const val DEFAULT_HISTORY_LIMIT = 30
    }
}
