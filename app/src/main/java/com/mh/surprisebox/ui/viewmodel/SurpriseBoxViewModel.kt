package com.mh.surprisebox.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mh.surprisebox.core.AppConstants
import com.mh.surprisebox.data.FavoritesRepository
import com.mh.surprisebox.data.HistoryRepository
import com.mh.surprisebox.data.InMemoryFavoritesRepository
import com.mh.surprisebox.data.InMemoryHistoryRepository
import com.mh.surprisebox.data.LocalFavoritesRepository
import com.mh.surprisebox.data.LocalHistoryRepository
import com.mh.surprisebox.data.LocalSurpriseRepository
import com.mh.surprisebox.data.SurpriseRepository
import com.mh.surprisebox.data.local.SurpriseBoxDatabase
import com.mh.surprisebox.data.preferences.InMemorySettingsRepository
import com.mh.surprisebox.data.preferences.LocalSettingsRepository
import com.mh.surprisebox.data.preferences.SettingsRepository
import com.mh.surprisebox.data.preferences.surpriseBoxSettingsDataStore
import com.mh.surprisebox.domain.model.AppThemeMode
import com.mh.surprisebox.domain.model.BoxOpeningState
import com.mh.surprisebox.domain.model.HistoryRecord
import com.mh.surprisebox.domain.model.SettingsState
import com.mh.surprisebox.domain.model.SurpriseItem
import com.mh.surprisebox.domain.random.SurprisePicker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SurpriseBoxUiState(
    val settings: SettingsState = SettingsState(),
    val isSettingsLoaded: Boolean = false,
    val surprises: List<SurpriseItem> = emptyList(),
    val currentSurprise: SurpriseItem? = null,
    val surpriseRevealKey: Int = 0,
    val boxOpeningState: BoxOpeningState = BoxOpeningState.Idle,
    val selectedOptionIndex: Int? = null,
    val isSolutionVisible: Boolean = false,
    val favoriteItems: List<SurpriseItem> = emptyList(),
    val isFavoritesLoading: Boolean = true,
    val historyRecords: List<HistoryRecord> = emptyList(),
    val isHistoryLoading: Boolean = true,
    val storageError: Boolean = false,
) {
    val totalCount: Int get() = surprises.size

    val currentSurpriseNumber: Int
        get() {
            val active = currentSurprise ?: return 0
            val idx = surprises.indexOfFirst { it.id == active.id }
            return if (idx >= 0) idx + 1 else 0
        }

    val isCurrentFavorite: Boolean
        get() = currentSurprise?.let { active ->
            favoriteItems.any { it.id == active.id }
        } ?: false

    val isBoxBusy: Boolean
        get() = boxOpeningState is BoxOpeningState.Opening ||
            boxOpeningState is BoxOpeningState.Revealing
}

