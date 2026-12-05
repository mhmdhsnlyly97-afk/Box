package com.mh.surprisebox

import com.mh.surprisebox.data.LocalSurpriseRepository
import com.mh.surprisebox.domain.model.SurpriseCategory
import com.mh.surprisebox.domain.model.SurpriseItem
import com.mh.surprisebox.domain.random.SurprisePicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SurprisePickerTest {
    private val repository = LocalSurpriseRepository()

    @Test
    fun pickedItemExistsInCatalog() {
        val catalog = repository.getAllSurprises()
        val picker = SurprisePicker(random = Random(42))

        val picked = picker.pickNext(catalog)

        assertNotNull(picked)
        assertTrue(catalog.any { it.id == picked!!.id })
    }

    @Test
    fun consecutivePicksNeverRepeatImmediately() {
        val catalog = repository.getAllSurprises()
        val picker = SurprisePicker(random = Random(123))

        var previousId: String? = null
        repeat(150) {
            val picked = picker.pickNext(catalog)!!
            assertNotEquals("Immediate repetition occurred at step $it", previousId, picked.id)
            previousId = picked.id
        }
    }

    @Test
    fun excludesLast30SurprisesWhenMoreExist() {
        val catalog = repository.getAllSurprises()
        val picker = SurprisePicker(historyLimit = 30, random = Random(99))

        val first31Ids = mutableSetOf<String>()
        repeat(31) { step ->
            val priorHistory = picker.recentHistoryIds().toSet()
            val picked = picker.pickNext(catalog)!!
            assertFalse(
                "Step $step picked an item from the last 30 history: ${picked.id}",
                picked.id in priorHistory,
            )
            first31Ids.add(picked.id)
        }
        assertEquals(31, first31Ids.size)
        assertEquals(30, picker.recentHistoryIds().size)
    }

    @Test
    fun startsNewCycleWhenAllItemsExhaustedWithoutImmediateRepeat() {
        val smallCatalog = (1..5).map { idx ->
            SurpriseItem(
                id = "small_$idx",
                category = SurpriseCategory.POSITIVE_MESSAGES,
                title = "عنوان $idx",
                content = "محتوى $idx",
            )
        }
        val picker = SurprisePicker(historyLimit = 30, random = Random(7))

        // First cycle of 5 must cover all 5 distinct items
        val firstCycle = (1..5).map { picker.pickNext(smallCatalog)!!.id }.toSet()
        assertEquals(5, firstCycle.size)

        // Subsequent cycles must continue safely and never repeat immediately
        var lastId = picker.currentSurpriseId()
        repeat(20) {
            val next = picker.pickNext(smallCatalog)
            assertNotNull(next)
            assertNotEquals(lastId, next!!.id)
            lastId = next.id
        }
    }

    @Test
    fun doesNotMutateOriginalRepositoryOrder() {
        val beforeIds = repository.getAllSurprises().map { it.id }
        val picker = SurprisePicker(random = Random(555))

        repeat(100) {
            picker.pickNext(repository.getAllSurprises())
        }

        val afterIds = repository.getAllSurprises().map { it.id }
        assertEquals(beforeIds, afterIds)
    }

    @Test
    fun emptyCatalogReturnsNullSafely() {
        val picker = SurprisePicker()
        assertNull(picker.pickNext(emptyList()))
    }
}
