package com.mh.surprisebox.domain.model

data class SurpriseItem(
    val id: String,
    val category: SurpriseCategory,
    val title: String,
    val content: String,
    val options: List<String> = emptyList(),
    val answer: String? = null,
    val explanation: String? = null,
    val difficulty: SurpriseDifficulty? = null,
) {
    val hasOptions: Boolean get() = options.isNotEmpty()
    val hasSolution: Boolean get() = !answer.isNullOrBlank() || !explanation.isNullOrBlank()
}