class SurpriseBoxViewModel(
    private val repository: SurpriseRepository = LocalSurpriseRepository(),
    private val picker: SurprisePicker = SurprisePicker(),
    private val favoritesRepository: FavoritesRepository = InMemoryFavoritesRepository(repository),
    private val historyRepository: HistoryRepository = InMemoryHistoryRepository(repository),
    private val settingsRepository: SettingsRepository = InMemorySettingsRepository(),
) : ViewModel() {

    private val initialCatalog: List<SurpriseItem> =
        runCatching { repository.getAllSurprises() }.getOrDefault(emptyList())

    private val _uiState = MutableStateFlow(
        SurpriseBoxUiState(surprises = initialCatalog)
    )
    val uiState: StateFlow<SurpriseBoxUiState> = _uiState.asStateFlow()

    private var openingJob: Job? = null
    private var lastRecordedRevealKey: Int = 0

    init {
        observeSettings()
        observeFavorites()
        observeHistory()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settingsFlow
                .catch {
                    _uiState.update { it.copy(isSettingsLoaded = true, storageError = true) }
                }
                .collect { settings ->
                    _uiState.update {
                        it.copy(
                            settings = settings,
                            isSettingsLoaded = true,
                        )
                    }
                }
        }
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            favoritesRepository.favorites
                .catch {
                    _uiState.update { it.copy(isFavoritesLoading = false, storageError = true) }
                }
                .collect { items ->
                    _uiState.update {
                        it.copy(
                            favoriteItems = items,
                            isFavoritesLoading = false,
                        )
                    }
                }
        }
    }

    private fun observeHistory() {
        viewModelScope.launch {
            historyRepository.history
                .catch {
                    _uiState.update { it.copy(isHistoryLoading = false, storageError = true) }
                }
                .collect { records ->
                    _uiState.update {
                        it.copy(
                            historyRecords = records,
                            isHistoryLoading = false,
                        )
                    }
                }
        }
    }

    fun startBoxOpening() {
        val snapshot = _uiState.value
        if (snapshot.isBoxBusy || snapshot.boxOpeningState is BoxOpeningState.Completed) {
            return
        }
        if (openingJob?.isActive == true) return

        val picked = picker.pickNext(snapshot.surprises)
        if (picked == null) {
            _uiState.update { it.copy(boxOpeningState = BoxOpeningState.Error) }
            return
        }

        val reduceMotion = snapshot.settings.reduceMotion
        openingJob = viewModelScope.launch {
            _uiState.update {
                it.copy(boxOpeningState = BoxOpeningState.Opening)
            }
            delay(
                if (reduceMotion) AppConstants.BOX_OPENING_REDUCED_DURATION_MS
                else AppConstants.BOX_OPENING_DURATION_MS
            )

            _uiState.update {
                it.copy(
                    currentSurprise = picked,
                    selectedOptionIndex = null,
                    isSolutionVisible = false,
                    surpriseRevealKey = it.surpriseRevealKey + 1,
                    boxOpeningState = BoxOpeningState.Revealing(picked),
                )
            }
            delay(
                if (reduceMotion) AppConstants.BOX_REVEAL_REDUCED_DURATION_MS
                else AppConstants.BOX_REVEAL_DURATION_MS
            )

            _uiState.update {
                it.copy(boxOpeningState = BoxOpeningState.Completed(picked))
            }
        }
    }

    fun consumeBoxOpeningCompletion() {
        _uiState.update { state ->
            if (state.boxOpeningState is BoxOpeningState.Completed) {
                state.copy(boxOpeningState = BoxOpeningState.Idle)
            } else {
                state
            }
        }
    }

    fun dismissBoxError() {
        _uiState.update { state ->
            if (state.boxOpeningState is BoxOpeningState.Error) {
                state.copy(boxOpeningState = BoxOpeningState.Idle)
            } else {
                state
            }
        }
    }

    fun dismissStorageError() {
        _uiState.update { it.copy(storageError = false) }
    }

    fun ensureSurpriseSelected() {
        val snapshot = _uiState.value
        if (snapshot.currentSurprise != null) return
        val picked = picker.pickNext(snapshot.surprises)
        if (picked == null) {
            _uiState.update { it.copy(boxOpeningState = BoxOpeningState.Error) }
            return
        }
        _uiState.update {
            it.copy(
                currentSurprise = picked,
                selectedOptionIndex = null,
                isSolutionVisible = false,
                surpriseRevealKey = it.surpriseRevealKey + 1,
            )
        }
    }

    fun requestAnotherSurprise() {
        val snapshot = _uiState.value
        val picked = picker.pickNext(snapshot.surprises)
        if (picked == null) {
            _uiState.update { it.copy(boxOpeningState = BoxOpeningState.Error) }
            return
        }
        _uiState.update { state ->
            state.copy(
                currentSurprise = picked,
                selectedOptionIndex = null,
                isSolutionVisible = false,
                surpriseRevealKey = state.surpriseRevealKey + 1,
            )
        }
    }

    fun openSavedSurprise(surprise: SurpriseItem) {
        _uiState.update { state ->
            state.copy(
                currentSurprise = surprise,
                selectedOptionIndex = null,
                isSolutionVisible = false,
                surpriseRevealKey = state.surpriseRevealKey + 1,
                boxOpeningState = BoxOpeningState.Idle,
            )
        }
    }

    fun onSurpriseDisplayed(surpriseId: String, revealKey: Int) {
        if (revealKey <= 0 || revealKey == lastRecordedRevealKey) return
        lastRecordedRevealKey = revealKey
        viewModelScope.launch {
            runCatching {
                historyRepository.recordView(surpriseId)
            }.onFailure {
                _uiState.update { it.copy(storageError = true) }
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            runCatching {
                historyRepository.clearHistory()
            }.onFailure {
                _uiState.update { it.copy(storageError = true) }
            }
        }
    }

    fun selectOption(index: Int) {
        _uiState.update { state ->
            state.copy(
                selectedOptionIndex = if (state.selectedOptionIndex == index) null else index
            )
        }
    }

    fun toggleSolutionVisibility() {
        _uiState.update { state ->
            state.copy(isSolutionVisible = !state.isSolutionVisible)
        }
    }

    fun toggleCurrentFavorite(): Boolean {
        val snapshot = _uiState.value
        val current = snapshot.currentSurprise ?: return false
        val willAdd = !snapshot.isCurrentFavorite
        viewModelScope.launch {
            runCatching {
                if (willAdd) {
                    favoritesRepository.addFavorite(current.id)
                } else {
                    favoritesRepository.removeFavorite(current.id)
                }
            }.onFailure {
                _uiState.update { it.copy(storageError = true) }
            }
        }
        return willAdd
    }

    fun removeFavorite(id: String) {
        viewModelScope.launch {
            runCatching {
                favoritesRepository.removeFavorite(id)
            }.onFailure {
                _uiState.update { it.copy(storageError = true) }
            }
        }
    }

    fun updateThemeMode(mode: AppThemeMode) {
        _uiState.update { it.copy(settings = it.settings.copy(themeMode = mode)) }
        viewModelScope.launch {
            runCatching {
                settingsRepository.updateThemeMode(mode)
            }.onFailure {
                _uiState.update { it.copy(storageError = true) }
            }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(soundEnabled = enabled)) }
        viewModelScope.launch {
            runCatching {
                settingsRepository.setSoundEnabled(enabled)
            }.onFailure {
                _uiState.update { it.copy(storageError = true) }
            }
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(vibrationEnabled = enabled)) }
        viewModelScope.launch {
            runCatching {
                settingsRepository.setVibrationEnabled(enabled)
            }.onFailure {
                _uiState.update { it.copy(storageError = true) }
            }
        }
    }

    fun setReduceMotion(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(reduceMotion = enabled)) }
        viewModelScope.launch {
            runCatching {
                settingsRepository.setReduceMotion(enabled)
            }.onFailure {
                _uiState.update { it.copy(storageError = true) }
            }
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val surpriseRepository = LocalSurpriseRepository()
                    val database = SurpriseBoxDatabase.getInstance(appContext)
                    val favoritesRepository = LocalFavoritesRepository(
                        favoriteDao = database.favoriteDao(),
                        surpriseRepository = surpriseRepository,
                    )
                    val historyRepository = LocalHistoryRepository(
                        historyDao = database.historyDao(),
                        surpriseRepository = surpriseRepository,
                    )
                    val settingsRepository = LocalSettingsRepository(
                        dataStore = appContext.surpriseBoxSettingsDataStore,
                    )
                    return SurpriseBoxViewModel(
                        repository = surpriseRepository,
                        picker = SurprisePicker(),
                        favoritesRepository = favoritesRepository,
                        historyRepository = historyRepository,
                        settingsRepository = settingsRepository,
                    ) as T
                }
            }
        }
    }
}
