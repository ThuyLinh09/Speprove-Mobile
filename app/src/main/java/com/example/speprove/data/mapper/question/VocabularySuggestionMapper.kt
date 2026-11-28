package com.example.speprove.data.mapper.question

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.question.VocabularySuggestionResponse
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel

object VocabularySuggestionMapper: BaseMapper<VocabularySuggestionResponse, VocabularySuggestion> {
    override fun toDomain(response: VocabularySuggestionResponse): VocabularySuggestion {
        return VocabularySuggestion(
            id = response.id,
            questionId = response.questionId,
            text = response.text,
            type = VocabularySuggestionKind.fromValue(response.type),
            meaning = response.meaning,
            example = response.example,
            level = VocabularySuggestionLevel.fromValue(response.level)
        )
    }
}
