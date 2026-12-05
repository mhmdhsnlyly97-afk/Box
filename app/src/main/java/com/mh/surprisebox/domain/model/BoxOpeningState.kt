package com.mh.surprisebox.domain.model

sealed interface BoxOpeningState {
    data object Idle : BoxOpeningState
    data object Opening : BoxOpeningState
    data class Revealing(val surprise: SurpriseItem) : BoxOpeningState
    data class Completed(val surprise: SurpriseItem) : BoxOpeningState
    data object Error : BoxOpeningState
}
