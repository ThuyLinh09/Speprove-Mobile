package com.example.speprove.data.mapper.question

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.domain.api.suggestion.VocabularySuggestionResponse
import com.example.speprove.domain.models.suggestion.VocabularySuggestion
import com.example.speprove.domain.models.suggestion.VocabularySuggestionKind
import com.example.speprove.domain.models.suggestion.VocabularySuggestionLevel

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