package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.params.question.GetQuestionsParams
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class QuestionUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun getQuestionPage(params: GetQuestionsParams): Page<Question> =
        repository.getQuestionPage(params)

    suspend fun loadFollowUps(forecastId: String, cueCard: Question): Question {
        if (cueCard.part != 2 || cueCard.childPart3 != null) return cueCard
        return cueCard.copy(childPart3 = getFollowUps(forecastId, cueCard.questionId))
    }

    suspend fun getFollowUps(forecastId: String, parentId: String): List<Question> {
        val children = mutableListOf<Question>()
        var page = 1
        do {
            val result = getQuestionPage(
                GetQuestionsParams(forecastId, part = 3, page = page, limit = 20, parentId = parentId)
            )
            children.addAll(result.items)
            page++
        } while (result.pagination.hasNext && result.items.isNotEmpty())
        return children.distinctBy(Question::id)
    }

    suspend fun getPracticeQuestionDetail(forecastQuestionId: String): PracticeQuestionDetail =
        repository.getPracticeQuestionDetail(forecastQuestionId)

    suspend fun getAudioQuestion(questionId: String, voiceId: String): String =
        repository.getAudioUrl(questionId, voiceId)
}
