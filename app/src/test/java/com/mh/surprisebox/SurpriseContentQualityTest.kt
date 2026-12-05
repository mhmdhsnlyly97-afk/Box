package com.mh.surprisebox

import com.mh.surprisebox.data.LocalSurpriseRepository
import com.mh.surprisebox.domain.model.SurpriseCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SurpriseContentQualityTest {
    private val repository = LocalSurpriseRepository()
    private val allSurprises = repository.getAllSurprises()

    @Test
    fun repositoryContainsExactly200Surprises() {
        assertEquals(200, repository.getTotalCount())
        assertEquals(200, allSurprises.size)
    }

    @Test
    fun categoryCountsMatchPhase2SpecificationExactly() {
        val expectedCounts = mapOf(
            SurpriseCategory.IMAGINATIVE_QUESTIONS to 30,
            SurpriseCategory.RIDDLES to 30,
            SurpriseCategory.JOKES_AND_FUNNY_MOMENTS to 30,
            SurpriseCategory.AMAZING_FACTS to 25,
            SurpriseCategory.MENTAL_CHALLENGES to 25,
            SurpriseCategory.PERSONALITY_QUIZZES to 20,
            SurpriseCategory.PERPLEXING_CHOICES to 20,
            SurpriseCategory.POSITIVE_MESSAGES to 20,
        )

        assertEquals(200, expectedCounts.values.sum())

        expectedCounts.forEach { (category, expectedCount) ->
            val actual = repository.getSurprisesByCategory(category)
            assertEquals("Category ${category.displayName} count mismatch", expectedCount, actual.size)
        }
    }

    @Test
    fun allIdsTitlesAndContentsAreUniqueAndNonBlank() {
        val uniqueIds = allSurprises.map { it.id.trim() }.toSet()
        val uniqueTitles = allSurprises.map { it.title.trim() }.toSet()
        val uniqueContents = allSurprises.map { it.content.trim() }.toSet()

        assertEquals("Duplicate IDs found", 200, uniqueIds.size)
        assertEquals("Duplicate titles found", 200, uniqueTitles.size)
        assertEquals("Duplicate contents found", 200, uniqueContents.size)

        allSurprises.forEach { item ->
            assertTrue("Blank id", item.id.isNotBlank())
            assertTrue("Blank title for ${item.id}", item.title.isNotBlank())
            assertTrue("Blank content for ${item.id}", item.content.isNotBlank())
            assertTrue("Unknown category for ${item.id}", item.category in SurpriseCategory.entries)
            item.options.forEach { option ->
                assertTrue("Blank option in ${item.id}", option.isNotBlank())
            }
        }
    }

    @Test
    fun riddlesHaveAnswersAndDifficulties() {
        val riddles = repository.getSurprisesByCategory(SurpriseCategory.RIDDLES)
        assertEquals(30, riddles.size)
        riddles.forEach { riddle ->
            assertFalse("Riddle ${riddle.id} missing answer", riddle.answer.isNullOrBlank())
            assertTrue("Riddle ${riddle.id} missing solution visibility", riddle.hasSolution)
            assertTrue("Riddle ${riddle.id} missing difficulty", riddle.difficulty != null)
        }
    }

    @Test
    fun personalityQuizzesHaveOptionsAndEntertainmentDisclaimer() {
        val quizzes = repository.getSurprisesByCategory(SurpriseCategory.PERSONALITY_QUIZZES)
        assertEquals(20, quizzes.size)
        quizzes.forEach { quiz ->
            assertTrue("Quiz ${quiz.id} needs >= 2 options", quiz.options.size >= 2)
            assertTrue(
                "Quiz ${quiz.id} should include entertainment-only disclaimer",
                quiz.explanation?.contains("للترفيه فقط") == true
            )
        }
    }

    @Test
    fun perplexingChoicesHaveTwoOptionsAndNoMandatoryAnswer() {
        val choices = repository.getSurprisesByCategory(SurpriseCategory.PERPLEXING_CHOICES)
        assertEquals(20, choices.size)
        choices.forEach { choice ->
            assertEquals("Choice ${choice.id} should have exactly 2 options", 2, choice.options.size)
            assertNull("Choice ${choice.id} should not enforce a right answer", choice.answer)
        }
    }
}
