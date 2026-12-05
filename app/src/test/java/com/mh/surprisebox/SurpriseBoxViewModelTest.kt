package com.mh.surprisebox

import com.mh.surprisebox.core.AppConstants
import com.mh.surprisebox.data.LocalSurpriseRepository
import com.mh.surprisebox.data.SurpriseRepository
import com.mh.surprisebox.domain.model.AppThemeMode
import com.mh.surprisebox.domain.model.BoxOpeningState
import com.mh.surprisebox.domain.model.SurpriseCategory
import com.mh.surprisebox.domain.model.SurpriseItem
import com.mh.surprisebox.domain.random.SurprisePicker
import com.mh.surprisebox.ui.viewmodel.SurpriseBoxViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class SurpriseBoxViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialUiStateLoads200SurprisesWithIdleBoxState() {
        val repository = LocalSurpriseRepository()
        val viewModel = SurpriseBoxViewModel(repository, SurprisePicker(random = Random(1)))
        val state = viewModel.uiState.value

        assertEquals(AppThemeMode.SYSTEM, state.settings.themeMode)
        assertTrue(state.settings.soundEnabled)
        assertTrue(state.settings.vibrationEnabled)
        assertFalse(state.settings.reduceMotion)
        assertTrue(state.favoriteItems.isEmpty())
        assertEquals(200, state.totalCount)
        assertNull(state.currentSurprise)
        assertEquals(BoxOpeningState.Idle, state.boxOpeningState)
        assertEquals("com.mh.surprisebox", AppConstants.APP_PACKAGE_ID)
    }

    @Test
    fun repeatedTapsDuringOpeningAreIgnoredAndSingleSurpriseIsPicked() = runTest {
        val viewModel = SurpriseBoxViewModel(
            repository = LocalSurpriseRepository(),
            picker = SurprisePicker(random = Random(42)),
        )

        viewModel.startBoxOpening()
        runCurrent()
        assertEquals(BoxOpeningState.Opening, viewModel.uiState.value.boxOpeningState)
        assertNull(viewModel.uiState.value.currentSurprise)

        // Rapid duplicate presses while Opening must be ignored
        viewModel.startBoxOpening()
        viewModel.startBoxOpening()
        runCurrent()
        assertEquals(BoxOpeningState.Opening, viewModel.uiState.value.boxOpeningState)

        // Advance past Opening into Revealing
        advanceTimeBy(AppConstants.BOX_OPENING_DURATION_MS + 1)
        runCurrent()
        assertTrue(viewModel.uiState.value.boxOpeningState is BoxOpeningState.Revealing)
        val revealed = viewModel.uiState.value.currentSurprise
        assertNotNull(revealed)
        assertEquals(1, viewModel.uiState.value.surpriseRevealKey)

        // Duplicate press during Revealing must also be ignored
        viewModel.startBoxOpening()

        // Advance to Completed
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.boxOpeningState is BoxOpeningState.Completed)
        assertEquals(1, viewModel.uiState.value.surpriseRevealKey)
        assertEquals(revealed!!.id, viewModel.uiState.value.currentSurprise!!.id)

        viewModel.consumeBoxOpeningCompletion()
        assertEquals(BoxOpeningState.Idle, viewModel.uiState.value.boxOpeningState)
    }

    @Test
    fun requestAnotherSurpriseChangesSurpriseWithoutImmediateRepeat() = runTest {
        val viewModel = SurpriseBoxViewModel(
            repository = LocalSurpriseRepository(),
            picker = SurprisePicker(random = Random(11)),
        )

        viewModel.startBoxOpening()
        advanceUntilIdle()
        val first = viewModel.uiState.value.currentSurprise!!
        viewModel.consumeBoxOpeningCompletion()

        viewModel.selectOption(0)
        viewModel.toggleSolutionVisibility()

        viewModel.requestAnotherSurprise()
        val second = viewModel.uiState.value.currentSurprise!!

        assertNotEquals(first.id, second.id)
        assertNull(viewModel.uiState.value.selectedOptionIndex)
        assertFalse(viewModel.uiState.value.isSolutionVisible)
        assertEquals(2, viewModel.uiState.value.surpriseRevealKey)
    }

    @Test
    fun reducedMotionCompletesBoxOpeningOnShortTimeline() = runTest {
        val viewModel = SurpriseBoxViewModel(
            repository = LocalSurpriseRepository(),
            picker = SurprisePicker(random = Random(5)),
        )
        viewModel.setReduceMotion(true)

        viewModel.startBoxOpening()
        runCurrent()
        assertEquals(BoxOpeningState.Opening, viewModel.uiState.value.boxOpeningState)

        val totalReducedMs = AppConstants.BOX_OPENING_REDUCED_DURATION_MS +
            AppConstants.BOX_REVEAL_REDUCED_DURATION_MS + 10L
        advanceTimeBy(totalReducedMs)
        runCurrent()

        assertTrue(viewModel.uiState.value.boxOpeningState is BoxOpeningState.Completed)
        assertNotNull(viewModel.uiState.value.currentSurprise)
    }

    @Test
    fun emptyRepositoryTransitionsSafelyToErrorWithoutCrashing() = runTest {
        val emptyRepo = object : SurpriseRepository {
            override fun getAllSurprises(): List<SurpriseItem> = emptyList()
            override fun getSurprisesByCategory(category: SurpriseCategory): List<SurpriseItem> = emptyList()
            override fun getTotalCount(): Int = 0
        }
        val viewModel = SurpriseBoxViewModel(emptyRepo)

        assertEquals(0, viewModel.uiState.value.totalCount)
        viewModel.startBoxOpening()
        assertEquals(BoxOpeningState.Error, viewModel.uiState.value.boxOpeningState)

        viewModel.requestAnotherSurprise()
        assertEquals(BoxOpeningState.Error, viewModel.uiState.value.boxOpeningState)
    }

    @Test
    fun settingsTogglesUpdateThemeAndPreferences() {
        val viewModel = SurpriseBoxViewModel()

        viewModel.updateThemeMode(AppThemeMode.DARK)
        viewModel.setSoundEnabled(false)
        viewModel.setVibrationEnabled(false)
        viewModel.setReduceMotion(true)

        val settings = viewModel.uiState.value.settings
        assertEquals(AppThemeMode.DARK, settings.themeMode)
        assertFalse(settings.soundEnabled)
        assertFalse(settings.vibrationEnabled)
        assertTrue(settings.reduceMotion)
    }

    @Test
    fun openingBoxDoesNotRecordHistoryUntilDisplayedAndSkipsSameRevealKey() = runTest {
        val viewModel = SurpriseBoxViewModel(
            repository = LocalSurpriseRepository(),
            picker = SurprisePicker(random = Random(99)),
        )

        viewModel.startBoxOpening()
        runCurrent()
        assertEquals(BoxOpeningState.Opening, viewModel.uiState.value.boxOpeningState)
        assertTrue(viewModel.uiState.value.historyRecords.isEmpty())

        // Revealing phase should still NOT record history before completion/display
        advanceTimeBy(AppConstants.BOX_OPENING_DURATION_MS + 1)
        runCurrent()
        assertTrue(viewModel.uiState.value.boxOpeningState is BoxOpeningState.Revealing)
        assertTrue(viewModel.uiState.value.historyRecords.isEmpty())

        advanceUntilIdle()
        val surprise = viewModel.uiState.value.currentSurprise!!
        val revealKey = viewModel.uiState.value.surpriseRevealKey
        assertTrue(viewModel.uiState.value.historyRecords.isEmpty())

        // Displaying SurpriseScreen records the view once
        viewModel.onSurpriseDisplayed(surprise.id, revealKey)
        runCurrent()
        assertEquals(1, viewModel.uiState.value.historyRecords.size)
        assertEquals(surprise.id, viewModel.uiState.value.historyRecords.first().surprise.id)

        // Calling again with same revealKey (e.g. recomposition) does not duplicate
        viewModel.onSurpriseDisplayed(surprise.id, revealKey)
        runCurrent()
        assertEquals(1, viewModel.uiState.value.historyRecords.size)
    }

    @Test
    fun favoriteToggleRemoveAndClearHistoryUpdateState() = runTest {
        val viewModel = SurpriseBoxViewModel(
            repository = LocalSurpriseRepository(),
            picker = SurprisePicker(random = Random(31)),
        )

        viewModel.startBoxOpening()
        advanceUntilIdle()
        val picked = viewModel.uiState.value.currentSurprise!!
        viewModel.onSurpriseDisplayed(picked.id, viewModel.uiState.value.surpriseRevealKey)
        runCurrent()

        assertFalse(viewModel.uiState.value.isCurrentFavorite)
        assertTrue(viewModel.toggleCurrentFavorite())
        runCurrent()
        assertTrue(viewModel.uiState.value.isCurrentFavorite)
        assertEquals(1, viewModel.uiState.value.favoriteItems.size)

        viewModel.removeFavorite(picked.id)
        runCurrent()
        assertFalse(viewModel.uiState.value.isCurrentFavorite)
        assertTrue(viewModel.uiState.value.favoriteItems.isEmpty())

        assertEquals(1, viewModel.uiState.value.historyRecords.size)
        viewModel.clearHistory()
        runCurrent()
        assertTrue(viewModel.uiState.value.historyRecords.isEmpty())
    }
}
