package com.mh.surprisebox.domain.model

enum class SurpriseCategory(
    val id: String,
    val displayName: String,
    val targetCount: Int,
) {
    IMAGINATIVE_QUESTIONS(
        id = "imaginative_questions",
        displayName = "أسئلة خيالية وماذا لو؟",
        targetCount = 30,
    ),
    RIDDLES(
        id = "riddles",
        displayName = "ألغاز وأحاجٍ",
        targetCount = 30,
    ),
    JOKES_AND_FUNNY_MOMENTS(
        id = "jokes_and_funny_moments",
        displayName = "نكت ومواقف مضحكة",
        targetCount = 30,
    ),
    AMAZING_FACTS(
        id = "amazing_facts",
        displayName = "معلومات وحقائق مدهشة",
        targetCount = 25,
    ),
    MENTAL_CHALLENGES(
        id = "mental_challenges",
        displayName = "تحديات ذهنية وإبداعية سريعة",
        targetCount = 25,
    ),
    PERSONALITY_QUIZZES(
        id = "personality_quizzes",
        displayName = "اختبارات شخصية ترفيهية",
        targetCount = 20,
    ),
    PERPLEXING_CHOICES(
        id = "perplexing_choices",
        displayName = "اختيارات محيرة",
        targetCount = 20,
    ),
    POSITIVE_MESSAGES(
        id = "positive_messages",
        displayName = "عبارات إيجابية ومفاجآت لطيفة",
        targetCount = 20,
    ),
}
