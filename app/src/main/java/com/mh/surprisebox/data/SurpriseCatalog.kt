package com.mh.surprisebox.data

import com.mh.surprisebox.data.content.BrainChallengesData
import com.mh.surprisebox.data.content.DilemmaChoicesData
import com.mh.surprisebox.data.content.FactsAndTriviaData
import com.mh.surprisebox.data.content.ImaginativeQuestionsData
import com.mh.surprisebox.data.content.JokesAndFunnyMomentsData
import com.mh.surprisebox.data.content.PersonalityQuizzesData
import com.mh.surprisebox.data.content.PositiveMessagesData
import com.mh.surprisebox.data.content.RiddlesData
import com.mh.surprisebox.domain.model.SurpriseItem

internal object SurpriseCatalog {
    private val categoryBuckets: List<List<SurpriseItem>> = listOf(
        RiddlesData.items,
        ImaginativeQuestionsData.items,
        FactsAndTriviaData.items,
        JokesAndFunnyMomentsData.items,
        BrainChallengesData.items,
        PersonalityQuizzesData.items,
        DilemmaChoicesData.items,
        PositiveMessagesData.items,
    )

    /**
     * Deterministic round-robin order across the 8 categories so sequential browsing
     * showcases content variety without using a final randomization engine (Phase 3).
     */
    val allSurprises: List<SurpriseItem> by lazy {
        val maxBucketSize = categoryBuckets.maxOfOrNull { it.size } ?: 0
        buildList(capacity = categoryBuckets.sumOf { it.size }) {
            for (index in 0 until maxBucketSize) {
                for (bucket in categoryBuckets) {
                    if (index < bucket.size) {
                        add(bucket[index])
                    }
                }
            }
        }
    }
}
